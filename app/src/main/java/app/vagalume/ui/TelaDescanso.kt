package app.vagalume.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vagalume.dados.Bloqueio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Confere na TV o mesmo PIN do painel. */
interface PinDaTv {
    val temPin: Boolean
    /** Segundos de espera depois de muitos erros (0 = pode tentar). */
    fun conferir(pin: String): ConferePin
}

data class ConferePin(val ok: Boolean, val esperaSeg: Int = 0)

private enum class Modo { DESCANSO, PIN, ESCOLHER }

/** Opções de tempo a mais (minutos) que o adulto escolhe na TV. */
val OPCOES_MAIS = listOf(15, 30, 60)

/**
 * "Acabou o tempo" / "Hora de descansar": tela calma, sem susto, sem contagem piscando.
 * Um adulto aperta ☰ no controle, digita o PIN e escolhe quanto tempo a mais.
 */
@Composable
fun TelaDescanso(bloqueio: Bloqueio, pin: PinDaTv?, aoLiberar: (Int) -> Unit, abrirQr: (() -> Unit)?) {
    var modo by remember { mutableStateOf(Modo.DESCANSO) }
    BackHandler(enabled = modo != Modo.DESCANSO) { modo = Modo.DESCANSO }

    // Aqui o ☰ é do adulto (pedir o PIN), não abre o QR direto.
    CompositionLocalProvider(LocalAbrirPainel provides null) {
        when (modo) {
            Modo.DESCANSO -> Descanso(bloqueio) {
                if (pin?.temPin == true) modo = Modo.PIN else abrirQr?.invoke()
            }
            Modo.PIN -> TecladoPin(pin!!) { modo = Modo.ESCOLHER }
            Modo.ESCOLHER -> EscolherMais { minutos -> modo = Modo.DESCANSO; aoLiberar(minutos) }
        }
    }
}

fun frasesDescanso(b: Bloqueio): Pair<String, String> = when (b) {
    Bloqueio.CEDO -> "Ainda é cedinho" to "Daqui a pouco pode assistir."
    Bloqueio.TARDE -> "Hora de descansar" to "Amanhã tem mais!"
    else -> "Acabou o tempo de hoje" to "Amanhã tem mais!"
}

@Composable
private fun Descanso(bloqueio: Bloqueio, aoMenu: () -> Unit) {
    val (titulo, frase) = frasesDescanso(bloqueio)
    FalarAoParar("$titulo. $frase")
    Box(
        Modifier.fillMaxSize().background(FundoNoite).controleRemoto { t -> if (t == Tecla.MENU) aoMenu(); true },
        contentAlignment = Alignment.Center,
    ) {
        Estrelas()
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(150.dp).brilho(true, CircleShape).clip(CircleShape).background(Cores.NavyEscuro), contentAlignment = Alignment.Center) {
                Icone(if (bloqueio == Bloqueio.CEDO) Icones.Sol else Icones.Lua, Cores.Vagalume, 78.dp)
            }
            Spacer(Modifier.height(34.dp))
            BasicText(titulo, style = texto(36.sp, FontWeight.Black))
            Spacer(Modifier.height(10.dp))
            BasicText(frase, style = texto(22.sp, FontWeight.ExtraBold, Cores.TextoSuave))
        }
        BasicText(
            "Adulto: aperte ☰ no controle para dar mais tempo",
            style = texto(12.sp, FontWeight.Bold, Cores.Apagado),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 30.dp),
        )
    }
}

/** Céu com estrelinhas paradas (desenho barato: nada se mexe). */
@Composable
internal fun Estrelas() {
    Canvas(Modifier.fillMaxSize()) {
        for ((x, y, r) in ESTRELAS) {
            drawCircle(Color.White.copy(alpha = 0.25f + r / 8f), radius = r.dp.toPx(), center = Offset(x * size.width, y * size.height))
        }
    }
}

private val ESTRELAS = listOf(
    Triple(0.08f, 0.14f, 1.6f), Triple(0.18f, 0.36f, 1.1f), Triple(0.27f, 0.10f, 2.0f), Triple(0.12f, 0.70f, 1.3f),
    Triple(0.31f, 0.82f, 1.0f), Triple(0.70f, 0.12f, 1.4f), Triple(0.82f, 0.30f, 2.2f), Triple(0.91f, 0.62f, 1.2f),
    Triple(0.76f, 0.84f, 1.6f), Triple(0.60f, 0.06f, 1.0f), Triple(0.94f, 0.12f, 1.1f), Triple(0.05f, 0.45f, 1.0f),
    Triple(0.40f, 0.20f, 1.0f), Triple(0.88f, 0.90f, 1.0f), Triple(0.22f, 0.92f, 1.4f),
)

private val TECLAS = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "apagar", "0", "ok")

