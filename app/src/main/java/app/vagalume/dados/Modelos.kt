package app.vagalume.dados

enum class Fonte { ARQUIVO, YOUTUBE }

data class Perfil(
    val id: String,
    val nome: String,
    val foto: String,
    val ativo: Boolean,
)

data class Categoria(
    val id: String,
    val nome: String,
    val icone: String,
)

data class Serie(
    val id: String,
    val titulo: String,
    val capa: String,
    val fundo: String,
)

data class Video(
    val id: String,
    val titulo: String,
    val fonte: Fonte,
    /** URL do arquivo (ARQUIVO) ou id do vídeo (YOUTUBE). */
    val endereco: String,
    val capa: String,
    val fundo: String,
    val duracaoMin: Int,
    val categorias: List<String>,
    val adicionadoEm: Long,
    val serieId: String? = null,
    val episodio: Int? = null,
    /** Perfis que podem ver. Vazio = todos. */
    val perfis: Set<String> = emptySet(),
    val publicado: Boolean = true,
)

data class Catalogo(
    val perfis: List<Perfil>,
    val categorias: List<Categoria>,
    val series: List<Serie>,
    val videos: List<Video>,
) {
    fun video(id: String) = videos.firstOrNull { it.id == id }
    fun serie(id: String) = series.firstOrNull { it.id == id }
    fun episodios(serieId: String) =
        videos.filter { it.serieId == serieId && it.publicado }.sortedBy { it.episodio ?: 0 }
}

/** O que aparece numa capa: um vídeo solto ou uma série inteira. */
sealed interface Item {
    val chave: String
    val titulo: String
    val capa: String
    val fundo: String
}

data class ItemVideo(val video: Video, val progresso: Float? = null) : Item {
    override val chave get() = "v:" + video.id
    override val titulo get() = video.titulo
    override val capa get() = video.capa
    override val fundo get() = video.fundo
}

data class ItemSerie(val serie: Serie, val episodios: List<Video>) : Item {
    override val chave get() = "s:" + serie.id
    override val titulo get() = serie.titulo
    override val capa get() = serie.capa
    override val fundo get() = serie.fundo
}

enum class TipoFileira { CONTINUAR, FAVORITOS, NOVIDADES, CATEGORIA }

data class Fileira(
    val id: String,
    val titulo: String,
    val icone: String,
    val tipo: TipoFileira,
    val itens: List<Item>,
)
