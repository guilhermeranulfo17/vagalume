package app.vagalume.painel

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder

/** O que um link colado no painel é. */
sealed interface Link {
    data class VideoYoutube(val id: String, val playlist: String? = null) : Link
    data class PlaylistYoutube(val id: String) : Link
    data class Arquivo(val url: String) : Link
    /** Página do Internet Archive (archive.org/details/...): a TV procura o vídeo .mp4 dentro dela. */
    data class InternetArchive(val id: String, val arquivo: String? = null) : Link
    data class Invalido(val motivo: String) : Link
}

object Links {
    private val ID_VIDEO = Regex("^[A-Za-z0-9_-]{11}$")
    private val ID_LISTA = Regex("^[A-Za-z0-9_-]{10,64}$")
    private val ID_ARCHIVE = Regex("^[A-Za-z0-9._-]{1,100}$")
    private val EXT_VIDEO = listOf(".mp4", ".m4v", ".webm", ".mkv", ".mov", ".m3u8", ".mpd")

    fun entender(bruto: String): Link {
        var texto = bruto.trim()
        if (texto.isEmpty()) return Link.Invalido("Cole um link.")
        // Às vezes o celular copia "Título do vídeo https://youtu.be/..." — pega só o link.
        Regex("https?://\\S+").find(texto)?.let { texto = it.value }
        if (ID_VIDEO.matches(texto)) return Link.VideoYoutube(texto)
        if (!texto.contains("://")) texto = "https://$texto"

        val uri = runCatching { URI(texto) }.getOrNull() ?: return Link.Invalido("Esse link não parece certo.")
        val host = (uri.host ?: return Link.Invalido("Esse link não parece certo.")).lowercase().removePrefix("www.").removePrefix("m.")
        val caminho = uri.rawPath ?: ""
        val params = parametros(uri.rawQuery)

        if (host == "youtu.be") {
            val id = caminho.trim('/').substringBefore('/')
            return if (ID_VIDEO.matches(id)) Link.VideoYoutube(id, params["list"]?.takeIf(ID_LISTA::matches)) else Link.Invalido("Não achei o vídeo nesse link.")
        }
        if (host == "youtube.com" || host == "music.youtube.com" || host == "youtube-nocookie.com") {
            val lista = params["list"]?.takeIf(ID_LISTA::matches)
            val partes = caminho.trim('/').split('/')
            val id = when {
                partes.firstOrNull() == "watch" -> params["v"]
                partes.firstOrNull() in setOf("shorts", "embed", "live", "v") -> partes.getOrNull(1)
                else -> null
            }
            return when {
                id != null && ID_VIDEO.matches(id) -> Link.VideoYoutube(id, lista)
                lista != null -> Link.PlaylistYoutube(lista)
                else -> Link.Invalido("Esse link do YouTube não é de um vídeo nem de uma playlist.")
            }
        }
        if (host == "archive.org") {
            val partes = caminho.trim('/').split('/').map { URLDecoder.decode(it, "UTF-8") }
            val id = partes.getOrNull(1)?.takeIf { ID_ARCHIVE.matches(it) }
            if (partes.firstOrNull() in setOf("details", "embed") && id != null) {
                return Link.InternetArchive(id, partes.drop(2).joinToString("/").ifBlank { null })
            }
        }
        if (uri.scheme == "http") return Link.Invalido("A TV só aceita links seguros (que começam com https).")
        if (uri.scheme != "https") return Link.Invalido("Esse link não parece certo.")
        val semQuery = caminho.lowercase()
        if (EXT_VIDEO.any { semQuery.endsWith(it) }) return Link.Arquivo(texto)
        return Link.Arquivo(texto).takeIf { pareceVideo(texto) }
            ?: Link.Invalido("Esse link não é de vídeo. Use um link do YouTube, do Internet Archive (archive.org) ou de um arquivo de vídeo (.mp4).")
    }

    /** Título bonito a partir do nome do arquivo: "meu_filme-720p.mp4" -> "Meu filme". */
    fun tituloDoArquivo(url: String): String {
        val nome = URLDecoder.decode(url.substringBefore('?').substringAfterLast('/'), "UTF-8").substringBeforeLast('.')
        val limpo = nome.replace(Regex("[._-]+"), " ").replace(Regex("(?i)\\b(\\d{3,4}p|x26[45]|h26[45]|hd|fhd)\\b"), "").trim().replace(Regex("\\s+"), " ")
        return limpo.replaceFirstChar { it.uppercase() }.ifEmpty { "Vídeo" }
    }

    private fun parametros(query: String?): Map<String, String> =
        query?.split('&')?.mapNotNull { p ->
            val k = p.substringBefore('=', "")
            if (k.isEmpty()) null else k to URLDecoder.decode(p.substringAfter('=', ""), "UTF-8")
        }?.toMap() ?: emptyMap()

    /** Pergunta ao servidor do link se é vídeo (sem baixar o arquivo). */
    private fun pareceVideo(url: String): Boolean = runCatching {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"; connectTimeout = 6000; readTimeout = 6000; instanceFollowRedirects = true
        }
        try {
            val tipo = c.contentType?.lowercase() ?: ""
            c.responseCode in 200..399 && (tipo.startsWith("video/") || "mpegurl" in tipo || "dash+xml" in tipo)
        } finally { c.disconnect() }
    }.getOrDefault(false)
}

/** Busca título e capa no YouTube (oEmbed: público, sem chave, sem conta). */
open class Youtube {

    data class Info(val titulo: String, val canal: String, val capa: String, val status: Status)
    enum class Status { OK, NAO_INCORPORA, NAO_ACHOU, SEM_INTERNET }

