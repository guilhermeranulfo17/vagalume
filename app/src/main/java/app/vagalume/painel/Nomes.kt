package app.vagalume.painel

import java.text.Normalizer

/**
 * Arruma os nomes que vêm do YouTube ("O SHOW DA LUNA! Episódio Completo 🌙 A Escova | Desenho Animado")
 * para o que a criança vê na TV ("A Escova", na série "O Show da Luna"). Também percebe filme e episódio.
 *
 * São regras simples, na própria TV: sem IA, sem internet, sem custo. O pai sempre pode corrigir.
 */
object Nomes {

    data class Organizado(
        val titulo: String,
        /** Nome da série percebida no título (ou nulo). */
        val serie: String?,
        val episodio: Int?,
        val temporada: Int?,
        /** Tem cara de filme pelo nome ("filme", "the movie"). Pela duração, ver [ehFilme]. */
        val filme: Boolean,
        /** Junta de vários episódios ("compilação", "1 hora de..."): nunca é filme, mesmo se for longa. */
        val compilacao: Boolean,
    )

    /** Pedaços que só poluem o nome na TV. Comparados sem acento e em minúsculas. */
    private val RUIDO = listOf(
        "episodios completos", "episodio completo", "episodio inteiro", "full episodes", "full episode",
        "desenhos animados infantis", "desenho animado infantil", "desenhos animados", "desenho animado", "desenhos infantis", "desenho infantil",
        "animacao infantil", "videos infantis", "video infantil", "musicas infantis", "musica infantil", "clipe infantil", "clipe oficial",
        "video musical", "video oficial", "canal oficial", "official video", "official", "oficial",
        "filme completo dublado", "filme completo", "filme infantil", "filme de animacao", "filme dublado",
        "em portugues do brasil", "em portugues brasil", "portugues do brasil", "portugues brasil", "em portugues", "portugues", "pt br", "ptbr",
        "dublado", "dublagem", "legendado", "full hd", "uhd", "hd", "4k", "8k", "1080p", "720p", "60fps", "30fps", "short film", "animated short", "curta metragem", "curta animado", "para criancas", "pra criancas", "infantil",
        "nova temporada", "novos episodios", "temporada completa", "episodios", "episodio", "dvd completo", "dvd oficial", "dvd",
        "completo", "completa",
    ).sortedByDescending { it.length }

    private val COMPILACAO = Regex("compila|maratona|coletanea|melhores momentos|melhores episodios|\\d+\\s*(hora|horas|minutos|min)\\s+de\\b|\\bvarios episodios")
    private val FILME = Regex("\\bfilme\\b|\\bthe movie\\b|\\blonga[- ]metragem\\b")

    private val SEPARADOR = Regex("\\s*\\|\\s*|\\s+[-–—•·]\\s+|\\s*//\\s*|:\\s+|!+\\s+(?=\\S)")
    private val EMOJI = Regex("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{2B00}-\\x{2BFF}\\x{FE0F}\\x{200D}\\x{2190}-\\x{21FF}]")
    private val PALAVRAS_PEQUENAS = setOf("de", "da", "do", "das", "dos", "e", "o", "a", "os", "as", "em", "no", "na", "nos", "nas", "com", "para", "pra", "por", "um", "uma", "ao", "aos", "que", "se", "ou", "sem", "pelo", "pela", "e")

    private val EP_TEMPORADA = listOf(
        Regex("(?i)\\bs(\\d{1,2})\\s*e(\\d{1,3})\\b"),
        Regex("(?i)\\bt(\\d{1,2})\\s*[:.,]?\\s*e(?:p(?:is[oó]dio)?)?\\.?\\s*(\\d{1,3})\\b"),
    )
    private val TEMPORADA = Regex("(?i)\\b(?:temporada|season)\\s*(\\d{1,2})\\b|\\b(\\d{1,2})[ªa]\\s*temporada\\b")
    private val EPISODIO = Regex("(?i)\\b(?:epis[oó]dio|episode|ep)\\.?\\s*(?:n[ºo°]?\\.?\\s*)?#?\\s*(\\d{1,3})\\b|#(\\d{1,3})\\b")

