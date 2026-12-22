package app.vagalume.dados

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.File

class Repositorio(val loja: Loja, val memoria: Memoria, val uso: Uso) {

    /** Aumenta a cada mudança (progresso, favorito, painel) para as telas se atualizarem. */
    var versao by mutableIntStateOf(0)
        private set

    val catalogo: Catalogo get() = loja.catalogo

    /** Chamado (na linha principal) quando o painel muda o catálogo. */
    fun avisarMudanca() { versao++ }

    val perfisAtivos: List<Perfil> get() = catalogo.perfis.filter { it.ativo }

    private fun visivel(v: Video, perfil: String) = v.publicado && (v.perfis.isEmpty() || perfil in v.perfis)

    fun videosDo(perfil: String) = catalogo.videos.filter { visivel(it, perfil) }

    /** O vídeo mais recente que este perfil pode ver (para a TV ir até ele quando chega). */
    fun maisNovo(perfil: String): Video? = videosDo(perfil).maxByOrNull { it.adicionadoEm }

    fun progresso(perfil: String, videoId: String) = memoria.progresso(perfil, videoId)

    /** [avisar] = false durante o vídeo: grava sem redesenhar o app (o Stick é fraco; evita engasgo). */
    fun salvarProgresso(perfil: String, videoId: String, posicaoMs: Long, duracaoMs: Long, avisar: Boolean = true) {
        memoria.salvarProgresso(perfil, videoId, posicaoMs, duracaoMs)
        if (avisar) versao++
    }

    fun ehFavorito(perfil: String, item: Item) = item.chave in memoria.favoritos(perfil)

    fun alternarFavorito(perfil: String, item: Item) {
        memoria.alternarFavorito(perfil, item.chave)
        versao++
    }

    // ------------------------------------------------------------ tempo de tela

    /** Se o perfil pode assistir agora e quanto tempo ainda tem. */
    fun situacao(perfil: Perfil, agora: Long = System.currentTimeMillis()): Situacao {
        val dia = uso.hoje(agora)
        val liberado = ((uso.liberadoAte(perfil.id) - agora) / 1000).coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
        return Tempo.situacao(perfil, uso.usadoSeg(perfil.id, dia), uso.extraMin(perfil.id, dia), uso.minutoDoDia(agora), liberado)
    }

    /** Soma tempo assistido (o player chama a cada poucos segundos, sem redesenhar o app). */
    fun somarTempo(perfil: String, videoId: String, seg: Int) {
        uso.somar(perfil, videoId, seg)
        uso.somarSeguido(perfil, seg, HoraDeBrincar.folgaMs(catalogo.brincar))
    }

    fun darMaisTempo(perfil: String, minutos: Int) { uso.darMais(perfil, minutos); versao++ }

    // ------------------------------------------------------------ Hora de brincar

    /** Pasta dos vídeos do pai (só na TV). Nula nos testes que não usam. */
    var pastaPai: File? = null

    /** O painel pediu para testar a Hora de brincar na TV agora (aumenta a cada pedido). */
    var testeBrincar by mutableIntStateOf(0)
        private set

    fun pedirTesteBrincar() { testeBrincar++ }

    /** Anota (ou apaga) o motivo de um vídeo do pai não tocar; o painel mostra ao lado do vídeo. */
    fun anotarErroPai(v: VideoPai, motivo: String?) {
        val f = pastaPai?.let { File(it, v.id + ".erro") } ?: return
        runCatching { if (motivo == null) f.delete() else f.writeText(motivo) }
    }

    fun arquivoPai(v: VideoPai): File? = pastaPai?.let { File(it, v.arquivo) }?.takeIf { it.isFile }

    /** Vídeos do pai cujo arquivo está mesmo na TV (o backup não leva os arquivos). */
    fun videosPai(): List<VideoPai> = catalogo.brincar.videos.filter { arquivoPai(it) != null }

    fun precisaBrincar(perfil: Perfil): Boolean =
        HoraDeBrincar.precisa(catalogo.brincar, uso.seguidoSeg(perfil.id, HoraDeBrincar.folgaMs(catalogo.brincar)))

    /**
     * Quanto falta da pausa (ms; zero ou menos = acabou e falta comemorar). Nulo = sem pausa.
     * Nunca mais que a pausa inteira: se o relógio da TV voltar para trás, ela não fica presa.
     */
    fun pausaRestanteMs(perfil: Perfil, agora: Long = System.currentTimeMillis()): Long? =
        uso.pausaAte(perfil.id).takeIf { it > 0 }?.let { (it - agora).coerceAtMost(catalogo.brincar.brincarMin * 60_000L) }

