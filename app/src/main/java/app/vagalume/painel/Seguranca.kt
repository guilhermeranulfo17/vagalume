package app.vagalume.painel

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * PIN do painel, bloqueio depois de erros, sessões do celular e o código do QR.
 *
 * - O PIN nunca é guardado: só um "resumo" (PBKDF2 com sal), que não dá para desfazer.
 * - Depois de 5 erros seguidos o painel espera (30 s, 1 min, 5 min, 15 min...). Vale para todos
 *   os aparelhos da casa juntos, e continua valendo se o app reiniciar.
 * - O celular fica lembrado por 30 dias (cookie). Só o resumo do cookie fica na TV.
 * - Criar o primeiro PIN ou trocar um PIN esquecido exige o código do QR mostrado na TV
 *   (prova de que a pessoa está na frente da TV).
 */
class Seguranca(private val arquivo: File, private val relogio: () -> Long = System::currentTimeMillis) {

    data class Resultado(val ok: Boolean, val esperaSeg: Int = 0, val sessao: String? = null)

    private val trava = Any()
    private var dados: JSONObject = carregar()
    private var codigo: String? = null
    private var codigoValeAte = 0L

    private fun carregar(): JSONObject =
        runCatching { JSONObject(arquivo.readText()) }.getOrDefault(JSONObject())

    private fun gravar() {
        arquivo.parentFile?.mkdirs()
        val tmp = File(arquivo.path + ".novo")
        tmp.writeText(dados.toString())
        if (!tmp.renameTo(arquivo)) { arquivo.delete(); tmp.renameTo(arquivo) }
    }

    val temPin: Boolean get() = synchronized(trava) { dados.has("pin") }

    /** Segundos que ainda faltam de bloqueio (0 = liberado). */
    fun esperaSeg(): Int = synchronized(trava) {
        val falta = dados.optLong("bloqueadoAte") - relogio()
        if (falta <= 0) 0 else ((falta + 999) / 1000).toInt()
    }

    // ---------- Código do QR ----------

    /** Gera um código novo (vale 15 min, uma vez só). Mostrado no QR da TV. */
    fun novoCodigo(): String = synchronized(trava) {
        val c = (1..6).map { LETRAS[aleatorio.nextInt(LETRAS.length)] }.joinToString("")
        codigo = c
        codigoValeAte = relogio() + 15 * 60_000L
        c
    }

    /** O código atual, se ainda vale (a TV usa para desenhar o QR sem trocar a cada tela). */
    fun codigoAtual(): String? = synchronized(trava) { codigo?.takeIf { relogio() < codigoValeAte } }

    private fun codigoConfere(c: String?): Boolean {
        val atual = codigo ?: return false
        if (c == null || relogio() >= codigoValeAte) return false
        return MessageDigest.isEqual(atual.toByteArray(), c.trim().uppercase().toByteArray())
    }

    // ---------- PIN ----------

    /** Cria o PIN (primeira vez) ou troca um PIN esquecido. Exige o código do QR. */
    fun definirPinComCodigo(pin: String, codigoQr: String?): Resultado = synchronized(trava) {
        esperaSeg().let { if (it > 0) return Resultado(false, it) }
        if (!pinValido(pin)) return Resultado(false)
        if (!codigoConfere(codigoQr)) return falhou()
        codigo = null // uma vez só
        salvarPin(pin)
        dados.put("sessoes", JSONArray()) // PIN novo: todo mundo entra de novo
        zerarFalhas()
        Resultado(true, sessao = novaSessao())
    }

    /** Troca o PIN sabendo o atual (pelo painel, já dentro). */
    fun trocarPin(atual: String, novo: String): Resultado = synchronized(trava) {
        esperaSeg().let { if (it > 0) return Resultado(false, it) }
        if (!pinValido(novo)) return Resultado(false)
        if (!pinConfere(atual)) return falhou()
        salvarPin(novo)
        dados.put("sessoes", JSONArray())
        zerarFalhas()
        Resultado(true, sessao = novaSessao())
    }

