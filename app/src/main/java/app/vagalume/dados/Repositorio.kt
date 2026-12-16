package app.vagalume.dados

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

class Repositorio(val catalogo: Catalogo, val memoria: Memoria) {

    /** Aumenta a cada mudança (progresso, favorito) para as telas se atualizarem. */
    var versao by mutableIntStateOf(0)
        private set

    val perfisAtivos: List<Perfil> get() = catalogo.perfis.filter { it.ativo }

    private fun visivel(v: Video, perfil: String) = v.publicado && (v.perfis.isEmpty() || perfil in v.perfis)

    fun videosDo(perfil: String) = catalogo.videos.filter { visivel(it, perfil) }

    fun progresso(perfil: String, videoId: String) = memoria.progresso(perfil, videoId)

    fun salvarProgresso(perfil: String, videoId: String, posicaoMs: Long, duracaoMs: Long) {
        memoria.salvarProgresso(perfil, videoId, posicaoMs, duracaoMs)
        versao++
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

    /** As fileiras da tela de início, no máximo 5, sem fileiras vazias. */
    fun fileiras(perfil: String, agora: Long = System.currentTimeMillis()): List<Fileira> {
        val videos = videosDo(perfil)
        val progressos = memoria.todosProgressos(perfil)
        val favoritos = memoria.favoritos(perfil)
        val lista = mutableListOf<Fileira>()

        val continuar = videos
            .mapNotNull { v -> progressos[v.id]?.let { p -> v to p } }
            .filter { (_, p) -> p.fracao in Memoria.INICIO..Memoria.FIM }
            .sortedByDescending { (_, p) -> p.atualizadoEm }
            .map { (v, p) -> ItemVideo(v, p.fracao) }
        if (continuar.isNotEmpty()) lista += Fileira("continuar", "Continuar assistindo", "continuar", TipoFileira.CONTINUAR, continuar)

        val todos = agrupar(videos.sortedByDescending { it.adicionadoEm }, perfil)
        val favs = todos.filter { it.chave in favoritos }
        if (favs.isNotEmpty()) lista += Fileira("favoritos", "Favoritos", "coracao", TipoFileira.FAVORITOS, favs)

        val novidades = todos.take(10)
        if (novidades.isNotEmpty()) lista += Fileira("novidades", "Novidades", "estrela", TipoFileira.NOVIDADES, novidades)

        for (c in catalogo.categorias) {
            if (lista.size >= MAX_FILEIRAS) break
            val itens = agrupar(videos.filter { c.id in it.categorias }.sortedByDescending { it.adicionadoEm }, perfil)
            if (itens.isNotEmpty()) lista += Fileira("c:" + c.id, c.nome, c.icone, TipoFileira.CATEGORIA, itens)
        }
        return lista.take(MAX_FILEIRAS)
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
            catalogo.episodios(sid).firstOrNull { (it.episodio ?: 0) > (atual.episodio ?: 0) }
        }
        val parecidos = outros.filter { v -> v.categorias.any { it in atual.categorias } }
        return (listOfNotNull(proximoDaSerie) + parecidos + outros).distinctBy { it.id }.take(3)
    }

    companion object {
        const val MAX_FILEIRAS = 5

        fun criar(context: Context): Repositorio {
            val json = context.assets.open("teste/catalogo.json").bufferedReader().use { it.readText() }
            return Repositorio(lerCatalogo(json), Memoria.abrir(context))
        }

        fun lerCatalogo(texto: String): Catalogo {
            val raiz = JSONObject(texto)
            val agora = System.currentTimeMillis()
            fun JSONArray.objetos() = (0 until length()).map { getJSONObject(it) }
            fun JSONArray?.textos() = this?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
            return Catalogo(
                perfis = raiz.getJSONArray("perfis").objetos().map {
                    Perfil(it.getString("id"), it.getString("nome"), it.getString("foto"), it.optBoolean("ativo", true))
                },
                categorias = raiz.getJSONArray("categorias").objetos().map {
                    Categoria(it.getString("id"), it.getString("nome"), it.getString("icone"))
                },
                series = raiz.getJSONArray("series").objetos().map {
                    Serie(it.getString("id"), it.getString("titulo"), it.getString("capa"), it.getString("fundo"))
                },
                videos = raiz.getJSONArray("videos").objetos().map {
                    Video(
                        id = it.getString("id"),
                        titulo = it.getString("titulo"),
                        fonte = Fonte.valueOf(it.getString("fonte")),
                        endereco = it.getString("endereco"),
                        capa = it.getString("capa"),
                        fundo = it.getString("fundo"),
                        duracaoMin = it.optInt("duracaoMin", 0),
                        categorias = it.optJSONArray("categorias").textos(),
                        adicionadoEm = agora - it.optLong("diasAtras", 0) * 86_400_000L,
                        serieId = it.optString("serie").ifEmpty { null },
                        episodio = if (it.has("episodio")) it.getInt("episodio") else null,
                        perfis = it.optJSONArray("perfis").textos().toSet(),
                    )
                },
            )
        }
    }
}