    fun comecarPausa(perfil: Perfil, agora: Long = System.currentTimeMillis()) {
        uso.comecarPausa(perfil.id, agora + catalogo.brincar.brincarMin * 60_000L)
        versao++
    }

    fun terminarPausa(perfil: Perfil, ganhou: Boolean) { uso.terminarPausa(perfil.id, ganhou); versao++ }

    fun vagalumes(perfil: String) = uso.vagalumes(perfil)

    fun sortearVideoPai(perfil: Perfil): VideoPai? =
        HoraDeBrincar.sortear(videosPai(), uso.ultimoVideoPai(perfil.id))?.also { uso.marcarVideoPai(perfil.id, it.id) }

    fun videoPaiDoFim(): VideoPai? = HoraDeBrincar.videoDoFim(videosPai())

    // ------------------------------------------------------------ recomendações

    /**
     * Do que este perfil gosta, pelo que assistiu nos últimos 14 dias (o mais recente pesa mais)
     * e pelos favoritos. Chaves: "c:categoria" e "s:serie". Tudo calculado aqui, nada sai da TV.
     */
    fun gostos(perfil: String): Map<String, Double> {
        val pesos = mutableMapOf<String, Double>()
        fun somar(v: Video, peso: Double) {
            v.categorias.forEach { pesos.merge("c:$it", peso, Double::plus) }
            v.serieId?.let { pesos.merge("s:$it", peso, Double::plus) }
        }
        uso.historico(perfil, 14).forEachIndexed { i, dia ->
            val recente = Math.pow(0.85, i.toDouble())
            dia.videos.forEach { (id, seg) -> catalogo.video(id)?.let { somar(it, recente * minOf(seg, 3_600) / 600.0) } }
        }
        for (chave in memoria.favoritos(perfil)) {
            val id = chave.substringAfter(':')
            if (chave.startsWith("v:")) catalogo.video(id)?.let { somar(it, 2.0) }
            if (chave.startsWith("s:")) { pesos.merge("s:$id", 2.0, Double::plus); catalogo.episodios(id).firstOrNull()?.categorias?.forEach { pesos.merge("c:$it", 1.0, Double::plus) } }
        }
        return pesos
    }

    private fun nota(item: Item, gostos: Map<String, Double>, agora: Long): Double {
        val videos = when (item) { is ItemVideo -> listOf(item.video); is ItemSerie -> item.episodios }
        val categorias = videos.flatMap { it.categorias }.toSet()
        val novo = videos.maxOfOrNull { it.adicionadoEm }?.let { if (agora - it < 7 * 86_400_000L) 0.5 else 0.0 } ?: 0.0
        return categorias.sumOf { gostos["c:$it"] ?: 0.0 } + (if (item is ItemSerie) (gostos["s:${item.serie.id}"] ?: 0.0) * 1.5 else 0.0) + novo
    }

    /** "Você vai gostar": parecidos com o que assistiu, sem repetir o que já viu ou está vendo. */
    fun paraVoce(perfil: String, agora: Long = System.currentTimeMillis()): List<Item> {
        val gostos = gostos(perfil)
        if (gostos.isEmpty()) return emptyList()
        val progressos = memoria.todosProgressos(perfil)
        return agrupar(videosDo(perfil).sortedByDescending { it.adicionadoEm }, perfil)
            .filter { item ->
                when (item) {
                    is ItemVideo -> item.video.id !in progressos
                    is ItemSerie -> item.episodios.any { progressos[it.id]?.terminou != true }
                }
            }
            .map { it to nota(it, gostos, agora) }
            .filter { it.second > 0.5 }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(MAX_NOVIDADES)
    }

    /** Junta episódios de uma mesma série numa capa só. */
    private fun agrupar(videos: List<Video>, perfil: String): List<Item> {
        val vistos = mutableSetOf<String>()
        val itens = mutableListOf<Item>()
        for (v in videos) {
            val sid = v.serieId
            if (sid == null) {
                itens += ItemVideo(v)
            } else if (vistos.add(sid)) {
                val serie = catalogo.serie(sid) ?: continue
                itens += ItemSerie(serie, catalogo.episodios(sid).filter { visivel(it, perfil) })
            }
        }
        return itens
    }

    @Volatile private var ultimasFileiras: Triple<String, Int, List<Fileira>>? = null

