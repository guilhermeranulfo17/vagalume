package app.vagalume

import app.vagalume.dados.Formato
import app.vagalume.dados.Loja
import app.vagalume.dados.Repositorio
import app.vagalume.painel.Link
import app.vagalume.painel.Links
import app.vagalume.painel.Painel
import app.vagalume.painel.Seguranca
import app.vagalume.painel.Youtube
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files

/** Prova que o painel recusa quem não tem PIN e que o cadastro pelo celular chega na TV. */
@RunWith(RobolectricTestRunner::class)
class PainelTest {

    private lateinit var pasta: File
    private lateinit var loja: Loja
    private lateinit var seg: Seguranca
    private lateinit var painel: Painel
    private var agora = 1_800_000_000_000L
    private var porta = 0

    /** YouTube de mentira: os testes não dependem da internet. */
    private class YoutubeFalso : Youtube() {
        override fun video(id: String) = when (id) {
            "bloqueado00" -> Info("", "", "https://i.ytimg.com/vi/$id/hqdefault.jpg", Status.NAO_INCORPORA)
            "naoexiste00" -> Info("", "", "", Status.NAO_ACHOU)
            "lunaescova1" -> Info("O SHOW DA LUNA! Episódio Completo 🌙 A Escova | T1 E5 | Desenho Animado", "O Show da Luna", "https://i.ytimg.com/vi/$id/hqdefault.jpg", Status.OK)
            "moanafilme1" -> Info("Moana | Filme Completo Dublado", "Canal", "https://i.ytimg.com/vi/$id/hqdefault.jpg", Status.OK)
            else -> Info("Vídeo $id (Official Video) #kids", "Canal", "https://i.ytimg.com/vi/$id/maxresdefault.jpg", Status.OK)
        }
        override fun playlist(id: String) = Info("Lista $id", "Canal", "https://i.ytimg.com/vi/x/hqdefault.jpg", Status.OK)
    }

    /** Internet Archive de mentira: uma página com um vídeo e outra com três. */
    private class ArchiveFalso : app.vagalume.painel.InternetArchive() {
        override fun metadados(id: String): JSONObject? = when (id) {
            "umfilme" -> JSONObject("""{"metadata":{"title":"Filme Antigo (1940)","licenseurl":"http://creativecommons.org/publicdomain/mark/1.0/"},
                "files":[{"name":"filme.mp4","format":"h.264","source":"derivative","original":"filme.mpeg","length":"3900"}]}""")
            "colecao" -> JSONObject("""{"metadata":{"title":"Coleção de Desenhos"},
                "files":[{"name":"a.mp4","format":"MPEG4","source":"original","length":"300"},{"name":"b.mp4","format":"MPEG4","source":"original"},{"name":"c.mp4","format":"MPEG4","source":"original"}]}""")
            else -> null
        }
    }

    @Before fun ligar() {
        pasta = Files.createTempDirectory("painel").toFile()
        val semente = File("src/main/assets/teste/catalogo.json").readText()
        loja = Loja(File(pasta, "catalogo.json")) { Repositorio.marcarTeste(Formato.ler(semente)) }
        seg = Seguranca(File(pasta, "seguranca.json")) { agora }
        painel = Painel(0, loja, seg, YoutubeFalso(), File(pasta, "imagens"), "9.9.9", { nome ->
            File("src/main/assets/$nome").takeIf { it.isFile }?.inputStream()
        }, relogio = { agora }, archive = ArchiveFalso())
        painel.start(5000, false)
        porta = painel.listeningPort
    }

    @After fun desligar() { painel.stop(); pasta.deleteRecursively() }

    private class Resp(val codigo: Int, val corpo: String, val cookie: String?) {
        val json: JSONObject get() = JSONObject(corpo)
    }

