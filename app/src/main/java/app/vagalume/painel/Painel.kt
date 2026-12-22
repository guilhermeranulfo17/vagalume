package app.vagalume.painel

import app.vagalume.dados.Catalogo
import app.vagalume.dados.Categoria
import app.vagalume.dados.ConfigFileira
import app.vagalume.dados.Fonte
import app.vagalume.dados.Formato
import app.vagalume.dados.Formato.objetos
import app.vagalume.dados.Formato.textos
import app.vagalume.dados.Loja
import app.vagalume.dados.Perfil
import app.vagalume.dados.Serie
import app.vagalume.dados.VideoPai
import app.vagalume.dados.Video
import fi.iki.elonen.NanoHTTPD
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.net.InetAddress
import java.util.Base64

/** A TV avisa o painel sobre versões novas do app. */
interface Atualizacoes {
    fun estado(): JSONObject
    fun verificar()
    /** Começa a baixar e instalar. Devolve uma frase de erro, ou null se começou. */
    fun instalar(): String?
}

/** Tempo de tela de cada perfil, para o painel mostrar e liberar mais. */
interface TempoDaTv {
    fun resumo(): JSONObject
    fun darMais(perfil: String, minutos: Int)
}

/**
 * O painel dos pais: uma página web servida pela própria TV, só na rede de casa.
 *
 * Proteções:
 * - Só responde a aparelhos da rede local (192.168.x.x, 10.x.x.x, 172.16-31.x.x).
 * - Só aceita o endereço da TV digitado como número (bloqueia truques de DNS).
 * - Tudo que mostra ou muda dados exige PIN (sessão por cookie HttpOnly + SameSite=Strict).
 * - Pedidos que mudam algo exigem o cabeçalho X-Vagalume (outra página não consegue mandar).
 * - Tamanho máximo de cada envio.
 */