    /** As últimas fileiras montadas para o perfil (mesmo de uma versão anterior), para a tela não esperar. */
    fun fileirasProntas(perfil: String): List<Fileira>? = ultimasFileiras?.takeIf { it.first == perfil }?.third

    /** Monta as fileiras e guarda. Pode rodar fora da linha principal (só lê). */
    fun montarFileiras(perfil: String, versao: Int): List<Fileira> {
        ultimasFileiras?.let { if (it.first == perfil && it.second == versao) return it.third }
        return fileiras(perfil).also { ultimasFileiras = Triple(perfil, versao, it) }
    }

    /** As fileiras da tela de início, na ordem do painel: no máximo 5, sem fileiras vazias. */
    fun fileiras(perfil: String): List<Fileira> {
        val cat = catalogo
        val videos = videosDo(perfil)
        val progressos = memoria.todosProgressos(perfil)
        val favoritos = memoria.favoritos(perfil)
        val todos by lazy { agrupar(videos.sortedByDescending { it.adicionadoEm }, perfil) }
        val lista = mutableListOf<Fileira>()

        for (cfg in cat.ordemFileiras()) {
            if (lista.size >= MAX_FILEIRAS) break
            if (!cfg.ligada) continue
            val fileira = when (cfg.id) {
                ConfigFileira.CONTINUAR -> videos
                    .mapNotNull { v -> progressos[v.id]?.let { p -> v to p } }
                    .filter { (_, p) -> p.fracao in Memoria.INICIO..Memoria.FIM }
                    .sortedByDescending { (_, p) -> p.atualizadoEm }
                    .map { (v, p) -> ItemVideo(v, p.fracao) }
                    .let { Fileira(cfg.id, "Continuar assistindo", "continuar", TipoFileira.CONTINUAR, it) }
                ConfigFileira.FAVORITOS ->
                    Fileira(cfg.id, "Favoritos", "coracao", TipoFileira.FAVORITOS, todos.filter { it.chave in favoritos })
                ConfigFileira.PARA_VOCE ->
                    Fileira(cfg.id, "Você vai gostar", "brilho", TipoFileira.PARA_VOCE, paraVoce(perfil))
                ConfigFileira.NOVIDADES ->
                    Fileira(cfg.id, "Novidades", "estrela", TipoFileira.NOVIDADES, todos.take(MAX_NOVIDADES))
                else -> {
                    val c = cat.categoria(cfg.id.removePrefix("c:")) ?: continue
                    val itens = agrupar(videos.filter { c.id in it.categorias }.sortedByDescending { it.adicionadoEm }, perfil)
                    Fileira(cfg.id, c.nome, c.icone, TipoFileira.CATEGORIA, itens)
                }
            }
            if (fileira.itens.isNotEmpty()) lista += fileira
        }
        return lista
    }

    /**
     * Seções do menu lateral, só as que têm alguma coisa. Filme = vídeo fora de série que está numa
     * categoria de filmes (ícone claquete) ou tem 40 min ou mais (decisão 46).
     */
    fun secoes(perfil: String): List<Secao> {
        val videos = videosDo(perfil).sortedByDescending { it.adicionadoEm }
        val todos = agrupar(videos, perfil)
        val favoritos = memoria.favoritos(perfil)
        val catFilmes = catalogo.categorias.filter { it.icone == "claquete" }.map { it.id }.toSet()
        return listOf(
            Secao(SECAO_SERIES, "Séries", "serie", todos.filterIsInstance<ItemSerie>().sortedBy { it.titulo.lowercase() }),
            Secao(SECAO_FILMES, "Filmes", "claquete", todos.filterIsInstance<ItemVideo>().filter { i ->
                i.video.categorias.any { it in catFilmes } || i.video.duracaoMin >= 40
            }),
            Secao(SECAO_FAVORITOS, "Favoritos", "coracao", todos.filter { it.chave in favoritos }),
        ).filter { it.itens.isNotEmpty() }
    }

    fun secao(perfil: String, id: String): Secao? = secoes(perfil).firstOrNull { it.id == id }

    /** O item escolhido pelo pai para aparecer grande ao abrir (se este perfil puder ver). */
    fun destaque(perfil: String): Item? {
        val chave = catalogo.destaque ?: return null
        val id = chave.substringAfter(':')
        return when {
            chave.startsWith("v:") -> catalogo.video(id)?.takeIf { visivel(it, perfil) }?.let { ItemVideo(it) }
            chave.startsWith("s:") -> catalogo.serie(id)?.let { s ->
                val eps = catalogo.episodios(s.id).filter { visivel(it, perfil) }
                if (eps.isEmpty()) null else ItemSerie(s, eps)
            }
            else -> null
        }
    }