    private fun pedir(
        metodo: String, caminho: String, corpo: String? = null, cookie: String? = null,
        cabecalhoApp: Boolean = true,
    ): Resp {
        val c = URL("http://127.0.0.1:$porta$caminho").openConnection() as HttpURLConnection
        c.requestMethod = metodo
        if (cabecalhoApp) c.setRequestProperty("X-Vagalume", "1")
        if (cookie != null) c.setRequestProperty("Cookie", "${Painel.COOKIE}=$cookie")
        if (corpo != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(corpo.toByteArray()) }
        }
        val codigo = c.responseCode
        val texto = (if (codigo < 400) c.inputStream else c.errorStream)?.bufferedReader()?.readText() ?: ""
        val cookie2 = c.headerFields["Set-Cookie"]?.firstOrNull()?.substringAfter("=")?.substringBefore(";")
        return Resp(codigo, texto, cookie2)
    }

    private fun criarPinEEntrar(pin: String = "4321"): String {
        val codigo = seg.novoCodigo()
        val r = pedir("POST", "/api/pin", """{"pin":"$pin","codigo":"$codigo"}""")
        assertEquals(200, r.codigo)
        return r.cookie!!
    }

    // ------------------------------------------------------------ segurança

    @Test fun semPinNadaDeDados() {
        for (caminho in listOf("/api/tudo", "/api/backup", "/img/x.jpg", "/asset/teste/perfil-1.webp", "/api/atualizacao")) {
            assertEquals(caminho, 401, pedir("GET", caminho).codigo)
        }
        assertEquals(401, pedir("POST", "/api/videos", """{"titulo":"x","fonte":"YOUTUBE","endereco":"abcdefghijk"}""").codigo)
        assertEquals(401, pedir("DELETE", "/api/videos/spring").codigo)
        assertEquals(5, loja.catalogo.videos.size)
    }

    @Test fun sessaoInventadaNaoEntra() {
        criarPinEEntrar()
        assertEquals(401, pedir("GET", "/api/tudo", cookie = "a".repeat(64)).codigo)
    }

    @Test fun primeiroPinPrecisaDoCodigoDoQr() {
        assertEquals(401, pedir("POST", "/api/pin", """{"pin":"1234","codigo":"ERRADO"}""").codigo)
        assertEquals(401, pedir("POST", "/api/pin", """{"pin":"1234"}""").codigo)
        assertFalse(seg.temPin)
        val cookie = criarPinEEntrar("1234")
        assertTrue(seg.temPin)
        assertEquals(200, pedir("GET", "/api/tudo", cookie = cookie).codigo)
    }

    @Test fun codigoDoQrValeUmaVezSo() {
        val codigo = seg.novoCodigo()
        assertEquals(200, pedir("POST", "/api/pin", """{"pin":"1234","codigo":"$codigo"}""").codigo)
        assertEquals(401, pedir("POST", "/api/pin", """{"pin":"9999","codigo":"$codigo"}""").codigo)
    }

    @Test fun codigoDoQrVence() {
        val codigo = seg.novoCodigo()
        agora += 16 * 60_000L
        assertEquals(401, pedir("POST", "/api/pin", """{"pin":"1234","codigo":"$codigo"}""").codigo)
    }

    @Test fun pinErradoBloqueiaDepoisDeCincoTentativas() {
        criarPinEEntrar("4321")
        repeat(4) { assertEquals(401, pedir("POST", "/api/entrar", """{"pin":"0000"}""").codigo) }
        val quinta = pedir("POST", "/api/entrar", """{"pin":"0000"}""")
        assertTrue(quinta.json.getInt("esperaSeg") > 0)
        // Bloqueado: nem o PIN certo entra.
        assertEquals(401, pedir("POST", "/api/entrar", """{"pin":"4321"}""").codigo)
        agora += 31_000
        val certo = pedir("POST", "/api/entrar", """{"pin":"4321"}""")
        assertEquals(200, certo.codigo)
        assertNotNull(certo.cookie)
    }

    @Test fun bloqueioContinuaDepoisDeReiniciar() {
        criarPinEEntrar("4321")
        repeat(5) { pedir("POST", "/api/entrar", """{"pin":"0000"}""") }
        val depois = Seguranca(File(pasta, "seguranca.json")) { agora }
        assertTrue(depois.esperaSeg() > 0)
    }

    @Test fun pinNaoFicaGuardadoEmTexto() {
        criarPinEEntrar("80234")
        val arquivo = File(pasta, "seguranca.json").readText()
        assertFalse(arquivo.contains("80234"))
    }

    @Test fun sairDesligaASessao() {
        val cookie = criarPinEEntrar()
        assertEquals(200, pedir("POST", "/api/sair", cookie = cookie).codigo)
        assertEquals(401, pedir("GET", "/api/tudo", cookie = cookie).codigo)
    }

    @Test fun pedidoSemCabecalhoDoAppERecusado() {
        val cookie = criarPinEEntrar()
        val r = pedir("POST", "/api/videos", """{"titulo":"x","fonte":"YOUTUBE","endereco":"abcdefghijk"}""", cookie = cookie, cabecalhoApp = false)
        assertEquals(403, r.codigo)
    }

    /** Pedido "cru" para poder trocar o cabeçalho Host (o Java não deixa de outro jeito). */
    private fun statusComHost(host: String): Int = java.net.Socket("127.0.0.1", porta).use { s ->
        s.getOutputStream().write("GET /api/estado HTTP/1.1\r\nHost: $host\r\nConnection: close\r\n\r\n".toByteArray())
        s.getInputStream().bufferedReader().readLine().split(' ')[1].toInt()
    }

    @Test fun enderecoComNomeDeSiteERecusado() {
        assertEquals(403, statusComHost("golpe.exemplo.com"))
        assertEquals(403, statusComHost("golpe.exemplo.com:8765"))
        assertEquals(200, statusComHost("192.168.0.10:8765"))
    }

    @Test fun soAceitaRedeDeCasa() {
        assertTrue(Painel.origemLocal("192.168.1.20"))
        assertTrue(Painel.origemLocal("10.0.0.5"))
        assertTrue(Painel.origemLocal("172.20.1.1"))
        assertTrue(Painel.origemLocal("127.0.0.1"))
        assertTrue(Painel.origemLocal("::ffff:192.168.0.3"))
        assertFalse(Painel.origemLocal("8.8.8.8"))
        assertFalse(Painel.origemLocal("200.147.3.4"))
        assertFalse(Painel.origemLocal(null))
    }

    @Test fun arquivoForaDaPastaNaoSai() {
        val cookie = criarPinEEntrar()
        assertEquals(404, pedir("GET", "/img/..%2Fseguranca.json", cookie = cookie).codigo)
        assertEquals(404, pedir("GET", "/asset/teste/..%2F..%2FAndroidManifest.xml", cookie = cookie).codigo)
        assertEquals(404, pedir("GET", "/../seguranca.json").codigo)
    }

    @Test fun paginaAbreSemPin() {
        val r = pedir("GET", "/")
        assertEquals(200, r.codigo)
        assertTrue(r.corpo.contains("<html"))
    }

    // ------------------------------------------------------------ cadastro

    @Test fun cadastrarVideoPeloCelularApareceNaTv() {
        val cookie = criarPinEEntrar()
        val link = pedir("POST", "/api/link", """{"url":"https://youtu.be/dQw4w9WgXcQ?si=abc"}""", cookie = cookie).json
        assertEquals("video", link.getString("tipo"))
        assertEquals("Vídeo dQw4w9WgXcQ", link.getString("titulo")) // sem "(Official Video)" e sem #hashtag
        val corpo = JSONObject().put("titulo", link.getString("titulo")).put("fonte", "YOUTUBE").put("endereco", link.getString("id"))
            .put("capa", link.getString("capa")).put("categorias", org.json.JSONArray(listOf("bichos"))).toString()
        val r = pedir("POST", "/api/videos", corpo, cookie = cookie)
        assertEquals(200, r.codigo)
        val v = loja.catalogo.video(r.json.getString("id"))!!
        assertEquals("dQw4w9WgXcQ", v.endereco)
        assertEquals(listOf("bichos"), v.categorias)
        assertTrue(v.publicado)
    }

    @Test fun avisaVideoQueNaoDeixaTocarForaDoYoutube() {
        val cookie = criarPinEEntrar()
        val link = pedir("POST", "/api/link", """{"url":"https://www.youtube.com/watch?v=bloqueado00"}""", cookie = cookie).json
        assertFalse(link.getBoolean("incorporavel"))
        val sumiu = pedir("POST", "/api/link", """{"url":"https://www.youtube.com/watch?v=naoexiste00"}""", cookie = cookie).json
        assertEquals("erro", sumiu.getString("tipo"))
    }

    @Test fun playlistViraSerieComEpisodiosEmOrdem() {
        val cookie = criarPinEEntrar()
        val ids = listOf("aaaaaaaaaa1", "aaaaaaaaaa2", "aaaaaaaaaa3")
        val corpo = JSONObject().put("novaSerie", JSONObject().put("titulo", "Minha série").put("capa", "https://i.ytimg.com/vi/x/hqdefault.jpg"))
            .put("fonte", "YOUTUBE").put("categorias", org.json.JSONArray(listOf("historias")))
            .put("videos", org.json.JSONArray(ids.mapIndexed { i, id ->
                JSONObject().put("titulo", "Ep $i").put("endereco", id).put("capa", "https://i.ytimg.com/vi/$id/hqdefault.jpg")
            })).toString()
        val r = pedir("POST", "/api/videos/lote", corpo, cookie = cookie)
        assertEquals(200, r.codigo)
        assertEquals(3, r.json.getInt("criados"))
        val serie = loja.catalogo.series.first { it.titulo == "Minha série" }
        assertEquals(ids, loja.catalogo.episodios(serie.id).map { it.endereco })
        assertEquals(listOf(1, 2, 3), loja.catalogo.episodios(serie.id).map { it.episodio })
    }

    @Test fun recusaDadosEstranhos() {
        val cookie = criarPinEEntrar()
        assertEquals(400, pedir("POST", "/api/videos", """{"titulo":"x","fonte":"ARQUIVO","endereco":"http://inseguro/x.mp4"}""", cookie = cookie).codigo)
        assertEquals(400, pedir("POST", "/api/videos", """{"titulo":"x","fonte":"YOUTUBE","endereco":"<script>"}""", cookie = cookie).codigo)
        assertEquals(400, pedir("POST", "/api/videos", """{"titulo":"x","fonte":"YOUTUBE","endereco":"abcdefghijk","capa":"javascript:alert(1)"}""", cookie = cookie).codigo)
        assertEquals(400, pedir("POST", "/api/videos", """{"titulo":"","fonte":"YOUTUBE","endereco":"abcdefghijk"}""", cookie = cookie).codigo)
        assertEquals(5, loja.catalogo.videos.size)
    }

    @Test fun fotoEnviadaFicaNaTvESoAbreComPin() {
        val cookie = criarPinEEntrar()
        val jpg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()) + ByteArray(100)
        val c = URL("http://127.0.0.1:$porta/api/imagem").openConnection() as HttpURLConnection
        c.requestMethod = "POST"; c.doOutput = true
        c.setRequestProperty("X-Vagalume", "1"); c.setRequestProperty("Cookie", "${Painel.COOKIE}=$cookie")
        c.setRequestProperty("Content-Type", "image/jpeg")
        c.outputStream.use { it.write(jpg) }
        val r = JSONObject(c.inputStream.bufferedReader().readText())
        val url = r.getString("url")
        assertEquals(200, pedir("GET", url, cookie = cookie).codigo)
        assertEquals(401, pedir("GET", url).codigo)
        // Arquivo que não é foto é recusado.
        val c2 = URL("http://127.0.0.1:$porta/api/imagem").openConnection() as HttpURLConnection
        c2.requestMethod = "POST"; c2.doOutput = true
        c2.setRequestProperty("X-Vagalume", "1"); c2.setRequestProperty("Cookie", "${Painel.COOKIE}=$cookie")
        c2.outputStream.use { it.write("<html>".toByteArray()) }
        assertEquals(400, c2.responseCode)
    }

    @Test fun backupEVoltaIgual() {
        val cookie = criarPinEEntrar()
        val backup = pedir("GET", "/api/backup", cookie = cookie)
        assertEquals(200, backup.codigo)
        pedir("POST", "/api/testes", cookie = cookie)
        assertEquals(0, loja.catalogo.videos.size)
        assertEquals(200, pedir("POST", "/api/backup", backup.corpo, cookie = cookie).codigo)
        assertEquals(5, loja.catalogo.videos.size)
    }

    @Test fun naoDeixaDesligarTodosOsPerfis() {
        val cookie = criarPinEEntrar()
        assertEquals(400, pedir("PUT", "/api/perfis/p1", """{"ativo":false}""", cookie = cookie).codigo)
    }

    @Test fun ordemDasFileirasEDestaque() {
        val cookie = criarPinEEntrar()
        pedir("PUT", "/api/fileiras", """{"fileiras":[{"id":"c:historias"},{"id":"novidades","ligada":false}]}""", cookie = cookie)
        val ordem = loja.catalogo.ordemFileiras()
        assertEquals("c:historias", ordem.first().id)
        assertFalse(ordem.first { it.id == "novidades" }.ligada)
        assertEquals(200, pedir("PUT", "/api/destaque", """{"chave":"v:spring"}""", cookie = cookie).codigo)
        assertEquals("v:spring", loja.catalogo.destaque)
        assertEquals(400, pedir("PUT", "/api/destaque", """{"chave":"v:naoexiste"}""", cookie = cookie).codigo)
    }

    // ------------------------------------------------------------ links

    @Test fun entendeOsJeitosDeColarLink() {
        assertEquals(Link.VideoYoutube("dQw4w9WgXcQ"), Links.entender("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=10s"))
        assertEquals(Link.VideoYoutube("dQw4w9WgXcQ"), Links.entender("youtu.be/dQw4w9WgXcQ"))
        assertEquals(Link.VideoYoutube("dQw4w9WgXcQ"), Links.entender("https://m.youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals(Link.VideoYoutube("dQw4w9WgXcQ"), Links.entender("Olha esse vídeo! https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(Link.VideoYoutube("dQw4w9WgXcQ", "PL6B3937A5D230E335"), Links.entender("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PL6B3937A5D230E335"))
        assertEquals(Link.PlaylistYoutube("PL6B3937A5D230E335"), Links.entender("https://youtube.com/playlist?list=PL6B3937A5D230E335&si=x"))
        assertEquals(Link.Arquivo("https://exemplo.org/filmes/meu_filme-720p.mp4"), Links.entender("https://exemplo.org/filmes/meu_filme-720p.mp4"))
        assertTrue(Links.entender("http://exemplo.org/a.mp4") is Link.Invalido)
        assertTrue(Links.entender("") is Link.Invalido)
        assertEquals("Meu filme", Links.tituloDoArquivo("https://exemplo.org/filmes/meu_filme-720p.mp4"))
    }

    @Test fun nomeNaTela() {
        val k = criarPinEEntrar()
        assertEquals(401, pedir("PUT", "/api/nome", """{"nome":"Minha TV"}""").codigo)
        assertEquals(200, pedir("PUT", "/api/nome", """{"nome":"  Minha TV "}""", k).codigo)
        assertEquals("Minha TV", loja.catalogo.nome)
        assertEquals("Minha TV", pedir("GET", "/api/tudo", cookie = k).json.getString("nome"))
        assertEquals(400, pedir("PUT", "/api/nome", """{"nome":"um nome comprido demais para caber"}""", k).codigo)
        assertEquals(200, pedir("PUT", "/api/nome", """{"nome":""}""", k).codigo)
        assertEquals(null, loja.catalogo.nome)
    }

    @Test fun vozEDiagnosticoSoComPin() {
        assertEquals(401, pedir("PUT", "/api/ajustes", """{"falar":false}""").codigo)
        assertEquals(401, pedir("GET", "/api/diagnostico").codigo)
        val k = criarPinEEntrar()
        assertEquals(200, pedir("PUT", "/api/ajustes", """{"falar":false}""", k).codigo)
        assertEquals(false, loja.catalogo.falar)
        assertEquals(false, pedir("GET", "/api/tudo", cookie = k).json.getBoolean("falar"))
        assertEquals(200, pedir("GET", "/api/diagnostico", cookie = k).codigo)
    }

    // ------------------------------------------------------------ fase 5

    @Test fun tempoDeTelaPeloPainel() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = ctx.getSharedPreferences("p-" + System.nanoTime(), android.content.Context.MODE_PRIVATE)
        val repo = Repositorio(loja, app.vagalume.dados.Memoria(prefs), app.vagalume.dados.Uso(prefs) { agora })
        painel.stop()
        painel = Painel(0, loja, seg, YoutubeFalso(), File(pasta, "imagens"), "9.9.9", { null }, relogio = { agora },
            tempo = app.vagalume.painel.TempoPainel(repo, relogio = { agora }))
        painel.start(5000, false)
        porta = painel.listeningPort

        assertEquals(401, pedir("GET", "/api/tempo").codigo)
        assertEquals(401, pedir("POST", "/api/tempo/p1", """{"minutos":15}""").codigo)
        val k = criarPinEEntrar()

        repo.somarTempo("p1", "wing-it", 61 * 60)
        val p1 = pedir("GET", "/api/tempo", cookie = k).json.getJSONArray("perfis").getJSONObject(0)
        assertEquals("TEMPO", p1.getString("bloqueio"))
        assertEquals(61, p1.getInt("usadoMin"))
        assertEquals("Wing It!", p1.getJSONArray("historico").getJSONObject(0).getJSONArray("videos").getJSONObject(0).getString("titulo"))

        assertEquals(200, pedir("POST", "/api/tempo/p1", """{"minutos":15}""", k).codigo)
        assertTrue(repo.situacao(loja.catalogo.perfil("p1")!!).livre)
        assertEquals(400, pedir("POST", "/api/tempo/p1", """{"minutos":9999}""", k).codigo)
        assertEquals(404, pedir("POST", "/api/tempo/naoexiste", """{"minutos":15}""", k).codigo)
    }

    @Test fun limitesDoPerfil() {
        val k = criarPinEEntrar()
        assertEquals(200, pedir("PUT", "/api/perfis/p1", """{"limiteMin":90,"inicioMin":480,"fimMin":1140,"toleranciaMin":5}""", k).codigo)
        val p = loja.catalogo.perfil("p1")!!
        assertEquals(listOf(90, 480, 1140, 5), listOf(p.limiteMin, p.inicioMin, p.fimMin, p.toleranciaMin))
        assertEquals(200, pedir("PUT", "/api/perfis/p1", """{"limiteMin":null,"inicioMin":null,"fimMin":null}""", k).codigo)
        assertEquals(null, loja.catalogo.perfil("p1")!!.limiteMin)
        assertEquals(400, pedir("PUT", "/api/perfis/p1", """{"inicioMin":1140,"fimMin":480}""", k).codigo)
        assertEquals(400, pedir("PUT", "/api/perfis/p1", """{"limiteMin":1}""", k).codigo)
        assertEquals(400, pedir("PUT", "/api/perfis/p1", """{"inicioMin":480}""", k).codigo)
        // O PIN digitado na TV não abre sessão de celular, e erros contam para o bloqueio.
        assertTrue(seg.conferir("4321").ok)
        repeat(5) { seg.conferir("0000") }
        assertTrue(seg.conferir("4321").esperaSeg > 0)
    }

    @Test fun proximoAutomaticoEEnderecoFixo() {
        val k = criarPinEEntrar()
        assertEquals(true, loja.catalogo.autoplay)
        assertEquals(200, pedir("PUT", "/api/ajustes", """{"autoplay":false}""", k).codigo)
        assertEquals(false, loja.catalogo.autoplay)
        assertTrue(Painel.hostPermitido("vagalume.local:8765"))
        assertFalse(Painel.hostPermitido("vagalume.com:8765"))
    }

    @Test fun linkVemComNomeArrumadoSerieEFilme() {
        val k = criarPinEEntrar()
        val luna = pedir("POST", "/api/link", """{"url":"https://youtu.be/lunaescova1"}""", k).json
        assertEquals("A Escova", luna.getString("titulo"))
        assertTrue(luna.getString("original").startsWith("O SHOW DA LUNA"))
        assertEquals("O Show da Luna", luna.getJSONObject("serieSugerida").getString("titulo"))
        assertTrue(luna.getJSONObject("serieSugerida").isNull("id"))
        assertEquals(5, luna.getInt("episodio"))
        assertFalse(luna.getBoolean("filmeNoNome"))
        val moana = pedir("POST", "/api/link", """{"url":"https://youtu.be/moanafilme1"}""", k).json
        assertEquals("Moana", moana.getString("titulo"))
        assertTrue(moana.getBoolean("filmeNoNome"))
        assertTrue(moana.isNull("serieSugerida"))
    }

    @Test fun arrumarNomesDoQueJaEstaNaTv() {
        val k = criarPinEEntrar()
        var n = 0
        fun criar(titulo: String, extra: JSONObject.() -> Unit = {}): String {
            val o = JSONObject().put("titulo", titulo).put("fonte", "YOUTUBE").put("endereco", "cccccccccc" + (n++)).apply(extra)
            val r = pedir("POST", "/api/videos", o.toString(), k)
            assertEquals(r.corpo, 200, r.codigo)
            return r.json.getString("id")
        }
        val serie = pedir("POST", "/api/series", """{"titulo":"Bluey | Episódios Completos"}""", k).json.getString("id")
        val ep = criar("Bluey - Episódio Completo | Ônibus | Desenho Animado") { put("serie", serie) }
        val solto = criar("BLUEY | Os Bombeiros | Episódio Completo")
        val longa = criar("A Grande Aventura") { put("duracaoMin", 85) }
        val limpo = criar("Meu vídeo")

        val sugestoes = pedir("POST", "/api/organizar", """{"aplicar":false}""", k).json.getJSONArray("mudancas")
        val chaves = (0 until sugestoes.length()).map { sugestoes.getJSONObject(it).getString("chave") }
        assertTrue(chaves.contains("s:$serie:nome"))
        assertTrue(chaves.contains("v:$ep:nome"))
        assertTrue(chaves.contains("v:$longa:filme"))
        assertFalse(chaves.any { it.contains(limpo) })
        // Nada muda só de olhar.
        assertEquals("Bluey | Episódios Completos", loja.catalogo.serie(serie)!!.titulo)

        assertTrue(chaves.contains("v:$solto:serie"))
        // Aplica tudo menos o filme.
        val semFilme = chaves.filter { !it.endsWith(":filme") }
        val r = pedir("POST", "/api/organizar", JSONObject().put("aplicar", true).put("chaves", org.json.JSONArray(semFilme)).toString(), k)
        assertEquals(200, r.codigo)
        assertEquals("Bluey", loja.catalogo.serie(serie)!!.titulo)
        assertEquals("Ônibus", loja.catalogo.video(ep)!!.titulo)
        assertTrue(loja.catalogo.categorias.none { it.nome == "Filmes" })

        // Na segunda olhada só sobra o filme.
        val depois = pedir("POST", "/api/organizar", """{"aplicar":false}""", k).json.getJSONArray("mudancas")
        val chaves2 = (0 until depois.length()).map { depois.getJSONObject(it).getString("chave") }
        assertEquals(listOf("v:$longa:filme"), chaves2)
        pedir("POST", "/api/organizar", JSONObject().put("aplicar", true).put("chaves", org.json.JSONArray(chaves2)).toString(), k)
        val v = loja.catalogo.video(solto)!!
        assertEquals("Os Bombeiros", v.titulo)
        assertEquals(serie, v.serieId)
        val filmes = loja.catalogo.categorias.first { it.nome == "Filmes" }
        assertEquals("claquete", filmes.icone)
        assertTrue(filmes.id in loja.catalogo.video(longa)!!.categorias)
        // Segunda vez: nada a fazer.
        assertEquals(0, pedir("POST", "/api/organizar", """{"aplicar":false}""", k).json.getJSONArray("mudancas").length())
    }

    @Test fun playlistTiraONomeDaSerieDosEpisodios() {
        val k = criarPinEEntrar()
        val corpo = JSONObject().put("novaSerie", JSONObject().put("titulo", "Bluey")).put("fonte", "YOUTUBE")
            .put("videos", org.json.JSONArray(listOf(JSONObject().put("titulo", "Bluey | Ônibus").put("endereco", "bbbbbbbbbb1")))).toString()
        assertEquals(200, pedir("POST", "/api/videos/lote", corpo, k).codigo)
        assertEquals("Ônibus", loja.catalogo.videos.first { it.endereco == "bbbbbbbbbb1" }.titulo)
    }

    @Test fun internetArchive() {
        val k = criarPinEEntrar()
        val um = pedir("POST", "/api/link", """{"url":"https://archive.org/details/umfilme"}""", k).json
        assertEquals("arquivo", um.getString("tipo"))
        assertEquals("https://archive.org/download/umfilme/filme.mp4", um.getString("url"))
        assertEquals(65, um.getInt("duracaoMin"))
        assertTrue(um.getBoolean("licencaLivre"))
        assertTrue(um.getString("capa").startsWith("https://archive.org/services/img/"))
        val col = pedir("POST", "/api/link", """{"url":"https://archive.org/details/colecao"}""", k).json
        assertEquals("colecao", col.getString("tipo"))
        assertEquals(3, col.getJSONArray("arquivos").length())
        assertFalse(col.getBoolean("licencaLivre"))
        assertEquals("erro", pedir("POST", "/api/link", """{"url":"https://archive.org/details/naoexiste"}""", k).json.getString("tipo"))
        // A coleção vira série com vídeos de arquivo.
        val arqs = col.getJSONArray("arquivos")
        val corpo = JSONObject().put("novaSerie", JSONObject().put("titulo", col.getString("titulo"))).put("fonte", "YOUTUBE")
            .put("videos", org.json.JSONArray((0 until arqs.length()).map { i ->
                JSONObject().put("titulo", arqs.getJSONObject(i).getString("titulo")).put("endereco", arqs.getJSONObject(i).getString("url")).put("fonte", "ARQUIVO")
            })).toString()
        val r = pedir("POST", "/api/videos/lote", corpo, k)
        assertEquals(r.corpo, 200, r.codigo)
        assertEquals(3, r.json.getInt("criados"))
        assertTrue(loja.catalogo.videos.filter { it.endereco.startsWith("https://archive.org/download/colecao/") }.all { it.fonte == app.vagalume.dados.Fonte.ARQUIVO })
    }

    // ------------------------------------------------------------ fase 5b: hora de brincar

    private fun painelComPai(): Pair<File, () -> Int> {
        val pai = File(pasta, "pai")
        var testes = 0
        painel.stop()
        painel = Painel(0, loja, seg, YoutubeFalso(), File(pasta, "imagens"), "9.9.9", { null }, relogio = { agora },
            pastaPai = pai, testarBrincar = { testes++ })
        painel.start(5000, false)
        porta = painel.listeningPort
        return pai to { testes }
    }

    private fun enviar(bytes: ByteArray, consulta: String, cookie: String?): Resp {
        val c = URL("http://127.0.0.1:$porta/api/pai$consulta").openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.setRequestProperty("X-Vagalume", "1")
        if (cookie != null) c.setRequestProperty("Cookie", "${Painel.COOKIE}=$cookie")
        c.setRequestProperty("Content-Type", "video/mp4")
        c.doOutput = true
        c.setFixedLengthStreamingMode(bytes.size)
        c.outputStream.use { it.write(bytes) }
        val codigo = c.responseCode
        val texto = (if (codigo < 400) c.inputStream else c.errorStream)?.bufferedReader()?.readText() ?: ""
        return Resp(codigo, texto, null)
    }

    /** Começo de um MP4 de verdade ("ftyp") seguido de lixo: a TV só confere a assinatura. */
    private fun mp4Falso(marca: String = "isom", tamanho: Int = 200_000) =
        ByteArray(tamanho).also { b -> "\u0000\u0000\u0000\u0018ftyp$marca".toByteArray(Charsets.ISO_8859_1).copyInto(b) }

    @Test fun horaDeBrincarPeloPainel() {
        val (pai, testes) = painelComPai()
        assertEquals(401, pedir("PUT", "/api/brincar", """{"ligado":true}""").codigo)
        assertEquals(401, enviar(mp4Falso(), "?titulo=x", null).codigo)
        assertFalse(File(pai, "x").exists() || (pai.listFiles()?.isNotEmpty() == true))
        val k = criarPinEEntrar()

        assertEquals(200, pedir("PUT", "/api/brincar", """{"ligado":true,"assistirMin":20,"brincarMin":999}""", k).codigo)
        val b = loja.catalogo.brincar
        assertTrue(b.ligado); assertEquals(20, b.assistirMin); assertEquals(60, b.brincarMin)

        // não é vídeo
        assertEquals(400, enviar("<html>oi</html>".toByteArray(), "?titulo=x", k).codigo)
        // longo demais
        assertEquals(400, enviar(mp4Falso(), "?titulo=x&duracao=200", k).codigo)

        val r1 = enviar(mp4Falso(), "?titulo=" + java.net.URLEncoder.encode("Busque 3 coisas", "UTF-8") + "&duracao=42.6", k)
        assertEquals(r1.corpo, 200, r1.codigo)
        val r2 = enviar(mp4Falso("qt  "), "?titulo=Pode%20voltar&fim=1&duracao=10", k)
        assertEquals(200, r2.codigo)
        val vs = loja.catalogo.brincar.videos
        assertEquals(listOf("Busque 3 coisas", "Pode voltar"), vs.map { it.titulo })
        assertEquals(listOf(false, true), vs.map { it.fim })
        assertEquals(42, vs[0].duracaoSeg)
        assertTrue(vs[0].arquivo.endsWith(".mp4")); assertTrue(vs[1].arquivo.endsWith(".mov"))
        assertEquals(200_000L, File(pai, vs[0].arquivo).length())
        assertTrue(pai.listFiles()!!.none { it.name.endsWith(".parte") })

        // a lista mostra o que está mesmo na TV; o arquivo não vai no backup
        val tudo = pedir("GET", "/api/tudo", cookie = k).json
        assertEquals(2, tudo.getJSONArray("paiNaTv").length())
        File(pai, vs[1].id + ".erro").writeText("ERROR_CODE_DECODER_INIT_FAILED")
        assertEquals("ERROR_CODE_DECODER_INIT_FAILED", pedir("GET", "/api/tudo", cookie = k).json.getJSONObject("paiErro").getString(vs[1].id))
        assertEquals(2, tudo.getJSONObject("brincar").getJSONArray("videos").length())

        assertEquals(200, pedir("PUT", "/api/pai/${vs[0].id}", """{"titulo":"Pular","fim":true}""", k).codigo)
        assertEquals("Pular", loja.catalogo.brincar.videos[0].titulo)
        assertTrue(loja.catalogo.brincar.videos[0].fim)
        assertEquals(404, pedir("PUT", "/api/pai/naoexiste", """{"titulo":"a"}""", k).codigo)

        assertEquals(200, pedir("DELETE", "/api/pai/${vs[0].id}", cookie = k).codigo)
        assertFalse(File(pai, vs[0].arquivo).exists())
        assertEquals(1, loja.catalogo.brincar.videos.size)

        assertEquals(200, pedir("POST", "/api/brincar/testar", "{}", k).codigo)
        assertEquals(1, testes())
    }

    @Test fun paginaLevaAVersaoNoScript() {
        val html = pedir("GET", "/").corpo
        assertTrue(html, html.contains("/painel.js?v=9.9.9"))
        assertTrue(html.contains("/painel.css?v=9.9.9"))
        assertEquals(200, pedir("GET", "/painel.js?v=9.9.9").codigo)
    }

    @Test fun videoDoPaiTemLimiteDeQuantidade() {
        painelComPai()
        val k = criarPinEEntrar()
        repeat(Painel.MAX_VIDEOS_PAI) { assertEquals(200, enviar(mp4Falso(tamanho = 1000), "?titulo=v$it", k).codigo) }
        assertEquals(400, enviar(mp4Falso(tamanho = 1000), "?titulo=demais", k).codigo)
    }
}
