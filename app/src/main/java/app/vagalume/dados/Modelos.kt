package app.vagalume.dados

enum class Fonte { ARQUIVO, YOUTUBE }

data class Perfil(
    val id: String,
    val nome: String,
    val foto: String,
    val ativo: Boolean,
    /** Minutos por dia. Nulo = sem limite. */
    val limiteMin: Int? = LIMITE_PADRAO,
    /** Horário permitido, em minutos do dia (ex.: 8h = 480). Nulos = qualquer hora. */
    val inicioMin: Int? = null,
    val fimMin: Int? = null,
    /** Se o tempo acabar no meio de um vídeo, deixa terminar quando faltam até estes minutos. */
    val toleranciaMin: Int = TOLERANCIA_PADRAO,
) {
    val temHorario: Boolean get() = inicioMin != null && fimMin != null && inicioMin < fimMin

    companion object {
        const val LIMITE_PADRAO = 60
        const val TOLERANCIA_PADRAO = 10
    }
}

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
    val teste: Boolean = false,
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
    /** Veio com o app só para demonstração (o pai pode apagar tudo de uma vez). */
    val teste: Boolean = false,
)

/**
 * Vídeo do pai para a Hora de brincar. O arquivo fica só na TV (pasta "pai"), nunca na internet nem no repositório.
 * [fim] = toca no fim da pausa ("pode voltar"); senão, no começo (a atividade).
 */
data class VideoPai(
    val id: String,
    val titulo: String,
    val arquivo: String,
    val duracaoSeg: Int,
    val fim: Boolean = false,
    val adicionadoEm: Long = 0,
)

/** Hora de brincar: depois de [assistirMin] vendo TV seguido, no fim de um desenho, [brincarMin] de pausa. */
data class Brincar(
    val ligado: Boolean = false,
    val assistirMin: Int = 30,
    val brincarMin: Int = 15,
    val videos: List<VideoPai> = emptyList(),
)

/** Uma fileira da tela de início, na ordem escolhida pelo pai. */
data class ConfigFileira(val id: String, val ligada: Boolean = true) {
    companion object {
        const val CONTINUAR = "continuar"
        const val FAVORITOS = "favoritos"
        const val NOVIDADES = "novidades"
        const val PARA_VOCE = "paravoce"
        fun categoria(id: String) = "c:$id"
    }
}

data class Catalogo(
    val perfis: List<Perfil>,
    val categorias: List<Categoria>,
    val series: List<Serie>,
    val videos: List<Video>,
    /** Ordem das fileiras. Categorias que não estiverem aqui entram no fim, ligadas. */
    val fileiras: List<ConfigFileira> = emptyList(),
    /** Chave do item mostrado grande ao abrir ("v:id" ou "s:id"). Nulo = nenhum. */
    val destaque: String? = null,
    /** Nome que aparece no logo da TV (escolhido no painel). Nulo = "vagalume". */
    val nome: String? = null,
    /** A TV fala o nome da capa em que a criança parou (desligável no painel). */
    val falar: Boolean = true,
    /** No fim do vídeo, o próximo começa sozinho depois de uma contagem curta (desligável no painel). */
    val autoplay: Boolean = true,
    val brincar: Brincar = Brincar(),
) {
    fun categoria(id: String) = categorias.firstOrNull { it.id == id }
    fun perfil(id: String) = perfis.firstOrNull { it.id == id }

    /** Fileiras na ordem final, já com as categorias novas no fim. */
    fun ordemFileiras(): List<ConfigFileira> {
        val validas = buildSet {
            add(ConfigFileira.CONTINUAR); add(ConfigFileira.PARA_VOCE); add(ConfigFileira.FAVORITOS); add(ConfigFileira.NOVIDADES)
            categorias.forEach { add(ConfigFileira.categoria(it.id)) }
        }
        val lista = fileiras.filter { it.id in validas }.distinctBy { it.id }.toMutableList()
        // "Você vai gostar" chegou depois: entra logo abaixo do "Continuar" na ordem que o pai já tinha.
        val continuar = lista.indexOfFirst { it.id == ConfigFileira.CONTINUAR }
        if (continuar >= 0 && lista.none { it.id == ConfigFileira.PARA_VOCE }) lista.add(continuar + 1, ConfigFileira(ConfigFileira.PARA_VOCE))
        for (id in validas) if (lista.none { it.id == id }) lista += ConfigFileira(id)
        return lista
    }

    // Índices montados uma vez por catálogo (ele nunca muda; cada mudança cria outro).
    // Com centenas de vídeos, procurar na lista toda a cada capa pesava no Stick.
    private val videoPorId by lazy { videos.associateBy { it.id } }
    private val seriePorId by lazy { series.associateBy { it.id } }
    private val episodiosPorSerie by lazy {
        videos.filter { it.serieId != null && it.publicado }.groupBy { it.serieId!! }
            .mapValues { (_, eps) -> eps.sortedWith(compareBy({ it.episodio ?: Int.MAX_VALUE }, { it.adicionadoEm })) }
    }

    fun video(id: String) = videoPorId[id]
    fun serie(id: String) = seriePorId[id]
    fun episodios(serieId: String): List<Video> = episodiosPorSerie[serieId] ?: emptyList()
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

enum class TipoFileira { CONTINUAR, PARA_VOCE, FAVORITOS, NOVIDADES, CATEGORIA }

/** Seção do menu lateral da TV (Séries, Filmes, Favoritos): todos os itens, em grade. */
data class Secao(val id: String, val titulo: String, val icone: String, val itens: List<Item>)

data class Fileira(
    val id: String,
    val titulo: String,
    val icone: String,
    val tipo: TipoFileira,
    val itens: List<Item>,
)
