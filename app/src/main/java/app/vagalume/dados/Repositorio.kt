package app.vagalume.dados

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.File

class Repositorio(val loja: Loja, val memoria: Memoria) {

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
        loja.mudar { c -> c.copy(videos = c.videos.map { if (it.id == videoId) it.copy(duracaoMin = min) else it }) }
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
        val parecidos = outros.filter { v -> v.categorias.any { it in atual.categorias } }
        return (listOfNotNull(proximoDaSerie) + parecidos + outros).distinctBy { it.id }.take(3)
    }

    companion object {
        const val MAX_FILEIRAS = 5
        const val MAX_NOVIDADES = 10

        fun criar(context: Context): Repositorio {
            val loja = Loja(File(context.filesDir, "catalogo.json")) { semente(context) }
            return Repositorio(loja, Memoria.abrir(context))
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