    fun entrar(pin: String): Resultado = synchronized(trava) {
        esperaSeg().let { if (it > 0) return Resultado(false, it) }
        if (!dados.has("pin") || !pinConfere(pin)) return falhou()
        zerarFalhas()
        Resultado(true, sessao = novaSessao())
    }

    /** Confere o PIN digitado na TV (sem abrir sessão de celular). Erros contam para o bloqueio. */
    fun conferir(pin: String): Resultado = synchronized(trava) {
        esperaSeg().let { if (it > 0) return Resultado(false, it) }
        if (!dados.has("pin") || !pinConfere(pin)) return falhou()
        zerarFalhas()
        Resultado(true)
    }

    private fun pinValido(pin: String) = pin.length in 4..8 && pin.all { it in '0'..'9' }

    private fun salvarPin(pin: String) {
        val sal = ByteArray(16).also(aleatorio::nextBytes)
        dados.put("pin", JSONObject().put("sal", hex(sal)).put("resumo", hex(pbkdf2(pin, sal, ITERACOES))).put("iteracoes", ITERACOES))
        gravar()
    }

    private fun pinConfere(pin: String): Boolean {
        val p = dados.optJSONObject("pin") ?: return false
        val esperado = p.getString("resumo")
        val calculado = hex(pbkdf2(pin, unhex(p.getString("sal")), p.optInt("iteracoes", ITERACOES)))
        return MessageDigest.isEqual(esperado.toByteArray(), calculado.toByteArray())
    }

    private fun falhou(): Resultado {
        val falhas = dados.optInt("falhas") + 1
        dados.put("falhas", falhas)
        val espera = when {
            falhas < 5 -> 0L
            falhas == 5 -> 30_000L
            falhas == 6 -> 60_000L
            falhas == 7 -> 5 * 60_000L
            else -> 15 * 60_000L
        }
        if (espera > 0) dados.put("bloqueadoAte", relogio() + espera)
        gravar()
        return Resultado(false, esperaSeg())
    }

    private fun zerarFalhas() { dados.put("falhas", 0); dados.remove("bloqueadoAte"); gravar() }

    // ---------- Sessões ----------

    private fun novaSessao(): String {
        val token = hex(ByteArray(32).also(aleatorio::nextBytes))
        val lista = dados.optJSONArray("sessoes") ?: JSONArray()
        val agora = relogio()
        val validas = (0 until lista.length()).map { lista.getJSONObject(it) }
            .filter { agora - it.optLong("criada") < SESSAO_MS }
            .takeLast(MAX_SESSOES - 1)
        dados.put("sessoes", JSONArray(validas + JSONObject().put("resumo", sha256(token)).put("criada", agora)))
        gravar()
        return token
    }

    fun sessaoValida(token: String?): Boolean {
        if (token.isNullOrBlank() || token.length != 64) return false
        val r = sha256(token)
        synchronized(trava) {
            val lista = dados.optJSONArray("sessoes") ?: return false
            val agora = relogio()
            return (0 until lista.length()).map { lista.getJSONObject(it) }
                .any { MessageDigest.isEqual(it.getString("resumo").toByteArray(), r.toByteArray()) && agora - it.optLong("criada") < SESSAO_MS }
        }
    }

    fun sair(token: String?) {
        if (token == null) return
        val r = sha256(token)
        synchronized(trava) {
            val lista = dados.optJSONArray("sessoes") ?: return
            dados.put("sessoes", JSONArray((0 until lista.length()).map { lista.getJSONObject(it) }.filter { it.getString("resumo") != r }))
            gravar()
        }
    }

    companion object {
        const val SESSAO_MS = 30L * 86_400_000L
        const val MAX_SESSOES = 8
        const val ITERACOES = 40_000
        private const val LETRAS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        private val aleatorio = SecureRandom()

        private fun pbkdf2(pin: String, sal: ByteArray, iteracoes: Int): ByteArray =
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(PBEKeySpec(pin.toCharArray(), sal, iteracoes, 256)).encoded

        fun sha256(s: String): String = hex(MessageDigest.getInstance("SHA-256").digest(s.toByteArray()))
        private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
        private fun unhex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }
}