    open fun video(id: String): Info {
        val r = oembed("https://www.youtube.com/watch?v=$id")
        val capa = melhorCapa(id)
        return when (r.first) {
            200 -> Info(r.second?.optString("title") ?: "", r.second?.optString("author_name") ?: "", capa, Status.OK)
            401, 403 -> Info("", "", capa, Status.NAO_INCORPORA)
            in 400..499 -> Info("", "", "", Status.NAO_ACHOU)
            else -> Info("", "", "", Status.SEM_INTERNET)
        }
    }

    open fun playlist(id: String): Info {
        val r = oembed("https://www.youtube.com/playlist?list=$id")
        return when (r.first) {
            200 -> Info(r.second?.optString("title") ?: "", r.second?.optString("author_name") ?: "", r.second?.optString("thumbnail_url") ?: "", Status.OK)
            in 400..499 -> Info("", "", "", Status.NAO_ACHOU)
            else -> Info("", "", "", Status.SEM_INTERNET)
        }
    }

    /** Capa em 1280x720 quando existe; senão a de 480x360 (a TV corta as faixas pretas). */
    open fun melhorCapa(id: String): String {
        val grande = "https://i.ytimg.com/vi/$id/maxresdefault.jpg"
        val ok = runCatching {
            val c = (URL(grande).openConnection() as HttpURLConnection).apply { requestMethod = "HEAD"; connectTimeout = 5000; readTimeout = 5000 }
            try { c.responseCode == 200 } finally { c.disconnect() }
        }.getOrDefault(false)
        return if (ok) grande else "https://i.ytimg.com/vi/$id/hqdefault.jpg"
    }

    private fun oembed(alvo: String): Pair<Int, JSONObject?> = runCatching {
        val url = URL("https://www.youtube.com/oembed?format=json&url=" + URLEncoder.encode(alvo, "UTF-8"))
        val c = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000; readTimeout = 8000
            setRequestProperty("Accept-Language", "pt-BR,pt;q=0.9")
        }
        try {
            val codigo = c.responseCode
            codigo to (if (codigo == 200) JSONObject(c.inputStream.bufferedReader().use { it.readText() }) else null)
        } finally { c.disconnect() }
    }.getOrDefault(0 to null)
}

/**
 * Internet Archive (archive.org): biblioteca sem fins lucrativos com muitos filmes e desenhos em domínio público.
 * A página tem uma lista pública de arquivos (sem chave, sem conta); a TV escolhe os vídeos .mp4 dela.
 */
open class InternetArchive {

    data class Arquivo(val nome: String, val url: String, val titulo: String, val duracaoSeg: Int)
    data class Pagina(val titulo: String, val capa: String, val licenca: String, val arquivos: List<Arquivo>)

    open fun metadados(id: String): JSONObject? = runCatching {
        val c = (URL("https://archive.org/metadata/" + URLEncoder.encode(id, "UTF-8")).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000; readTimeout = 15000
        }
        try { if (c.responseCode == 200) JSONObject(c.inputStream.bufferedReader().use { it.readText() }) else null } finally { c.disconnect() }
    }.getOrNull()

    fun pagina(id: String): Pagina? = metadados(id)?.let { ler(id, it) }

    companion object {
        /** Formatos de vídeo que o Stick toca, do melhor para o pior (tamanho bom para a TV primeiro). */
        private val FORMATOS = listOf("h.264", "h.264 ia", "mpeg4", "512kb mpeg4", "h.264 hd")

        fun ler(id: String, meta: JSONObject): Pagina? {
            val m = meta.optJSONObject("metadata") ?: return null
            val titulo = texto(m.opt("title")).ifBlank { id }
            val lista = meta.optJSONArray("files") ?: return null
            val arquivos = (0 until lista.length()).mapNotNull { lista.optJSONObject(it) }
                .filter { f ->
                    val nome = f.optString("name").lowercase()
                    (nome.endsWith(".mp4") || nome.endsWith(".m4v")) && FORMATOS.indexOf(f.optString("format").lowercase()).let { it >= 0 || f.optString("source") == "original" }
                }
                // Um vídeo pode vir em vários tamanhos: fica com o melhor formato de cada um.
                .groupBy { f -> f.optString("original").ifBlank { f.optString("name") }.substringBeforeLast('.') }
                .map { (_, versoes) -> versoes.minBy { f -> FORMATOS.indexOf(f.optString("format").lowercase()).let { if (it < 0) 99 else it } } }
                .sortedBy { it.optString("name").lowercase() }
                .map { f ->
                    val nome = f.optString("name")
                    val url = "https://archive.org/download/" + caminho(id) + "/" + nome.split('/').joinToString("/") { caminho(it) }
                    Arquivo(nome, url, texto(f.opt("title")).ifBlank { Links.tituloDoArquivo(nome) }, segundos(f.optString("length")))
                }
            return Pagina(titulo, "https://archive.org/services/img/" + caminho(id), texto(m.opt("licenseurl")), arquivos)
        }

        private fun caminho(p: String) = URLEncoder.encode(p, "UTF-8").replace("+", "%20")

        private fun texto(v: Any?): String = when (v) {
            is org.json.JSONArray -> v.optString(0)
            null, JSONObject.NULL -> ""
            else -> v.toString()
        }.trim()

        /** "1234.5" ou "01:02:03" → segundos. */
        fun segundos(t: String): Int {
            if (t.isBlank()) return 0
            if (':' in t) return t.split(':').fold(0.0) { acc, p -> acc * 60 + (p.toDoubleOrNull() ?: 0.0) }.toInt()
            return t.toDoubleOrNull()?.toInt() ?: 0
        }

        /** Licença que deixa usar: domínio público ou Creative Commons. */
        fun licencaLivre(url: String) = url.contains("publicdomain") || url.contains("creativecommons.org")
    }
}