    /** Minutos do vídeo: o cadastrado ou, se não tiver, o que o player descobriu. */
    fun duracaoMin(perfil: String, item: Item): Int = when (item) {
        is ItemVideo -> item.video.duracaoMin.takeIf { it > 0 }
            ?: memoria.progresso(perfil, item.video.id)?.duracaoMs?.let { ((it + 30_000) / 60_000).toInt() } ?: 0
        is ItemSerie -> 0
    }

    /** Vídeo do YouTube não informa a duração antes de tocar: guarda quando descobrir. */
    fun aprenderDuracao(videoId: String, duracaoMs: Long) {
        val min = ((duracaoMs + 30_000) / 60_000).toInt().coerceAtLeast(1)
        if (duracaoMs <= 0 || catalogo.video(videoId)?.duracaoMin == min) return
        // Grava fora da linha da tela: o arquivo do catálogo inteiro pesa no Stick.
        gravador.execute { loja.mudar { c -> c.copy(videos = c.videos.map { if (it.id == videoId) it.copy(duracaoMin = min) else it }) } }
    }

    /** Próximo episódio a assistir: o primeiro não terminado depois do último visto. */
    fun proximoEpisodio(perfil: String, episodios: List<Video>): Int {
        if (episodios.isEmpty()) return 0
        val ultimoVisto = episodios.indices.lastOrNull { memoria.progresso(perfil, episodios[it].id) != null } ?: return 0
        val p = memoria.progresso(perfil, episodios[ultimoVisto].id)!!
        return if (p.terminou) (ultimoVisto + 1).coerceAtMost(episodios.lastIndex) else ultimoVisto
    }

    /** Até 3 sugestões para o fim do vídeo. */
    fun sugestoes(perfil: String, atual: Video): List<Video> {
        val outros = videosDo(perfil).filter { it.id != atual.id }
        val proximoDaSerie = atual.serieId?.let { sid ->
            val eps = catalogo.episodios(sid).filter { visivel(it, perfil) }
            eps.getOrNull(eps.indexOfFirst { it.id == atual.id } + 1)?.takeIf { it.id != atual.id }
        }
        // Parecidos com este vídeo primeiro; entre eles, o que o perfil mais gosta. O que já terminou vai para o fim.
        val gostos = gostos(perfil)
        val progressos = memoria.todosProgressos(perfil)
        // A nota de cada vídeo é calculada uma vez só (ordenar pedia a mesma nota muitas vezes).
        val ordenados = outros.map { v ->
            val mesmo = v.categorias.count { it in atual.categorias } * 3.0
            val gosto = v.categorias.sumOf { gostos["c:$it"] ?: 0.0 } + (v.serieId?.let { gostos["s:$it"] } ?: 0.0)
            val visto = if (progressos[v.id]?.terminou == true) -10.0 else 0.0
            v to mesmo + gosto + visto
        }.sortedByDescending { it.second }.map { it.first }
        // Da mesma série, só o próximo episódio (não enche o fim com a série toda).
        val semSerieRepetida = ordenados.filter { it.serieId == null || it.serieId != atual.serieId }
        return (listOfNotNull(proximoDaSerie) + semSerieRepetida).distinctBy { it.id }.take(3)
    }

    private val gravador = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "gravar").apply { priority = Thread.MIN_PRIORITY; isDaemon = true } }

    companion object {
        const val SECAO_SERIES = "series"
        const val SECAO_FILMES = "filmes"
        const val SECAO_FAVORITOS = "favoritos"
        const val MAX_FILEIRAS = 5
        const val MAX_NOVIDADES = 10

        fun criar(context: Context): Repositorio {
            val loja = Loja(File(context.filesDir, "catalogo.json")) { semente(context) }
            return Repositorio(loja, Memoria.abrir(context), Uso.abrir(context))
        }

        /** Primeira vez: começa com os vídeos de teste (marcados para poder apagar de uma vez). */
        fun semente(context: Context): Catalogo {
            val json = context.assets.open("teste/catalogo.json").bufferedReader().use { it.readText() }
            return marcarTeste(Formato.ler(json))
        }

        fun marcarTeste(c: Catalogo) = c.copy(
            videos = c.videos.map { it.copy(teste = true) },
            series = c.series.map { it.copy(teste = true) },
        )
    }
}