    fun organizar(bruto: String, canal: String = "", series: List<String> = emptyList()): Organizado {
        var s = EMOJI.replace(bruto, " | ")
        val normalBruto = normal(s)
        val compilacao = COMPILACAO.containsMatchIn(normalBruto)
        val filme = !compilacao && FILME.containsMatchIn(normalBruto)

        // Temporada e episódio ("T2 E5", "S02E05", "Temporada 2", "Episódio 5", "#5").
        var temporada: Int? = null
        var episodio: Int? = null
        for (r in EP_TEMPORADA) r.find(s)?.let { m ->
            temporada = m.groupValues[1].toInt(); episodio = m.groupValues[2].toInt(); s = s.replaceRange(m.range, " | ")
        }
        TEMPORADA.find(s)?.let { m -> temporada = temporada ?: (m.groupValues[1].ifEmpty { m.groupValues[2] }).toInt(); s = s.replaceRange(m.range, " | ") }
        EPISODIO.find(s)?.let { m -> episodio = episodio ?: (m.groupValues[1].ifEmpty { m.groupValues[2] }).toInt(); s = s.replaceRange(m.range, " | ") }

        // Tira hashtags e parênteses/colchetes de enfeite ("(Official Video)", "[Clipe Infantil]").
        s = s.replace(Regex("#\\S+"), " ")
        s = Regex("[\\[(]([^\\])]*)[\\])]").replace(s) { m -> if (ehRuido(m.groupValues[1])) " " else m.value }

        // Pedaços com o separador que vinha antes deles (para remontar "Toy Story: Uma Aventura").
        val pedacos = mutableListOf<Pedaco>()
        var inicio = 0
        var sep = ""
        for (m in SEPARADOR.findAll(s)) {
            pedacos += Pedaco(juntor(sep), limparPontas(s.substring(inicio, m.range.first)))
            sep = m.value; inicio = m.range.last + 1
        }
        pedacos += Pedaco(juntor(sep), limparPontas(s.substring(inicio)))
        pedacos.removeAll { it.texto.isBlank() }

        val canalLimpo = semRuido(normal(canal))
        val seriesNormais = series.associateBy { semRuido(normal(it)) }.filterKeys { it.isNotEmpty() }

        // Qual pedaço é a série: uma que já existe, o nome do canal, ou o primeiro pedaço curto quando há episódio.
        var serie: String? = null
        var indiceSerie = -1
        for ((i, p) in pedacos.withIndex()) {
            val existente = seriesNormais[semRuido(normal(p.texto))]
            if (existente != null) { serie = existente; indiceSerie = i; break }
        }
        val uteis = pedacos.withIndex().filter { (i, p) -> i != indiceSerie && !ehRuido(p.texto) }
        if (serie == null && canalLimpo.length >= 3 && uteis.size > 1) {
            uteis.firstOrNull { (_, p) -> semRuido(normal(p.texto)).let { it.length >= 3 && (it == canalLimpo || canalLimpo.startsWith("$it ")) } }
                ?.let { (i, p) -> serie = arrumarCaixa(semRuidoNoTexto(p.texto)); indiceSerie = i }
        }
        val pareceEpisodio = episodio != null || normalBruto.contains("episodio")
        if (serie == null && pareceEpisodio && uteis.size > 1 && uteis[0].value.texto.split(' ').size <= 5) {
            serie = arrumarCaixa(semRuidoNoTexto(uteis[0].value.texto)); indiceSerie = uteis[0].index
        }

        // O que sobra é o nome. Pedaços que só repetem a série ou o canal ("Bluey Português") saem.
        val chaveSerie = serie?.let { semRuido(normal(it)) }
        val primeiro = uteis.firstOrNull { it.index != indiceSerie }?.index
        val resto = uteis.filter { (i, p) ->
            i != indiceSerie && semRuido(normal(p.texto)).let { n ->
                n != chaveSerie && n != canalLimpo &&
                    // Crédito do canal depois do nome ("Big Buck Bunny - Blender Foundation") sai.
                    !(i != primeiro && canalLimpo.length >= 3 && " $n ".contains(" $canalLimpo "))
            }
        }.map { it.value.copy(texto = arrumarCaixa(semRuidoNoTexto(it.value.texto))) }
        val titulo = when {
            // Episódio de série: o primeiro pedaço é o nome do episódio; o resto costuma ser enfeite.
            resto.isNotEmpty() && serie != null -> resto.first().texto
            resto.isNotEmpty() -> resto.mapIndexed { i, p -> if (i == 0) p.texto else p.juntor + p.texto }.joinToString("")
            episodio != null -> "Episódio $episodio"
            serie != null -> serie!!
            else -> arrumarCaixa(limparPontas(EMOJI.replace(bruto, " ")).ifBlank { bruto })
        }
        return Organizado(titulo.take(Painel.MAX_TITULO), serie?.take(Painel.MAX_TITULO), episodio, temporada, filme, compilacao)
    }