class Painel(
    porta: Int,
    private val loja: Loja,
    private val seguranca: Seguranca,
    private val youtube: Youtube,
    private val pastaImagens: File,
    private val versaoApp: String,
    private val abrirRecurso: (String) -> InputStream?,
    private val atualizacoes: Atualizacoes? = null,
    private val relogio: () -> Long = System::currentTimeMillis,
    private val diagnostico: (apagar: Boolean) -> JSONObject = { JSONObject() },
    private val tempo: TempoDaTv? = null,
    private val archive: InternetArchive = InternetArchive(),
    private val drive: GoogleDrive = GoogleDrive(),
    /** Pasta dos vídeos do pai (Hora de brincar). Nula = recurso desligado. */
    private val pastaPai: File? = null,
    private val testarBrincar: (() -> Unit)? = null,
) : NanoHTTPD(porta) {

    class Erro(val status: Response.Status, val mensagem: String) : Exception(mensagem)

    private class Pedido(val s: IHTTPSession, val corpo: ByteArray) {
        val metodo: Method get() = s.method
        val caminho: String get() = s.uri
        fun json(): JSONObject = runCatching { JSONObject(String(corpo, Charsets.UTF_8)) }
            .getOrElse { throw Erro(Response.Status.BAD_REQUEST, "Pedido inválido.") }
    }

    override fun serve(session: IHTTPSession): Response {
        // O painel trabalha com prioridade baixa: no Stick fraco, o vídeo e a tela da TV vêm primeiro.
        Thread.currentThread().priority = PRIORIDADE
        val resposta = try {
            if (!origemLocal(session.remoteIpAddress)) throw Erro(Response.Status.FORBIDDEN, "Só funciona no Wi-Fi de casa.")
            if (!hostPermitido(session.headers["host"])) throw Erro(Response.Status.FORBIDDEN, "Abra pelo endereço mostrado na TV.")
            val corpo = lerCorpo(session)
            rotear(Pedido(session, corpo))
        } catch (e: Erro) {
            json(e.status, JSONObject().put("erro", e.mensagem))
        } catch (e: Exception) {
            json(Response.Status.INTERNAL_ERROR, JSONObject().put("erro", "Algo deu errado. Tente de novo."))
        }
        return protegido(resposta)
    }

    private fun protegido(r: Response): Response = r.apply {
        addHeader("X-Content-Type-Options", "nosniff")
        addHeader("X-Frame-Options", "DENY")
        addHeader("Referrer-Policy", "strict-origin-when-cross-origin")
        addHeader(
            "Content-Security-Policy",
            "default-src 'self'; img-src 'self' https: data: blob:; script-src 'self' https://www.youtube.com https://s.ytimg.com; " +
                "frame-src https://www.youtube.com https://www.youtube-nocookie.com; style-src 'self' 'unsafe-inline'; connect-src 'self'; " +
                "font-src 'self'; media-src 'self' https: blob:; object-src 'none'; base-uri 'none'; form-action 'self'",
        )
    }

    // ---------------------------------------------------------------- rotas

    private fun rotear(p: Pedido): Response {
        val c = p.caminho
        val m = p.metodo
        if (!c.startsWith("/api/") && !c.startsWith("/img/") && !c.startsWith("/asset/")) return estatico(c)

        // Tudo que muda algo precisa do cabeçalho (proteção contra outra página mandar pedidos).
        if (m != Method.GET && p.s.headers["x-vagalume"] != "1") throw Erro(Response.Status.FORBIDDEN, "Pedido recusado.")

        // Rotas abertas (antes do PIN).
        when {
            c == "/api/estado" && m == Method.GET -> return json(estado(p))
            c == "/api/pin" && m == Method.POST -> return criarPin(p)
            c == "/api/entrar" && m == Method.POST -> return entrar(p)
            c == "/api/sair" && m == Method.POST -> { seguranca.sair(token(p)); return comCookie(json(JSONObject().put("ok", true)), "", 0) }
        }

        if (!seguranca.sessaoValida(token(p))) throw Erro(Response.Status.UNAUTHORIZED, "Digite o PIN.")

        if (c.startsWith("/img/") && m == Method.GET) return imagem(c.removePrefix("/img/"))
        if (c.startsWith("/asset/teste/") && m == Method.GET) return recurso("teste/" + nomeSeguro(c.removePrefix("/asset/teste/")))

        val partes = c.removePrefix("/api/").split('/')
        val id = partes.getOrNull(1)
        return when (partes[0] to m) {
            "tudo" to Method.GET -> json(tudo())
            "link" to Method.POST -> json(analisarLink(p.json().optString("url")))
            "videos" to Method.POST -> if (id == "lote") json(criarLote(p.json())) else json(criarVideo(p.json()))
            "videos" to Method.PUT -> json(editarVideo(precisa(id), p.json()))
            "videos" to Method.DELETE -> json(apagarVideo(precisa(id)))
            "series" to Method.POST -> json(criarSerie(p.json()))
            "series" to Method.PUT -> json(editarSerie(precisa(id), p.json()))
            "series" to Method.DELETE -> json(apagarSerie(precisa(id), p.s.parameters["videos"]?.firstOrNull() == "apagar"))
            "categorias" to Method.POST -> json(criarCategoria(p.json()))
            "categorias" to Method.PUT -> json(editarCategoria(precisa(id), p.json()))
            "categorias" to Method.DELETE -> json(apagarCategoria(precisa(id)))
            "fileiras" to Method.PUT -> json(salvarFileiras(p.json()))
            "destaque" to Method.PUT -> json(salvarDestaque(p.json()))
            "nome" to Method.PUT -> json(salvarNome(p.json()))
            "ajustes" to Method.PUT -> json(salvarAjustes(p.json()))
            "perfis" to Method.POST -> json(criarPerfil(p.json()))
            "perfis" to Method.PUT -> json(editarPerfil(precisa(id), p.json()))
            "perfis" to Method.DELETE -> json(apagarPerfil(precisa(id)))
            "imagem" to Method.POST -> json(salvarImagem(p.corpo))
            "backup" to Method.GET -> backup()
            "backup" to Method.POST -> json(restaurar(p.corpo))
            "testes" to Method.POST -> json(apagarTestes())
            "organizar" to Method.POST -> json(organizar(p.json()))
            "brincar" to Method.PUT -> json(ajustarBrincar(p.json()))
            "brincar" to Method.POST -> if (id == "testar") { testarBrincar?.invoke(); json(JSONObject().put("ok", true)) } else throw Erro(Response.Status.NOT_FOUND, "Não encontrado.")
            "pai" to Method.POST -> json(receberVideoPai(p))
            "pai" to Method.PUT -> json(editarVideoPai(precisa(id), p.json()))
            "pai" to Method.DELETE -> json(apagarVideoPai(precisa(id)))
            "pin" to Method.PUT -> trocarPin(p)
            "tempo" to Method.GET -> json(tempo?.resumo() ?: JSONObject().put("perfis", JSONArray()))
            "tempo" to Method.POST -> json(darMaisTempo(precisa(id), p.json()))
            "diagnostico" to Method.GET -> json(diagnostico(false))
            "diagnostico" to Method.DELETE -> json(diagnostico(true))
            "atualizacao" to Method.GET -> json(atualizacoes?.estado() ?: JSONObject().put("atual", versaoApp))
            "atualizacao" to Method.POST -> json(instalarAtualizacao(id))
            else -> throw Erro(Response.Status.NOT_FOUND, "Não encontrado.")
        }
    }

    private fun precisa(id: String?): String = id?.takeIf { it.isNotBlank() } ?: throw Erro(Response.Status.NOT_FOUND, "Não encontrado.")

    // ---------------------------------------------------------------- entrada / PIN

    private fun token(p: Pedido): String? = p.s.cookies.read(COOKIE)

    private fun estado(p: Pedido) = JSONObject()
        .put("temPin", seguranca.temPin)
        .put("entrou", seguranca.sessaoValida(token(p)))
        .put("esperaSeg", seguranca.esperaSeg())
        .put("versao", versaoApp)

    private fun respostaSessao(r: Seguranca.Resultado, erro: String): Response {
        if (!r.ok) {
            val msg = if (r.esperaSeg > 0) "Muitas tentativas. Espere ${tempoHumano(r.esperaSeg)}." else erro
            return json(Response.Status.UNAUTHORIZED, JSONObject().put("erro", msg).put("esperaSeg", r.esperaSeg))
        }
        return comCookie(json(JSONObject().put("ok", true)), r.sessao!!, Seguranca.SESSAO_MS / 1000)
    }

    private fun criarPin(p: Pedido): Response {
        val o = p.json()
        val pin = o.optString("pin")
        if (pin.length !in 4..8 || !pin.all(Char::isDigit)) throw Erro(Response.Status.BAD_REQUEST, "O PIN precisa ter de 4 a 8 números.")
        return respostaSessao(
            seguranca.definirPinComCodigo(pin, o.optString("codigo").ifEmpty { null }),
            "Esse código já venceu. Aperte o botão ☰ no controle para ver um QR novo na TV.",
        )
    }

    private fun entrar(p: Pedido): Response =
        respostaSessao(seguranca.entrar(p.json().optString("pin")), "PIN errado.")

    private fun trocarPin(p: Pedido): Response {
        val o = p.json()
        val novo = o.optString("novo")
        if (novo.length !in 4..8 || !novo.all(Char::isDigit)) throw Erro(Response.Status.BAD_REQUEST, "O PIN precisa ter de 4 a 8 números.")
        return respostaSessao(seguranca.trocarPin(o.optString("atual"), novo), "O PIN atual está errado.")
    }

    private fun comCookie(r: Response, valor: String, maxAgeSeg: Long): Response = r.apply {
        addHeader("Set-Cookie", "$COOKIE=$valor; Path=/; Max-Age=$maxAgeSeg; HttpOnly; SameSite=Strict")
    }

    // ---------------------------------------------------------------- leitura

    private fun tudo(): JSONObject {
        val c = loja.catalogo
        return Formato.paraJson(c)
            .put("ordem", JSONArray(c.ordemFileiras().map { f ->
                val (nome, icone) = when (f.id) {
                    ConfigFileira.CONTINUAR -> "Continuar assistindo" to "continuar"
                    ConfigFileira.FAVORITOS -> "Favoritos" to "coracao"
                    ConfigFileira.NOVIDADES -> "Novidades" to "estrela"
                    ConfigFileira.PARA_VOCE -> "Você vai gostar" to "brilho"
                    else -> c.categoria(f.id.removePrefix("c:"))?.let { it.nome to it.icone } ?: (f.id to "estrela")
                }
                JSONObject().put("id", f.id).put("ligada", f.ligada).put("nome", nome).put("icone", icone)
            }))
            .put("versao", versaoApp)
            .put("paiNaTv", JSONArray(videosPaiNaTv()))
            .put("paiErro", errosPai())
            .put("temTeste", c.videos.any { it.teste } || c.series.any { it.teste })
    }

    private fun analisarLink(url: String): JSONObject {
        val existente = { endereco: String -> loja.catalogo.videos.firstOrNull { it.endereco == endereco } }
        return when (val l = Links.entender(url)) {
            is Link.Invalido -> JSONObject().put("tipo", "erro").put("mensagem", l.motivo)
            is Link.VideoYoutube -> {
                val info = youtube.video(l.id)
                when (info.status) {
                    Youtube.Status.NAO_ACHOU -> JSONObject().put("tipo", "erro").put("mensagem", "Não achei esse vídeo. Ele pode ser privado ou ter sido apagado. (Vídeos \"não listados\" funcionam.)")
                    Youtube.Status.SEM_INTERNET -> JSONObject().put("tipo", "erro").put("mensagem", "A TV não conseguiu falar com o YouTube. Confira a internet e tente de novo.")
                    else -> sugestao(JSONObject(), info.titulo, info.canal).put("tipo", "video").put("id", l.id).put("canal", info.canal)
                        .put("capa", info.capa).put("incorporavel", info.status == Youtube.Status.OK)
                        .put("playlist", l.playlist ?: JSONObject.NULL)
                        .put("jaExiste", existente(l.id)?.titulo ?: JSONObject.NULL)
                }
            }
            is Link.PlaylistYoutube -> {
                val info = youtube.playlist(l.id)
                if (info.status == Youtube.Status.NAO_ACHOU) JSONObject().put("tipo", "erro").put("mensagem", "Não achei essa playlist. Ela precisa ser pública ou \"não listada\".")
                else JSONObject().put("tipo", "playlist").put("id", l.id).put("titulo", Nomes.nomeDeSerie(info.titulo).ifBlank { info.titulo })
                    .put("original", info.titulo).put("canal", info.canal).put("capa", info.capa)
            }
            is Link.InternetArchive -> analisarArchive(l)
            is Link.Drive -> analisarDrive(l, existente(GoogleDrive.endereco(l.id))?.titulo)
            is Link.Arquivo -> sugestao(JSONObject(), Links.tituloDoArquivo(l.url), "").put("tipo", "arquivo").put("url", l.url)
                .put("jaExiste", existente(l.url)?.titulo ?: JSONObject.NULL)
        }
    }

    /** Vídeo do Google Drive: confere se está aberto para quem tem o link e se o formato toca no Stick. */
    private fun analisarDrive(l: Link.Drive, jaExiste: String?): JSONObject {
        val info = drive.info(l.id)
            ?: return JSONObject().put("tipo", "erro").put("mensagem", "A TV não conseguiu falar com o Google Drive. Confira a internet e tente de novo.")
        if (!info.aberto) return JSONObject().put("tipo", "erro").put("mensagem",
            "Esse vídeo do Drive está fechado. No Drive: ⋮ → Compartilhar → Acesso geral → \"Qualquer pessoa com o link\". Depois cole o link de novo.")
        if (!GoogleDrive.tocaNaTv(info.nome, info.tipo)) return JSONObject().put("tipo", "erro").put("mensagem",
            "Esse vídeo é ${info.nome?.substringAfterLast('.', "")?.uppercase()?.ifEmpty { null } ?: "de um formato"} que a TV não toca. Ele precisa virar .mp4 antes (no computador, o HandBrake, grátis, faz isso).")
        val nome = info.nome?.let(Links::tituloDoArquivo) ?: "Vídeo do Drive"
        return sugestao(JSONObject(), nome, "").put("tipo", "arquivo").put("url", GoogleDrive.endereco(l.id))
            .put("capa", GoogleDrive.capa(l.id)).put("origem", "drive")
            .put("jaExiste", jaExiste ?: JSONObject.NULL)
    }

    /** Página do Internet Archive: um vídeo vira cadastro normal; vários viram uma coleção (como playlist). */
    private fun analisarArchive(l: Link.InternetArchive): JSONObject {
        val p = archive.pagina(l.id)
            ?: return JSONObject().put("tipo", "erro").put("mensagem", "Não consegui abrir essa página do Internet Archive. Confira o link e a internet da TV.")
        val videos = p.arquivos.filter { l.arquivo == null || it.nome == l.arquivo }.ifEmpty { p.arquivos }
        if (videos.isEmpty()) return JSONObject().put("tipo", "erro").put("mensagem", "Essa página do Internet Archive não tem vídeo que a TV consiga tocar (.mp4).")
        val livre = InternetArchive.licencaLivre(p.licenca)
        val existe = { url: String -> loja.catalogo.videos.firstOrNull { it.endereco == url }?.titulo }
        if (videos.size == 1) {
            val v = videos[0]
            val nome = if (p.arquivos.size == 1) p.titulo else v.titulo
            return sugestao(JSONObject(), nome, "").put("tipo", "arquivo").put("url", v.url).put("capa", p.capa)
                .put("duracaoMin", (v.duracaoSeg + 30) / 60).put("origem", "archive").put("licencaLivre", livre)
                .put("jaExiste", existe(v.url) ?: JSONObject.NULL)
        }
        val serie = Nomes.nomeDeSerie(p.titulo).ifBlank { p.titulo }
        return JSONObject().put("tipo", "colecao").put("titulo", serie).put("original", p.titulo).put("capa", p.capa)
            .put("canal", "Internet Archive").put("licencaLivre", livre)
            .put("arquivos", JSONArray(videos.take(MAX_LOTE).map { v ->
                JSONObject().put("titulo", Nomes.organizar(v.titulo, "", listOf(serie)).titulo.ifBlank { v.titulo })
                    .put("url", v.url).put("duracaoMin", (v.duracaoSeg + 30) / 60).put("jaExiste", existe(v.url) != null)
            }))
    }

    /**
     * Nome arrumado e o que dá para perceber do título (série, episódio, filme), para o painel já vir preenchido.
     * O painel decide "filme" com a duração (ele pergunta ao YouTube pelo player oficial).
     */
    private fun sugestao(o: JSONObject, bruto: String, canal: String): JSONObject {
        val c = loja.catalogo
        val n = Nomes.organizar(bruto, canal, c.series.map { it.titulo })
        val serie = n.serie?.let { nome -> c.series.firstOrNull { Nomes.normal(it.titulo) == Nomes.normal(nome) } }
        return o.put("titulo", n.titulo).put("original", bruto)
            .put("serieSugerida", when {
                serie != null -> JSONObject().put("id", serie.id).put("titulo", serie.titulo)
                n.serie != null && !n.filme -> JSONObject().put("titulo", n.serie)
                else -> JSONObject.NULL
            })
            .put("episodio", n.episodio ?: JSONObject.NULL)
            .put("filmeNoNome", n.filme).put("compilacao", n.compilacao)
            .put("categoriaFilmes", categoriaFilmes(c)?.id ?: JSONObject.NULL)
    }

    private fun categoriaFilmes(c: Catalogo): Categoria? =
        c.categorias.firstOrNull { Nomes.normal(it.nome) in setOf("filmes", "filme", "cinema") }

    // ---------------------------------------------------------------- vídeos

    private fun criarVideo(o: JSONObject): JSONObject {
        var novoId = ""
        loja.mudar { c0 ->
            var c = c0
            val serieId = serieDoPedido(o, c)?.let { (s, nova) -> if (nova) c = c.copy(series = c.series + s); s.id }
            val base = Video(
                id = Loja.novoId("v"), titulo = "", fonte = Fonte.YOUTUBE, endereco = "", capa = "", fundo = "",
                duracaoMin = 0, categorias = emptyList(), adicionadoEm = relogio(),
            )
            val v = aplicar(base, o, c).copy(serieId = serieId ?: o.textoOuNull("serie")?.let { aplicarSerie(it, c) })
                .let { if (it.serieId != null && it.episodio == null) it.copy(episodio = proximoEpisodio(c, it.serieId)) else it }
            novoId = v.id
            c = c.copy(videos = c.videos + v)
            if (o.optBoolean("destaque")) c = c.copy(destaque = "v:" + v.id)
            c
        }
        return JSONObject().put("ok", true).put("id", novoId)
    }

    /** Importa vários vídeos de uma vez (ex.: uma playlist inteira vira uma série). */
    private fun criarLote(o: JSONObject): JSONObject {
        val itens = o.optJSONArray("videos").objetos()
        if (itens.isEmpty()) throw Erro(Response.Status.BAD_REQUEST, "Nenhum vídeo para adicionar.")
        if (itens.size > MAX_LOTE) throw Erro(Response.Status.BAD_REQUEST, "No máximo $MAX_LOTE vídeos por vez.")
        var criados = 0
        loja.mudar { c0 ->
            var c = c0
            val serieId = serieDoPedido(o, c)?.let { (s, nova) -> if (nova) c = c.copy(series = c.series + s); s.id }
            var ep = serieId?.let { proximoEpisodio(c, it) } ?: 0
            val nomeSerie = serieId?.let { c.serie(it)?.titulo }
            val agora = relogio()
            val novos = itens.mapIndexedNotNull { i, item ->
                val endereco = item.optString("endereco")
                if (c.videos.any { it.endereco == endereco && it.serieId == serieId }) return@mapIndexedNotNull null
                val junto = JSONObject(o.toString()).apply {
                    remove("videos"); remove("novaSerie"); remove("serie")
                    for (k in item.keys()) put(k, item.get(k))
                }
                val base = Video(
                    id = Loja.novoId("v"), titulo = "", fonte = Fonte.YOUTUBE, endereco = "", capa = "", fundo = "",
                    duracaoMin = 0, categorias = emptyList(), adicionadoEm = agora - i, // mantém a ordem da playlist
                )
                // Tira do nome do episódio o nome da série ("Bluey | Ônibus" → "Ônibus").
                if (nomeSerie != null && junto.has("titulo")) {
                    val n = Nomes.organizar(junto.optString("titulo"), "", listOf(nomeSerie))
                    if (n.serie == nomeSerie && n.titulo.isNotBlank()) junto.put("titulo", n.titulo)
                }
                aplicar(base, junto, c).copy(serieId = serieId, episodio = if (serieId != null) ep++ else null)
            }
            criados = novos.size
            c = c.copy(videos = c.videos + novos)
            if (o.optBoolean("destaque") && serieId != null) c = c.copy(destaque = "s:$serieId")
            c
        }
        return JSONObject().put("ok", true).put("criados", criados)
    }

    // ---------------------------------------------------------------- Hora de brincar

    private fun ajustarBrincar(o: JSONObject): JSONObject {
        loja.mudar { c ->
            var b = c.brincar
            if (o.has("ligado")) b = b.copy(ligado = o.optBoolean("ligado"))
            if (o.has("assistirMin")) b = b.copy(assistirMin = o.optInt("assistirMin").coerceIn(5, 180))
            if (o.has("brincarMin")) b = b.copy(brincarMin = o.optInt("brincarMin").coerceIn(1, 60))
            c.copy(brincar = b)
        }
        return JSONObject().put("ok", true).put("videosNaTv", JSONArray(videosPaiNaTv()))
    }

    /** A TV anota em "id.erro" quando não consegue tocar um vídeo do pai (formato do celular). */
    private fun errosPai(): JSONObject = JSONObject().apply {
        for (v in loja.catalogo.brincar.videos) {
            val f = pastaPai?.let { File(it, v.id + ".erro") }?.takeIf { it.isFile } ?: continue
            put(v.id, runCatching { f.readText().take(80) }.getOrDefault("erro"))
        }
    }

    private fun videosPaiNaTv(): List<String> =
        loja.catalogo.brincar.videos.filter { v -> pastaPai?.let { File(it, v.arquivo).isFile } == true }.map { it.id }

    /**
     * Vídeo do pai: vem do celular direto para um arquivo na TV (sem passar inteiro pela memória do Stick).
     * Nome, tipo e duração vêm na URL (?titulo=&fim=&duracao=). Nunca sai da TV.
     */
    private fun receberVideoPai(p: Pedido): JSONObject {
        val pasta = pastaPai ?: throw Erro(Response.Status.NOT_FOUND, "Não encontrado.")
        val tamanho = p.s.headers["content-length"]?.toLongOrNull() ?: 0L
        if (tamanho <= 0) throw Erro(Response.Status.BAD_REQUEST, "Escolha um vídeo.")
        if (tamanho > MAX_VIDEO_PAI) throw Erro(Response.Status.PAYLOAD_TOO_LARGE, "Vídeo grande demais. Grave até 1 minuto (em 720p ou 1080p).")
        if (loja.catalogo.brincar.videos.size >= MAX_VIDEOS_PAI) throw Erro(Response.Status.BAD_REQUEST, "No máximo $MAX_VIDEOS_PAI vídeos. Apague um para colocar outro.")
        val duracao = p.s.parameters["duracao"]?.firstOrNull()?.toDoubleOrNull()?.toInt() ?: 0
        if (duracao > MAX_SEG_PAI) throw Erro(Response.Status.BAD_REQUEST, "Esse vídeo tem mais de 1 minuto. Grave um mais curto.")
        pasta.mkdirs()
        if (pasta.usableSpace < tamanho + RESERVA_ESPACO) throw Erro(Response.Status.BAD_REQUEST, "A TV está sem espaço. Apague um vídeo antigo.")
        val titulo = (p.s.parameters["titulo"]?.firstOrNull() ?: "").trim().take(60).ifEmpty { "Vídeo do papai" }
        val fim = p.s.parameters["fim"]?.firstOrNull() == "1"

        val entrada = p.s.inputStream
        val cabeca = ByteArray(12)
        var lidos = 0
        while (lidos < 12) { val n = entrada.read(cabeca, lidos, 12 - lidos); if (n < 0) break; lidos += n }
        // MP4 e MOV (iPhone) começam com a caixa "ftyp".
        if (lidos < 12 || String(cabeca, 4, 4, Charsets.ISO_8859_1) != "ftyp") {
            throw Erro(Response.Status.BAD_REQUEST, "Esse arquivo não é um vídeo que a TV toque. Use um vídeo gravado no celular (.mp4 ou .mov).")
        }
        val ext = if (String(cabeca, 8, 4, Charsets.ISO_8859_1) == "qt  ") "mov" else "mp4"
        val id = Loja.novoId("p")
        val tmp = File(pasta, "$id.parte")
        try {
            tmp.outputStream().use { saida ->
                saida.write(cabeca)
                val buf = ByteArray(64 * 1024)
                var falta = tamanho - 12
                while (falta > 0) {
                    val n = entrada.read(buf, 0, minOf(buf.size.toLong(), falta).toInt())
                    if (n < 0) break
                    saida.write(buf, 0, n)
                    falta -= n
                }
                if (falta > 0) throw Erro(Response.Status.BAD_REQUEST, "O envio parou no meio. Tente de novo perto do roteador.")
            }
            val arquivo = File(pasta, "$id.$ext")
            if (!tmp.renameTo(arquivo)) throw Erro(Response.Status.INTERNAL_ERROR, "Não deu para guardar o vídeo.")
            loja.mudar { c -> c.copy(brincar = c.brincar.copy(videos = c.brincar.videos + VideoPai(id, titulo, arquivo.name, duracao, fim, relogio()))) }
        } finally { tmp.delete() }
        return JSONObject().put("ok", true).put("id", id)
    }

    private fun editarVideoPai(id: String, o: JSONObject): JSONObject {
        loja.mudar { c ->
            if (c.brincar.videos.none { it.id == id }) throw Erro(Response.Status.NOT_FOUND, "Esse vídeo não existe mais.")
            c.copy(brincar = c.brincar.copy(videos = c.brincar.videos.map { v ->
                if (v.id != id) v else v.copy(
                    titulo = if (o.has("titulo")) o.optString("titulo").trim().take(60).ifEmpty { v.titulo } else v.titulo,
                    fim = if (o.has("fim")) o.optBoolean("fim") else v.fim,
                )
            }))
        }
        return JSONObject().put("ok", true)
    }

    private fun apagarVideoPai(id: String): JSONObject {
        var arquivo: String? = null
        loja.mudar { c ->
            arquivo = c.brincar.videos.firstOrNull { it.id == id }?.arquivo
            c.copy(brincar = c.brincar.copy(videos = c.brincar.videos.filter { it.id != id }))
        }
        arquivo?.let { a -> pastaPai?.let { File(it, a).delete(); File(it, "$id.erro").delete() } }
        return JSONObject().put("ok", true)
    }

    // ---------------------------------------------------------------- arrumar nomes

    private class Mudanca(val chave: String, val tipo: String, val de: String, val para: String, val capa: String, val aplicar: (Catalogo) -> Catalogo)

    /** O que dá para arrumar no que já está na TV: nomes bagunçados, episódio solto de uma série que existe, filme sem a fileira Filmes. */
    private fun mudancasSugeridas(c: Catalogo): List<Mudanca> {
        val lista = mutableListOf<Mudanca>()
        fun trocaVideo(id: String, f: (Video) -> Video): (Catalogo) -> Catalogo = { k -> k.copy(videos = k.videos.map { if (it.id == id) f(it) else it }) }
        for (s in c.series) {
            if (s.teste) continue
            val novo = Nomes.nomeDeSerie(s.titulo)
            if (novo.isNotBlank() && novo != s.titulo) lista += Mudanca("s:${s.id}:nome", "serie", s.titulo, novo, s.capa) { k -> k.copy(series = k.series.map { if (it.id == s.id) it.copy(titulo = novo) else it }) }
        }
        for (v in c.videos) {
            if (v.teste) continue
            val serie = v.serieId?.let { c.serie(it) }
            if (serie != null) {
                val n = Nomes.organizar(v.titulo, "", listOf(serie.titulo))
                if (n.titulo.isNotBlank() && n.titulo != v.titulo) lista += Mudanca("v:${v.id}:nome", "nome", v.titulo, n.titulo, v.capa, trocaVideo(v.id) { it.copy(titulo = n.titulo) })
                continue
            }
            val n = Nomes.organizar(v.titulo, "", c.series.map { it.titulo })
            val existente = n.serie?.let { nome -> c.series.firstOrNull { it.titulo == nome } }
            when {
                existente != null && !n.filme -> lista += Mudanca("v:${v.id}:serie", "serie-de", v.titulo, "${n.titulo} (na série ${Nomes.nomeDeSerie(existente.titulo).ifBlank { existente.titulo }})", v.capa,
                    { k -> k.copy(videos = k.videos.map { if (it.id == v.id) it.copy(titulo = n.titulo, serieId = existente.id, episodio = n.episodio ?: proximoEpisodio(k, existente.id)) else it }) })
                // Série que ainda não existe: só limpa o nome se não perder o nome da série.
                n.serie == null && n.titulo.isNotBlank() && n.titulo != v.titulo ->
                    lista += Mudanca("v:${v.id}:nome", "nome", v.titulo, n.titulo, v.capa, trocaVideo(v.id) { it.copy(titulo = n.titulo) })
            }
            val filmes = categoriaFilmes(c)
            if (Nomes.ehFilme(n, v.duracaoMin) && (filmes == null || filmes.id !in v.categorias)) {
                lista += Mudanca("v:${v.id}:filme", "filme", v.titulo, "Filmes", v.capa) { k ->
                    var k2 = k
                    val cat = categoriaFilmes(k2) ?: Categoria(Loja.novoId("c"), "Filmes", "claquete").also {
                        if (k2.categorias.size >= MAX_CATEGORIAS) throw Erro(Response.Status.BAD_REQUEST, "No máximo $MAX_CATEGORIAS categorias.")
                        k2 = k2.copy(categorias = k2.categorias + it)
                    }
                    k2.copy(videos = k2.videos.map { if (it.id == v.id && cat.id !in it.categorias) it.copy(categorias = it.categorias + cat.id) else it })
                }
            }
        }
        return lista
    }

    /** {aplicar:false} mostra o que mudaria; {aplicar:true, chaves:[...]} faz só o que o pai marcou. */
    private fun organizar(o: JSONObject): JSONObject {
        if (!o.optBoolean("aplicar")) {
            return JSONObject().put("mudancas", JSONArray(mudancasSugeridas(loja.catalogo).map {
                JSONObject().put("chave", it.chave).put("tipo", it.tipo).put("de", it.de).put("para", it.para).put("capa", it.capa)
            }))
        }
        val escolhidas = o.optJSONArray("chaves").textos().toSet()
        var feitas = 0
        loja.mudar { c0 ->
            var c = c0
            // Recalcula sobre o catálogo de agora: aplica só o que ainda faz sentido.
            for (m in mudancasSugeridas(c0)) if (m.chave in escolhidas) { c = m.aplicar(c); feitas++ }
            c
        }
        return JSONObject().put("ok", true).put("feitas", feitas)
    }

    private fun editarVideo(id: String, o: JSONObject): JSONObject {
        loja.mudar { c0 ->
            var c = c0
            val atual = c.video(id) ?: throw Erro(Response.Status.NOT_FOUND, "Esse vídeo não existe mais.")
            var v = aplicar(atual, o, c)
            serieDoPedido(o, c)?.let { (s, nova) -> if (nova) c = c.copy(series = c.series + s); v = v.copy(serieId = s.id) }
            if (o.has("serie") && o.isNull("serie")) v = v.copy(serieId = null, episodio = null)
            else o.textoOuNull("serie")?.let { v = v.copy(serieId = aplicarSerie(it, c)) }
            if (v.serieId != null && v.episodio == null) v = v.copy(episodio = proximoEpisodio(c, v.serieId!!))
            c = c.copy(videos = c.videos.map { if (it.id == id) v else it })
            if (o.has("destaque")) c = c.copy(destaque = if (o.optBoolean("destaque")) "v:$id" else c.destaque.takeIf { it != "v:$id" })
            c
        }
        limparImagens()
        return JSONObject().put("ok", true)
    }

    private fun apagarVideo(id: String): JSONObject {
        loja.mudar { c -> c.copy(videos = c.videos.filter { it.id != id }, destaque = c.destaque.takeIf { it != "v:$id" }) }
        limparImagens()
        return JSONObject().put("ok", true)
    }

    /** Copia para o vídeo só os campos que vieram no pedido, conferindo cada um. */
    private fun aplicar(v0: Video, o: JSONObject, c: Catalogo): Video {
        var v = v0
        if (o.has("titulo")) v = v.copy(titulo = o.getString("titulo").trim().take(MAX_TITULO))
        if (o.has("fonte") || o.has("endereco")) {
            val fonte = runCatching { Fonte.valueOf(o.optString("fonte", v.fonte.name)) }.getOrElse { throw Erro(Response.Status.BAD_REQUEST, "Tipo de vídeo inválido.") }
            val endereco = o.optString("endereco", v.endereco).trim()
            val ok = when (fonte) {
                Fonte.YOUTUBE -> Regex("^[A-Za-z0-9_-]{11}$").matches(endereco)
                Fonte.ARQUIVO -> endereco.startsWith("https://") && endereco.length < 2000
            }
            if (!ok) throw Erro(Response.Status.BAD_REQUEST, "Link do vídeo inválido.")
            v = v.copy(fonte = fonte, endereco = endereco)
        }
        if (o.has("capa")) v = v.copy(capa = imagemValida(o.optString("capa")), fundo = imagemValida(o.optString("capa")))
        if (o.has("fundo")) v = v.copy(fundo = imagemValida(o.optString("fundo")).ifEmpty { v.capa })
        if (o.has("duracaoMin")) v = v.copy(duracaoMin = o.optInt("duracaoMin").coerceIn(0, 600))
        if (o.has("categorias")) v = v.copy(categorias = o.optJSONArray("categorias").textos().filter { id -> c.categoria(id) != null }.distinct())
        if (o.has("perfis")) v = v.copy(perfis = o.optJSONArray("perfis").textos().filter { id -> c.perfil(id) != null }.toSet())
        if (o.has("publicado")) v = v.copy(publicado = o.optBoolean("publicado", true))
        if (o.has("episodio")) v = v.copy(episodio = if (o.isNull("episodio")) null else o.optInt("episodio").coerceIn(0, 9999))
        if (v.titulo.isBlank()) throw Erro(Response.Status.BAD_REQUEST, "Dê um nome para o vídeo.")
        if (v.endereco.isBlank()) throw Erro(Response.Status.BAD_REQUEST, "Falta o link do vídeo.")
        return v.copy(teste = v.teste && !o.has("endereco"))
    }

    private fun aplicarSerie(id: String, c: Catalogo): String =
        c.serie(id)?.id ?: throw Erro(Response.Status.BAD_REQUEST, "Essa série não existe mais.")

    /** "novaSerie": {titulo, capa} cria uma série junto com o vídeo. */
    private fun serieDoPedido(o: JSONObject, c: Catalogo): Pair<Serie, Boolean>? {
        val nova = o.optJSONObject("novaSerie")
        if (nova != null) {
            val titulo = nova.optString("titulo").trim().take(MAX_TITULO)
            if (titulo.isEmpty()) throw Erro(Response.Status.BAD_REQUEST, "Dê um nome para a série.")
            c.series.firstOrNull { it.titulo.equals(titulo, ignoreCase = true) }?.let { return it to false }
            val capa = imagemValida(nova.optString("capa"))
            return Serie(Loja.novoId("s"), titulo, capa, imagemValida(nova.optString("fundo")).ifEmpty { capa }) to true
        }
        return o.textoOuNull("serie")?.let { (c.serie(it) ?: throw Erro(Response.Status.BAD_REQUEST, "Essa série não existe mais.")) to false }
    }

    private fun proximoEpisodio(c: Catalogo, serieId: String): Int =
        (c.videos.filter { it.serieId == serieId }.mapNotNull { it.episodio }.maxOrNull() ?: 0) + 1

    // ---------------------------------------------------------------- séries

    private fun criarSerie(o: JSONObject): JSONObject {
        val titulo = o.optString("titulo").trim().take(MAX_TITULO)
        if (titulo.isEmpty()) throw Erro(Response.Status.BAD_REQUEST, "Dê um nome para a série.")
        val capa = imagemValida(o.optString("capa"))
        val s = Serie(Loja.novoId("s"), titulo, capa, imagemValida(o.optString("fundo")).ifEmpty { capa })
        loja.mudar { c -> c.copy(series = c.series + s) }
        return JSONObject().put("ok", true).put("id", s.id)
    }

    private fun editarSerie(id: String, o: JSONObject): JSONObject {
        loja.mudar { c ->
            val s0 = c.serie(id) ?: throw Erro(Response.Status.NOT_FOUND, "Essa série não existe mais.")
            var s = s0
            if (o.has("titulo")) s = s.copy(titulo = o.getString("titulo").trim().take(MAX_TITULO).ifEmpty { s.titulo })
            if (o.has("capa")) imagemValida(o.optString("capa")).let { s = s.copy(capa = it, fundo = it) }
            if (o.has("fundo")) s = s.copy(fundo = imagemValida(o.optString("fundo")).ifEmpty { s.capa })
            var videos = c.videos
            // Nova ordem dos episódios: lista de ids.
            o.optJSONArray("ordem")?.textos()?.let { ordem ->
                videos = videos.map { v -> if (v.serieId == id && v.id in ordem) v.copy(episodio = ordem.indexOf(v.id) + 1) else v }
            }
            // Mesmas categorias / perfis / publicado para a série toda.
            if (o.has("categorias") || o.has("perfis") || o.has("publicado")) {
                val campos = JSONObject().apply {
                    if (o.has("categorias")) put("categorias", o.get("categorias"))
                    if (o.has("perfis")) put("perfis", o.get("perfis"))
                    if (o.has("publicado")) put("publicado", o.get("publicado"))
                }
                videos = videos.map { v -> if (v.serieId == id) aplicar(v, campos, c) else v }
            }
            var cat = c.copy(series = c.series.map { if (it.id == id) s else it }, videos = videos)
            if (o.has("destaque")) cat = cat.copy(destaque = if (o.optBoolean("destaque")) "s:$id" else cat.destaque.takeIf { it != "s:$id" })
            cat
        }
        limparImagens()
        return JSONObject().put("ok", true)
    }

    private fun apagarSerie(id: String, apagarVideos: Boolean): JSONObject {
        loja.mudar { c ->
            val removidos = c.videos.filter { it.serieId == id }.map { "v:" + it.id }.toSet()
            c.copy(
                series = c.series.filter { it.id != id },
                videos = if (apagarVideos) c.videos.filter { it.serieId != id }
                else c.videos.map { if (it.serieId == id) it.copy(serieId = null, episodio = null) else it },
                destaque = c.destaque.takeIf { it != "s:$id" && !(apagarVideos && it in removidos) },
            )
        }
        limparImagens()
        return JSONObject().put("ok", true)
    }

    // ---------------------------------------------------------------- categorias e fileiras

    private fun criarCategoria(o: JSONObject): JSONObject {
        val nome = o.optString("nome").trim().take(40)
        if (nome.isEmpty()) throw Erro(Response.Status.BAD_REQUEST, "Dê um nome para a categoria.")
        val cat = Categoria(Loja.novoId("c"), nome, icone(o.optString("icone")))
        loja.mudar { c ->
            if (c.categorias.size >= MAX_CATEGORIAS) throw Erro(Response.Status.BAD_REQUEST, "No máximo $MAX_CATEGORIAS categorias.")
            c.copy(categorias = c.categorias + cat)
        }
        return JSONObject().put("ok", true).put("id", cat.id)
    }

    private fun editarCategoria(id: String, o: JSONObject): JSONObject {
        loja.mudar { c ->
            if (c.categoria(id) == null) throw Erro(Response.Status.NOT_FOUND, "Essa categoria não existe mais.")
            c.copy(categorias = c.categorias.map { k ->
                if (k.id != id) k else k.copy(
                    nome = o.optString("nome", k.nome).trim().take(40).ifEmpty { k.nome },
                    icone = if (o.has("icone")) icone(o.optString("icone")) else k.icone,
                )
            })
        }
        return JSONObject().put("ok", true)
    }

    private fun apagarCategoria(id: String): JSONObject {
        loja.mudar { c ->
            c.copy(
                categorias = c.categorias.filter { it.id != id },
                videos = c.videos.map { v -> if (id in v.categorias) v.copy(categorias = v.categorias - id) else v },
                fileiras = c.fileiras.filter { it.id != ConfigFileira.categoria(id) },
            )
        }
        return JSONObject().put("ok", true)
    }

    private fun salvarFileiras(o: JSONObject): JSONObject {
        val lista = o.optJSONArray("fileiras").objetos().map { ConfigFileira(it.getString("id"), it.optBoolean("ligada", true)) }
        loja.mudar { c -> c.copy(fileiras = lista) }
        return JSONObject().put("ok", true)
    }

    private fun salvarAjustes(o: JSONObject): JSONObject {
        if (o.has("falar")) loja.mudar { c -> c.copy(falar = o.optBoolean("falar", true)) }
        if (o.has("autoplay")) loja.mudar { c -> c.copy(autoplay = o.optBoolean("autoplay", true)) }
        return JSONObject().put("ok", true)
    }

    private fun salvarNome(o: JSONObject): JSONObject {
        val nome = if (o.isNull("nome")) null else o.optString("nome").trim().ifEmpty { null }
        if (nome != null && nome.length > Formato.MAX_NOME) throw Erro(Response.Status.BAD_REQUEST, "Use até ${Formato.MAX_NOME} letras.")
        loja.mudar { c -> c.copy(nome = nome) }
        return JSONObject().put("ok", true)
    }

    private fun salvarDestaque(o: JSONObject): JSONObject {
        val chave = if (o.isNull("chave")) null else o.optString("chave").ifEmpty { null }
        loja.mudar { c ->
            if (chave != null) {
                val existe = (chave.startsWith("v:") && c.video(chave.drop(2)) != null) || (chave.startsWith("s:") && c.serie(chave.drop(2)) != null)
                if (!existe) throw Erro(Response.Status.BAD_REQUEST, "Escolha um vídeo ou série.")
            }
            c.copy(destaque = chave)
        }
        return JSONObject().put("ok", true)
    }

    // ---------------------------------------------------------------- perfis

    private fun criarPerfil(o: JSONObject): JSONObject {
        val nome = o.optString("nome").trim().take(24)
        if (nome.isEmpty()) throw Erro(Response.Status.BAD_REQUEST, "Dê um nome para o perfil.")
        var id = ""
        loja.mudar { c ->
            if (c.perfis.size >= MAX_PERFIS) throw Erro(Response.Status.BAD_REQUEST, "No máximo $MAX_PERFIS perfis.")
            val foto = imagemValida(o.optString("foto")).ifEmpty { "file:///android_asset/teste/perfil-${c.perfis.size % 2 + 1}.webp" }
            val p = Perfil(Loja.novoId("p"), nome, foto, true)
            id = p.id
            c.copy(perfis = c.perfis + p)
        }
        return JSONObject().put("ok", true).put("id", id)
    }

    private fun editarPerfil(id: String, o: JSONObject): JSONObject {
        loja.mudar { c ->
            val p0 = c.perfil(id) ?: throw Erro(Response.Status.NOT_FOUND, "Esse perfil não existe mais.")
            val p = aplicarTempo(p0.copy(
                nome = o.optString("nome", p0.nome).trim().take(24).ifEmpty { p0.nome },
                foto = if (o.has("foto")) imagemValida(o.optString("foto")).ifEmpty { p0.foto } else p0.foto,
                ativo = o.optBoolean("ativo", p0.ativo),
            ), o)
            val novos = c.perfis.map { if (it.id == id) p else it }
            if (novos.none { it.ativo }) throw Erro(Response.Status.BAD_REQUEST, "Pelo menos um perfil precisa ficar ligado.")
            c.copy(perfis = novos)
        }
        limparImagens()
        return JSONObject().put("ok", true)
    }

    /** Limite do dia, horário permitido e tolerância (só os campos que vieram no pedido). */
    private fun aplicarTempo(p0: Perfil, o: JSONObject): Perfil {
        var p = p0
        if (o.has("limiteMin")) {
            val m = if (o.isNull("limiteMin")) null else o.optInt("limiteMin", -1)
            if (m != null && m !in 5..600) throw Erro(Response.Status.BAD_REQUEST, "O limite precisa ficar entre 5 minutos e 10 horas.")
            p = p.copy(limiteMin = m)
        }
        if (o.has("inicioMin") || o.has("fimMin")) {
            val ini = if (o.isNull("inicioMin")) null else o.optInt("inicioMin", -1)
            val fim = if (o.isNull("fimMin")) null else o.optInt("fimMin", -1)
            if ((ini == null) != (fim == null)) throw Erro(Response.Status.BAD_REQUEST, "Escolha o começo e o fim do horário.")
            if (ini != null && fim != null && (ini !in 0..1439 || fim !in 1..1440 || ini >= fim)) {
                throw Erro(Response.Status.BAD_REQUEST, "O fim do horário precisa ser depois do começo.")
            }
            p = p.copy(inicioMin = ini, fimMin = fim)
        }
        if (o.has("toleranciaMin")) {
            val t = o.optInt("toleranciaMin", -1)
            if (t !in 0..60) throw Erro(Response.Status.BAD_REQUEST, "A tolerância vai de 0 a 60 minutos.")
            p = p.copy(toleranciaMin = t)
        }
        return p
    }

    private fun darMaisTempo(perfil: String, o: JSONObject): JSONObject {
        val t = tempo ?: throw Erro(Response.Status.NOT_FOUND, "Não disponível.")
        if (loja.catalogo.perfil(perfil) == null) throw Erro(Response.Status.NOT_FOUND, "Esse perfil não existe mais.")
        val minutos = o.optInt("minutos", 0)
        if (minutos !in 5..240) throw Erro(Response.Status.BAD_REQUEST, "Escolha de 5 minutos a 4 horas.")
        t.darMais(perfil, minutos)
        return JSONObject().put("ok", true)
    }

    private fun apagarPerfil(id: String): JSONObject {
        loja.mudar { c ->
            val restantes = c.perfis.filter { it.id != id }
            if (restantes.isEmpty()) throw Erro(Response.Status.BAD_REQUEST, "Precisa ter pelo menos um perfil.")
            if (restantes.none { it.ativo }) throw Erro(Response.Status.BAD_REQUEST, "Ligue outro perfil antes de apagar este.")
            c.copy(
                perfis = restantes,
                // Vídeo que era só deste perfil fica escondido (não vira "para todos").
                videos = c.videos.map { v ->
                    if (id !in v.perfis) v else (v.perfis - id).let { r -> if (r.isEmpty()) v.copy(perfis = emptySet(), publicado = false) else v.copy(perfis = r) }
                },
            )
        }
        limparImagens()
        return JSONObject().put("ok", true)
    }

    // ---------------------------------------------------------------- imagens

    /** Recebe uma imagem já reduzida pelo celular e guarda na TV. */
    private fun salvarImagem(dados: ByteArray): JSONObject {
        val ext = tipoImagem(dados) ?: throw Erro(Response.Status.BAD_REQUEST, "Envie uma foto (JPG, PNG ou WebP).")
        if (dados.size > MAX_IMAGEM) throw Erro(Response.Status.BAD_REQUEST, "Foto grande demais.")
        pastaImagens.mkdirs()
        val nome = Loja.novoId("i") + "." + ext
        File(pastaImagens, nome).writeBytes(dados)
        return JSONObject().put("ok", true).put("ref", "imagem:$nome").put("url", "/img/$nome")
    }

    private fun imagem(nome: String): Response {
        val f = File(pastaImagens, nomeSeguro(nome))
        if (!f.isFile) throw Erro(Response.Status.NOT_FOUND, "Não encontrado.")
        return newFixedLengthResponse(Response.Status.OK, mime(f.name), f.inputStream(), f.length())
            .apply { addHeader("Cache-Control", "private, max-age=31536000, immutable") }
    }

    private fun imagemValida(ref: String): String {
        val r = ref.trim()
        return when {
            r.isEmpty() -> ""
            r.startsWith("imagem:") -> "imagem:" + nomeSeguro(r.removePrefix("imagem:")).also {
                if (!File(pastaImagens, it).isFile) throw Erro(Response.Status.BAD_REQUEST, "Essa foto não chegou na TV. Envie de novo.")
            }
            r.startsWith("https://") && r.length < 2000 -> r
            r.startsWith("file:///android_asset/teste/") -> r
            else -> throw Erro(Response.Status.BAD_REQUEST, "Imagem inválida.")
        }
    }

    /** Apaga fotos que ninguém usa mais (as recém-enviadas esperam um dia, caso o cadastro ainda esteja aberto). */
    private fun limparImagens() {
        val c = loja.catalogo
        val usadas = (c.videos.flatMap { listOf(it.capa, it.fundo) } + c.series.flatMap { listOf(it.capa, it.fundo) } + c.perfis.map { it.foto })
            .filter { it.startsWith("imagem:") }.map { it.removePrefix("imagem:") }.toSet()
        val limite = relogio() - 86_400_000L
        pastaImagens.listFiles()?.forEach { f -> if (f.name !in usadas && f.lastModified() < limite) f.delete() }
    }

    // ---------------------------------------------------------------- backup

    private fun backup(): Response {
        val c = loja.catalogo
        val imagens = JSONObject()
        pastaImagens.listFiles()?.forEach { f -> imagens.put(f.name, Base64.getEncoder().encodeToString(f.readBytes())) }
        val raiz = JSONObject().put("tipo", "vagalume-backup").put("versaoApp", versaoApp).put("criadoEm", relogio())
            .put("catalogo", Formato.paraJson(c)).put("imagens", imagens)
        val bytes = raiz.toString().toByteArray(Charsets.UTF_8)
        return newFixedLengthResponse(Response.Status.OK, "application/json", ByteArrayInputStream(bytes), bytes.size.toLong()).apply {
            addHeader("Content-Disposition", "attachment; filename=\"vagalume-backup.json\"")
            addHeader("Cache-Control", "no-store")
        }
    }

    private fun restaurar(corpo: ByteArray): JSONObject {
        val raiz = runCatching { JSONObject(String(corpo, Charsets.UTF_8)) }.getOrNull()
        if (raiz == null || raiz.optString("tipo") != "vagalume-backup") throw Erro(Response.Status.BAD_REQUEST, "Esse arquivo não é um backup do Vagalume.")
        val cat = runCatching { Formato.ler(raiz.getJSONObject("catalogo")) }.getOrElse { throw Erro(Response.Status.BAD_REQUEST, "O backup está estragado.") }
        if (cat.perfis.isEmpty()) throw Erro(Response.Status.BAD_REQUEST, "O backup está estragado.")
        pastaImagens.mkdirs()
        raiz.optJSONObject("imagens")?.let { imgs ->
            for (nome in imgs.keys()) {
                val bytes = runCatching { Base64.getDecoder().decode(imgs.getString(nome)) }.getOrNull() ?: continue
                if (tipoImagem(bytes) != null && bytes.size <= MAX_IMAGEM) File(pastaImagens, nomeSeguro(nome)).writeBytes(bytes)
            }
        }
        loja.substituir(cat.copy(perfis = cat.perfis.let { p -> if (p.none { it.ativo }) p.mapIndexed { i, x -> if (i == 0) x.copy(ativo = true) else x } else p }))
        return JSONObject().put("ok", true).put("videos", cat.videos.size)
    }

    private fun apagarTestes(): JSONObject {
        loja.mudar { c ->
            val series = c.series.filter { !it.teste }
            val videos = c.videos.filter { !it.teste }
            val chaves = videos.map { "v:" + it.id }.toSet() + series.map { "s:" + it.id }
            c.copy(series = series, videos = videos, destaque = c.destaque.takeIf { it in chaves })
        }
        return JSONObject().put("ok", true)
    }

    private fun instalarAtualizacao(acao: String?): JSONObject {
        val a = atualizacoes ?: throw Erro(Response.Status.NOT_FOUND, "Não disponível.")
        if (acao == "verificar") { a.verificar(); return a.estado() }
        a.instalar()?.let { throw Erro(Response.Status.BAD_REQUEST, it) }
        return JSONObject().put("ok", true)
    }

    // ---------------------------------------------------------------- arquivos da página

    private fun estatico(caminho: String): Response {
        val nome = when (caminho) {
            "/", "/index.html" -> "index.html"
            else -> caminho.removePrefix("/").takeIf { it in ESTATICOS } ?: throw Erro(Response.Status.NOT_FOUND, "Não encontrado.")
        }
        if (nome == "index.html") {
            // A versão vai no endereço do script: o app salvo na tela do celular (PWA) não fica preso no painel antigo.
            val html = (abrirRecurso("painel/index.html")?.use { String(it.readBytes()) } ?: throw Erro(Response.Status.NOT_FOUND, "Não encontrado."))
                .replace("/painel.js\"", "/painel.js?v=$versaoApp\"").replace("/painel.css\"", "/painel.css?v=$versaoApp\"")
            return newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html).apply { addHeader("Cache-Control", "no-cache") }
        }
        return recurso("painel/$nome").apply {
            addHeader("Cache-Control", "no-cache")
        }
    }

    private fun recurso(caminho: String): Response {
        val bytes = abrirRecurso(caminho)?.use { it.readBytes() } ?: throw Erro(Response.Status.NOT_FOUND, "Não encontrado.")
        return newFixedLengthResponse(Response.Status.OK, mime(caminho), ByteArrayInputStream(bytes), bytes.size.toLong())
    }

    // ---------------------------------------------------------------- utilidades

    private fun lerCorpo(s: IHTTPSession): ByteArray {
        // O vídeo do pai é lido direto para o arquivo, depois de conferir o PIN.
        if (s.uri == "/api/pai" && s.method == Method.POST) return ByteArray(0)
        val tamanho = s.headers["content-length"]?.toLongOrNull() ?: 0L
        if (tamanho <= 0) return ByteArray(0)
        val limite = if (s.uri == "/api/backup") MAX_BACKUP else if (s.uri == "/api/imagem") MAX_IMAGEM.toLong() else MAX_JSON
        if (tamanho > limite) throw Erro(Response.Status.PAYLOAD_TOO_LARGE, "Arquivo grande demais.")
        val buf = ByteArray(tamanho.toInt())
        var lido = 0
        while (lido < buf.size) {
            val n = s.inputStream.read(buf, lido, buf.size - lido)
            if (n < 0) break
            lido += n
        }
        return if (lido == buf.size) buf else buf.copyOf(lido)
    }

    private fun json(o: JSONObject) = json(Response.Status.OK, o)
    private fun json(status: Response.Status, o: JSONObject): Response =
        newFixedLengthResponse(status, "application/json; charset=utf-8", o.toString()).apply { addHeader("Cache-Control", "no-store") }

    private fun JSONObject.textoOuNull(campo: String): String? = if (!has(campo) || isNull(campo)) null else optString(campo).ifEmpty { null }

    companion object {
        const val PORTA = 8765
        const val COOKIE = "vagalume"
        const val MAX_TITULO = 120
        /** Vídeo do pai: até ~1 min (1080p do celular dá uns 60–130 MB), no máximo 10, guardando espaço livre na TV. */
        const val MAX_VIDEO_PAI = 150L * 1024 * 1024
        const val MAX_VIDEOS_PAI = 10
        const val MAX_SEG_PAI = 75
        const val RESERVA_ESPACO = 300L * 1024 * 1024
        /** Prioridade 4 = "segundo plano" no Android (nice 10). */
        const val PRIORIDADE = 4
        const val MAX_LOTE = 200
        const val MAX_PERFIS = 4
        const val MAX_CATEGORIAS = 20
        const val MAX_IMAGEM = 3 * 1024 * 1024
        const val MAX_JSON = 2L * 1024 * 1024
        const val MAX_BACKUP = 60L * 1024 * 1024
        val ICONES = listOf("pata", "livro", "musica", "estrela", "lua", "coracao", "carro", "bola", "foguete", "flor", "peixe", "sol", "dino", "pincel", "claquete")
        private val ESTATICOS = setOf("painel.js", "painel.css", "nunito.ttf", "icone.svg", "manifest.json")

        fun icone(nome: String) = nome.takeIf { it in ICONES } ?: "estrela"

        fun nomeSeguro(nome: String): String {
            val n = nome.substringAfterLast('/').substringAfterLast('\\')
            if (!Regex("^[A-Za-z0-9._-]{1,80}$").matches(n) || n.startsWith(".")) throw Erro(Response.Status.NOT_FOUND, "Não encontrado.")
            return n
        }

        fun tipoImagem(b: ByteArray): String? = when {
            b.size > 3 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() -> "jpg"
            b.size > 8 && b[0] == 0x89.toByte() && b[1] == 'P'.code.toByte() && b[2] == 'N'.code.toByte() && b[3] == 'G'.code.toByte() -> "png"
            b.size > 12 && String(b, 0, 4) == "RIFF" && String(b, 8, 4) == "WEBP" -> "webp"
            else -> null
        }

        fun mime(nome: String) = when (nome.substringAfterLast('.').lowercase()) {
            "html" -> "text/html; charset=utf-8"
            "js" -> "text/javascript; charset=utf-8"
            "css" -> "text/css; charset=utf-8"
            "json" -> "application/json; charset=utf-8"
            "svg" -> "image/svg+xml"
            "ttf" -> "font/ttf"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "application/octet-stream"
        }

        fun tempoHumano(seg: Int) = if (seg < 60) "$seg segundos" else "${(seg + 59) / 60} minutos"

        /** Só aceita pedidos de aparelhos da própria casa. */
        fun origemLocal(ip: String?): Boolean {
            if (ip.isNullOrBlank()) return false
            val endereco = runCatching { InetAddress.getByName(ip.removePrefix("::ffff:")) }.getOrNull() ?: return false
            if (endereco.isLoopbackAddress || endereco.isSiteLocalAddress || endereco.isLinkLocalAddress) return true
            val b = endereco.address
            return b.size == 16 && (b[0].toInt() and 0xFE) == 0xFC // IPv6 da rede local (fc00::/7)
        }

        /** O endereço digitado precisa ser o número da TV (ou localhost), nunca um nome de site. */
        fun hostPermitido(host: String?): Boolean {
            if (host.isNullOrBlank()) return false
            val h = host.trim().lowercase()
            if (h.startsWith("[")) return h.substringBefore("]").length > 2
            val semPorta = h.substringBefore(':')
            return semPorta == "localhost" || semPorta == app.vagalume.sistema.Mdns.NOME || Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(semPorta)
        }
    }
}
