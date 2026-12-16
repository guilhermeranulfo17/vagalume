package app.vagalume.dados

import org.json.JSONArray
import org.json.JSONObject

/**
 * Catálogo <-> JSON. É o mesmo formato do arquivo no aparelho, do backup e do painel.
 * Campos novos sempre com valor padrão, para arquivos antigos continuarem abrindo.
 */
object Formato {
    const val MAX_NOME = 20

    fun paraJson(c: Catalogo): JSONObject = JSONObject().apply {
        put("formato", 1)
        put("perfis", JSONArray(c.perfis.map { perfilJson(it) }))
        put("categorias", JSONArray(c.categorias.map { categoriaJson(it) }))
        put("series", JSONArray(c.series.map { serieJson(it) }))
        put("videos", JSONArray(c.videos.map { videoJson(it) }))
        put("fileiras", JSONArray(c.fileiras.map { JSONObject().put("id", it.id).put("ligada", it.ligada) }))
        put("destaque", c.destaque ?: JSONObject.NULL)
        put("nome", c.nome ?: JSONObject.NULL)
        put("falar", c.falar)
        put("autoplay", c.autoplay)
        put("brincar", brincarJson(c.brincar))
    }

    fun brincarJson(b: Brincar) = JSONObject().put("ligado", b.ligado).put("assistirMin", b.assistirMin).put("brincarMin", b.brincarMin)
        .put("videos", JSONArray(b.videos.map { v ->
            JSONObject().put("id", v.id).put("titulo", v.titulo).put("arquivo", v.arquivo).put("duracaoSeg", v.duracaoSeg)
                .put("fim", v.fim).put("adicionadoEm", v.adicionadoEm)
        }))

    fun lerBrincar(o: JSONObject?): Brincar = if (o == null) Brincar() else Brincar(
        ligado = o.optBoolean("ligado", false),
        assistirMin = o.optInt("assistirMin", 30).coerceIn(5, 180),
        brincarMin = o.optInt("brincarMin", 15).coerceIn(1, 60),
        videos = o.optJSONArray("videos").objetos().mapNotNull { v ->
            val arquivo = v.optString("arquivo")
            // Só nome simples de arquivo (nada de caminho): o arquivo fica na pasta do app.
            if (!Regex("^[a-z0-9]{4,40}\\.(mp4|mov|m4v)$").matches(arquivo)) null
            else VideoPai(v.getString("id"), v.optString("titulo").take(60), arquivo, v.optInt("duracaoSeg").coerceIn(0, 600), v.optBoolean("fim"), v.optLong("adicionadoEm"))
        },
    )

    fun perfilJson(p: Perfil) = JSONObject().put("id", p.id).put("nome", p.nome).put("foto", p.foto).put("ativo", p.ativo)
        .put("limiteMin", p.limiteMin ?: JSONObject.NULL).put("inicioMin", p.inicioMin ?: JSONObject.NULL)
        .put("fimMin", p.fimMin ?: JSONObject.NULL).put("toleranciaMin", p.toleranciaMin)
    fun categoriaJson(c: Categoria) = JSONObject().put("id", c.id).put("nome", c.nome).put("icone", c.icone)
    fun serieJson(s: Serie) = JSONObject().put("id", s.id).put("titulo", s.titulo).put("capa", s.capa).put("fundo", s.fundo).put("teste", s.teste)
    fun videoJson(v: Video) = JSONObject().apply {
        put("id", v.id); put("titulo", v.titulo); put("fonte", v.fonte.name); put("endereco", v.endereco)
        put("capa", v.capa); put("fundo", v.fundo); put("duracaoMin", v.duracaoMin)
        put("categorias", JSONArray(v.categorias)); put("adicionadoEm", v.adicionadoEm)
        put("serie", v.serieId ?: JSONObject.NULL); put("episodio", v.episodio ?: JSONObject.NULL)
        put("perfis", JSONArray(v.perfis.toList())); put("publicado", v.publicado); put("teste", v.teste)
    }

    fun ler(texto: String, agora: Long = System.currentTimeMillis()): Catalogo = ler(JSONObject(texto), agora)

    fun ler(raiz: JSONObject, agora: Long = System.currentTimeMillis()): Catalogo = Catalogo(
        perfis = raiz.optJSONArray("perfis").objetos().map(::lerPerfil),
        categorias = raiz.optJSONArray("categorias").objetos().map(::lerCategoria),
        series = raiz.optJSONArray("series").objetos().map(::lerSerie),
        videos = raiz.optJSONArray("videos").objetos().map { lerVideo(it, agora) },
        fileiras = raiz.optJSONArray("fileiras").objetos().map { ConfigFileira(it.getString("id"), it.optBoolean("ligada", true)) },
        destaque = raiz.textoOuNulo("destaque"),
        nome = raiz.textoOuNulo("nome")?.trim()?.take(Formato.MAX_NOME)?.ifBlank { null },
        falar = raiz.optBoolean("falar", true),
        autoplay = raiz.optBoolean("autoplay", true),
        brincar = lerBrincar(raiz.optJSONObject("brincar")),
    )

    fun lerPerfil(o: JSONObject) = Perfil(
        o.getString("id"), o.getString("nome"), o.optString("foto"), o.optBoolean("ativo", true),
        // Arquivo antigo (sem o campo) = limite padrão; campo nulo = sem limite.
        limiteMin = if (!o.has("limiteMin")) Perfil.LIMITE_PADRAO else o.inteiroOuNulo("limiteMin")?.coerceIn(5, 600),
        inicioMin = o.inteiroOuNulo("inicioMin")?.coerceIn(0, 1439),
        fimMin = o.inteiroOuNulo("fimMin")?.coerceIn(1, 1440),
        toleranciaMin = o.optInt("toleranciaMin", Perfil.TOLERANCIA_PADRAO).coerceIn(0, 60),
    )

    fun JSONObject.inteiroOuNulo(campo: String): Int? = if (!has(campo) || isNull(campo)) null else optInt(campo)
    fun lerCategoria(o: JSONObject) = Categoria(o.getString("id"), o.getString("nome"), o.optString("icone", "estrela"))
    fun lerSerie(o: JSONObject) = Serie(o.getString("id"), o.getString("titulo"), o.optString("capa"), o.optString("fundo"), o.optBoolean("teste"))

    fun lerVideo(o: JSONObject, agora: Long = System.currentTimeMillis()): Video {
        val capa = o.optString("capa")
        return Video(
            id = o.getString("id"),
            titulo = o.getString("titulo"),
            fonte = Fonte.valueOf(o.getString("fonte")),
            endereco = o.getString("endereco"),
            capa = capa,
            fundo = o.optString("fundo").ifEmpty { capa },
            duracaoMin = o.optInt("duracaoMin", 0),
            categorias = o.optJSONArray("categorias").textos(),
            adicionadoEm = when {
                o.has("adicionadoEm") -> o.getLong("adicionadoEm")
                else -> agora - o.optLong("diasAtras", 0) * 86_400_000L
            },
            serieId = o.textoOuNulo("serie"),
            episodio = if (o.has("episodio") && !o.isNull("episodio")) o.getInt("episodio") else null,
            perfis = o.optJSONArray("perfis").textos().toSet(),
            publicado = o.optBoolean("publicado", true),
            teste = o.optBoolean("teste"),
        )
    }

    fun JSONArray?.objetos(): List<JSONObject> = this?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } } ?: emptyList()
    fun JSONArray?.textos(): List<String> = this?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
    fun JSONObject.textoOuNulo(campo: String): String? = if (!has(campo) || isNull(campo)) null else optString(campo).ifEmpty { null }
}