    /** Filme: pelo nome, ou longo (40 min ou mais) sem cara de série nem de compilação. */
    fun ehFilme(o: Organizado, duracaoMin: Int): Boolean =
        o.filme || (!o.compilacao && o.serie == null && o.episodio == null && duracaoMin >= 40)

    /** Deixa o nome da série/playlist limpo ("O Show da Luna - Episódios Completos" → "O Show da Luna"). */
    fun nomeDeSerie(bruto: String): String {
        val o = organizar(bruto)
        return o.serie ?: o.titulo
    }

    /** Tira as palavras de enfeite do texto, mantendo acentos e maiúsculas ("Peppa Pig em Português Brasil" → "Peppa Pig"). */
    private fun semRuidoNoTexto(p: String): String {
        val palavras = p.split(' ').filter { it.isNotBlank() }.toMutableList()
        val chaves = palavras.map { normal(it) }.toMutableList()
        var i = 0
        while (i < palavras.size) {
            val r = RUIDO.firstOrNull { r ->
                val partes = r.split(' ')
                i + partes.size <= chaves.size && partes.indices.all { chaves[i + it] == partes[it] }
            }
            if (r != null) {
                repeat(r.split(' ').size) { palavras.removeAt(i); chaves.removeAt(i) }
                // "em", "de"... que ficaram soltos antes do enfeite saem junto.
                while (i > 0 && chaves[i - 1] in PALAVRAS_PEQUENAS) { i--; palavras.removeAt(i); chaves.removeAt(i) }
            } else i++
        }
        while (chaves.isNotEmpty() && chaves.last() in PALAVRAS_PEQUENAS) { palavras.removeLast(); chaves.removeLast() }
        val limpo = limparPontas(palavras.joinToString(" "))
        return if (limpo.length >= 2) limpo else p
    }

    private data class Pedaco(val juntor: String, val texto: String)

    private fun juntor(sep: String): String = sep.trim().let {
        when {
            it.startsWith(":") -> ": "
            it.startsWith("!") -> "! "
            else -> " - "
        }
    }

    private fun ehRuido(p: String): Boolean = semRuido(normal(p)).isEmpty()

    /** Tira as palavras de enfeite; o que sobra é o conteúdo de verdade. */
    private fun semRuido(n: String): String {
        var x = " $n "
        for (r in RUIDO) x = x.replace(" $r ", " ")
        return x.replace(Regex("\\b(de|do|da|em|e|com|para)\\b"), " ").replace(Regex("\\s+"), " ").trim()
    }

    fun normal(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()
            .replace(Regex("[^a-z0-9]+"), " ").trim()

    private fun limparPontas(p: String): String =
        p.replace(Regex("\\s+"), " ").trim().trim('-', '|', '–', '—', '•', '·', ':', ',', '.', '/', ' ', '"', '\'', '*', '~', '_')

    /** "A ESCOVA DE DENTES" → "A Escova de Dentes". Nome normal fica como está. */
    private fun arrumarCaixa(p: String): String {
        val letras = p.filter { it.isLetter() }
        if (letras.length < 4 || letras.count { it.isUpperCase() } < letras.length * 0.7) return p
        return p.lowercase().split(' ').mapIndexed { i, w ->
            if (i > 0 && w in PALAVRAS_PEQUENAS) w else w.replaceFirstChar { it.titlecase() }
        }.joinToString(" ")
    }
}