@Composable
internal fun TecladoPin(pin: PinDaTv, aoAcertar: () -> Unit) {
    var sel by remember { mutableIntStateOf(0) }
    var digitado by remember { mutableStateOf("") }
    var mensagem by remember { mutableStateOf<String?>(null) }
    var conferindo by remember { mutableStateOf(false) }
    val escopo = rememberCoroutineScope()

    fun enviar() {
        if (conferindo || digitado.length < 4) { mensagem = "O PIN tem de 4 a 8 números"; return }
        conferindo = true
        val tentativa = digitado
        escopo.launch {
            // O PIN é conferido com cálculo pesado de propósito: fora da linha da tela.
            val r = withContext(Dispatchers.Default) { pin.conferir(tentativa) }
            conferindo = false
            digitado = ""
            if (r.ok) aoAcertar()
            else mensagem = if (r.esperaSeg > 0) "Muitas tentativas. Espere ${app.vagalume.painel.Painel.tempoHumano(r.esperaSeg)}." else "PIN errado"
        }
    }

    Box(
        Modifier.fillMaxSize().background(FundoNoite).controleRemoto { t ->
            when (t) {
                Tecla.ESQUERDA -> if (sel % 3 > 0) sel--
                Tecla.DIREITA -> if (sel % 3 < 2) sel++
                Tecla.CIMA -> if (sel >= 3) sel -= 3
                Tecla.BAIXO -> if (sel < 9) sel += 3
                Tecla.PLAY_PAUSE -> enviar()
                Tecla.OK -> when (val k = TECLAS[sel]) {
                    "apagar" -> digitado = digitado.dropLast(1)
                    "ok" -> enviar()
                    else -> if (digitado.length < 8 && !conferindo) { digitado += k; mensagem = null }
                }
                else -> {}
            }
            true
        },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icone(Icones.Cadeado, Cores.Vagalume, 22.dp)
                Spacer(Modifier.width(10.dp))
                BasicText("PIN do painel", style = texto(24.sp, FontWeight.Black))
            }
            Spacer(Modifier.height(14.dp))
            // Bolinhas no lugar dos números.
            Row(Modifier.height(18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (digitado.isEmpty()) BasicText(mensagem ?: (if (conferindo) "Conferindo…" else " "), style = texto(14.sp, FontWeight.Black, if (mensagem != null) Cores.Vagalume else Cores.Apagado))
                repeat(digitado.length) { Box(Modifier.size(14.dp).clip(CircleShape).background(Cores.Vagalume)) }
            }
            Spacer(Modifier.height(18.dp))
            for (linha in 0 until 4) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (col in 0 until 3) {
                        val i = linha * 3 + col
                        val ativo = i == sel
                        val forma = RoundedCornerShape(16.dp)
                        Box(
                            Modifier.size(78.dp, 50.dp)
                                .graphicsLayer { val e = if (ativo) 1.06f else 1f; scaleX = e; scaleY = e }
                                .brilho(ativo, forma).clip(forma)
                                .background(if (ativo) Cores.Vagalume else Cores.Vidro)
                                .then(if (ativo) Modifier.border(2.dp, Color.White, forma) else Modifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            val cor = if (ativo) Cores.TextoEscuro else Cores.Texto
                            when (val k = TECLAS[i]) {
                                "apagar" -> BasicText("Apagar", style = texto(14.sp, FontWeight.Black, cor))
                                "ok" -> BasicText("OK", style = texto(18.sp, FontWeight.Black, cor))
                                else -> BasicText(k, style = texto(22.sp, FontWeight.Black, cor))
                            }
                        }
                    }
                }
                if (linha < 3) Spacer(Modifier.height(12.dp))
            }
        }
        BasicText(
            "Voltar: cancela",
            style = texto(12.sp, FontWeight.Bold, Cores.Apagado),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp),
        )
    }
}

@Composable
private fun EscolherMais(aoEscolher: (Int) -> Unit) {
    var sel by remember { mutableIntStateOf(0) }
    Box(
        Modifier.fillMaxSize().background(FundoNoite).controleRemoto { t ->
            when (t) {
                Tecla.ESQUERDA -> if (sel > 0) sel--
                Tecla.DIREITA -> if (sel < OPCOES_MAIS.lastIndex) sel++
                Tecla.OK, Tecla.PLAY_PAUSE -> aoEscolher(OPCOES_MAIS[sel])
                else -> {}
            }
            true
        },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText("Quanto tempo a mais?", style = texto(28.sp, FontWeight.Black))
            Spacer(Modifier.height(34.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                OPCOES_MAIS.forEachIndexed { i, m ->
                    val ativo = i == sel
                    val forma = RoundedCornerShape(24.dp)
                    Column(
                        Modifier.size(170.dp, 120.dp)
                            .graphicsLayer { val e = if (ativo) 1.06f else 1f; scaleX = e; scaleY = e }
                            .brilho(ativo, forma).clip(forma)
                            .background(if (ativo) Cores.Vagalume else Cores.Vidro)
                            .then(if (ativo) Modifier.border(3.dp, Color.White, forma) else Modifier),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        val cor = if (ativo) Cores.TextoEscuro else Cores.Texto
                        BasicText(if (m < 60) "+$m" else "+1", style = texto(40.sp, FontWeight.Black, cor))
                        BasicText(if (m < 60) "minutos" else "hora", style = texto(15.sp, FontWeight.Black, cor))
                    }
                }
            }
        }
    }
}
