package app.vagalume.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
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
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import app.vagalume.dados.HoraDeBrincar
import app.vagalume.dados.Perfil
import app.vagalume.dados.Repositorio
import app.vagalume.sistema.Som
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private enum class Fase { VIDEO, POTE, PIN, VIDEO_FIM, FIM }

/**
 * Hora de brincar (decisões 40–41): vídeo do pai → pote enchendo de vagalumes → "Pode voltar!".
 * Sem números (ela não lê). A TV fica parada até o pote encher; só um adulto (☰ + PIN) libera antes.
 *
 * [comVideo] = acabou de chegar do fim de um desenho (toca o vídeo do pai). Sem ele, é a pausa que
 * continua (app reaberto no meio). [teste] = o pai pediu pelo painel: 1 minuto, sem vagalume, Voltar sai.
 * [aoTerminar] recebe true quando ela cumpriu a pausa.
 */
@Composable
fun TelaBrincar(
    repo: Repositorio,
    perfil: Perfil,
    teste: Boolean,
    comVideo: Boolean,
    pinTv: PinDaTv?,
    aoTerminar: (cumpriu: Boolean) -> Unit,
) {
    val falador = LocalFalador.current
    val video = remember { if (comVideo) repo.sortearVideoPai(perfil) else null }
    val arquivo = remember(video) { video?.let { repo.arquivoPai(it) } }
    val total = if (teste) HoraDeBrincar.TESTE_MS else repo.catalogo.brincar.brincarMin * 60_000L
    val ateTeste = remember { System.currentTimeMillis() + HoraDeBrincar.TESTE_MS }
    fun restante(): Long = if (teste) ateTeste - System.currentTimeMillis() else repo.pausaRestanteMs(perfil) ?: 0L

    var fase by remember { mutableStateOf(if (arquivo != null) Fase.VIDEO else Fase.POTE) }
    var fracao by remember { mutableFloatStateOf(1f - (restante().toFloat() / total).coerceIn(0f, 1f)) }
    val videoFim = remember { repo.videoPaiDoFim() }

    // O tempo da pausa corre também durante o vídeo do pai. Confere a cada segundo.
    LaunchedEffect(Unit) {
        while (true) {
            val r = restante()
            fracao = 1f - (r.toFloat() / total).coerceIn(0f, 1f)
            if (r <= 0 && (fase == Fase.POTE || fase == Fase.PIN)) {
                fase = if (videoFim != null && repo.arquivoPai(videoFim) != null) Fase.VIDEO_FIM else Fase.FIM
            }
            delay(1_000)
        }
    }
    LaunchedEffect(fase) {
        when (fase) {
            Fase.POTE -> falador?.falar("Hora de brincar! Quando o pote encher de vagalumes, pode voltar.")
            Fase.FIM -> { Som.sino(); falador?.falar(if (teste) "Pode voltar!" else "Pode voltar! Você ganhou um vagalume!") }
            else -> {}
        }
    }

    // Voltar: no teste sai; na pausa de verdade, o vídeo do pai pode ser pulado, o pote não.
    BackHandler {
        when {
            teste -> aoTerminar(false)
            fase == Fase.VIDEO -> fase = Fase.POTE
            fase == Fase.PIN -> fase = Fase.POTE
            fase == Fase.VIDEO_FIM -> fase = Fase.FIM
            fase == Fase.FIM -> aoTerminar(true)
        }
    }

    CompositionLocalProvider(LocalAbrirPainel provides null) {
        when (fase) {
            Fase.VIDEO -> VideoDoPai(arquivo!!, { repo.anotarErroPai(video!!, it) }) { fase = if (restante() <= 0) Fase.FIM else Fase.POTE }
            Fase.VIDEO_FIM -> VideoDoPai(repo.arquivoPai(videoFim!!)!!, { repo.anotarErroPai(videoFim, it) }) { fase = Fase.FIM }
            Fase.PIN -> TecladoPin(pinTv!!) { aoTerminar(false) }
            Fase.POTE -> Pote(fracao, teste) { if (pinTv?.temPin == true && !teste) fase = Fase.PIN }
            Fase.FIM -> Comemorar(if (teste) repo.vagalumes(perfil.id) else repo.vagalumes(perfil.id) + 1, ganhou = !teste) { aoTerminar(true) }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoDoPai(arquivo: java.io.File, anotar: (String?) -> Unit, aoAcabar: () -> Unit) {
    val context = LocalContext.current
    val player = remember(arquivo) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(arquivo)))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        val ouvinte = object : Player.Listener {
            override fun onPlaybackStateChanged(s: Int) {
                if (s == Player.STATE_READY) anotar(null)
                if (s == Player.STATE_ENDED) aoAcabar()
            }
            // Não tocou (ex.: vídeo HDR/HEVC do iPhone que o Stick não abre): anota para o painel explicar e segue para o pote.
            override fun onPlayerError(error: PlaybackException) { anotar(error.errorCodeName); aoAcabar() }
        }
        player.addListener(ouvinte)
        onDispose { player.removeListener(ouvinte); player.release() }
    }
    Box(Modifier.fillMaxSize().background(Color.Black).controleRemoto { t ->
        if (t == Tecla.OK || t == Tecla.PLAY_PAUSE) { if (player.isPlaying) player.pause() else player.play() }
        true
    }) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    this.player = player
                    keepScreenOn = true
                    isFocusable = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** O pote enchendo. Os vagalumes piscam devagar (10 quadros por segundo: leve para o Stick). */
@Composable
private fun Pote(fracao: Float, teste: Boolean, aoMenu: () -> Unit) {
    var fase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (true) { delay(100); fase = (fase + 0.04f) % 1f } }
    Box(
        Modifier.fillMaxSize().background(FundoNoite).controleRemoto { t -> if (t == Tecla.MENU) aoMenu(); true },
        contentAlignment = Alignment.Center,
    ) {
        Estrelas()
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText("Hora de brincar!", style = texto(34.sp, FontWeight.Black))
            Spacer(Modifier.height(18.dp))
            Canvas(Modifier.size(200.dp, 270.dp)) { desenharPote(HoraDeBrincar.noPote(fracao), fase) }
            Spacer(Modifier.height(16.dp))
            BasicText("Quando o pote encher, pode voltar", style = texto(18.sp, FontWeight.ExtraBold, Cores.TextoSuave))
        }
        BasicText(
            if (teste) "Teste: a pausa de verdade dura o tempo escolhido no painel. Voltar sai." else "Adulto: aperte ☰ no controle para liberar agora",
            style = texto(12.sp, FontWeight.Bold, Cores.Apagado),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp),
        )
    }
}

/** Fim: pote cheio, "Pode voltar!" e a coleção de vagalumes que ela já ganhou. */
@Composable
private fun Comemorar(colecao: Int, ganhou: Boolean = true, aoVoltar: () -> Unit) {
    var fase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (true) { delay(100); fase = (fase + 0.04f) % 1f } }
    Box(
        Modifier.fillMaxSize().background(FundoNoite).controleRemoto { t -> if (t == Tecla.OK || t == Tecla.PLAY_PAUSE) aoVoltar(); true },
        contentAlignment = Alignment.Center,
    ) {
        Estrelas()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(170.dp, 230.dp)) { desenharPote(HoraDeBrincar.POTE, fase) }
            Spacer(Modifier.width(48.dp))
            Column {
                BasicText("Pode voltar!", style = texto(40.sp, FontWeight.Black, Cores.Vagalume))
                Spacer(Modifier.height(8.dp))
                BasicText(if (ganhou) "Você ganhou um vagalume!" else "Teste da Hora de brincar", style = texto(20.sp, FontWeight.ExtraBold, Cores.TextoSuave))
                Spacer(Modifier.height(18.dp))
                // A coleção: um pontinho brilhante por pausa cumprida (sem números).
                Canvas(Modifier.size(380.dp, 70.dp)) {
                    val r = 7.dp.toPx()
                    val passo = r * 3.2f
                    val porLinha = (size.width / passo).toInt().coerceAtLeast(1)
                    for (i in 0 until colecao.coerceAtMost(porLinha * 3)) {
                        val c = Offset(r * 1.6f + (i % porLinha) * passo, r * 1.6f + (i / porLinha) * passo)
                        vagalume(c, r, if (i == colecao - 1) 1f else 0.75f)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Box(
                    Modifier.brilho(true, CircleShape).clip(CircleShape).background(Cores.Vagalume)
                        .border(3.dp, Color.White, CircleShape).padding(horizontal = 26.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icone(Icones.Play, Cores.TextoEscuro, 18.dp)
                        BasicText("Voltar a assistir", style = texto(18.sp, FontWeight.Black, Cores.TextoEscuro))
                    }
                }
            }
        }
    }
}

/** Posições dos vagalumes dentro do pote (fração da largura/altura do vidro), de baixo para cima. */
private val LUGARES = listOf(
    0.30f to 0.88f, 0.62f to 0.84f, 0.46f to 0.76f, 0.75f to 0.70f, 0.24f to 0.68f, 0.52f to 0.62f,
    0.36f to 0.54f, 0.70f to 0.50f, 0.22f to 0.44f, 0.56f to 0.40f, 0.40f to 0.32f, 0.68f to 0.28f,
)

private fun DrawScope.desenharPote(quantos: Int, fase: Float) {
    val w = size.width
    val h = size.height
    val tampaH = h * 0.11f
    val vidroTop = tampaH * 0.8f
    // Vidro
    drawRoundRect(Color(0x1AFFFFFF), Offset(0f, vidroTop), Size(w, h - vidroTop), CornerRadius(w * 0.16f))
    drawRoundRect(Color(0x66FFFFFF), Offset(0f, vidroTop), Size(w, h - vidroTop), CornerRadius(w * 0.16f), style = Stroke(3.dp.toPx()))
    // Brilho do vidro
    drawRoundRect(Color(0x22FFFFFF), Offset(w * 0.1f, vidroTop + h * 0.08f), Size(w * 0.07f, h * 0.55f), CornerRadius(w * 0.04f))
    // Tampa
    drawRoundRect(Color(0xFF6B4F2A), Offset(w * 0.12f, 0f), Size(w * 0.76f, tampaH), CornerRadius(tampaH * 0.35f))
    drawRoundRect(Color(0xFF8C6A3A), Offset(w * 0.12f, 0f), Size(w * 0.76f, tampaH * 0.45f), CornerRadius(tampaH * 0.35f))
    // Vagalumes
    val r = w * 0.045f
    for (i in 0 until quantos.coerceAtMost(LUGARES.size)) {
        val (fx, fy) = LUGARES[i]
        val brilho = 0.7f + 0.3f * sin(2 * PI * (fase + i * 0.37f)).toFloat()
        vagalume(Offset(fx * w, vidroTop + fy * (h - vidroTop)), r, brilho)
    }
}

private fun DrawScope.vagalume(c: Offset, r: Float, brilho: Float) {
    drawCircle(Brush.radialGradient(listOf(Cores.Vagalume.copy(alpha = 0.55f * brilho), Color.Transparent), c, r * 3.2f), r * 3.2f, c)
    drawCircle(Color(0xFFFFF4C2).copy(alpha = brilho), r, c)
}

/** Para as capturas de tela dos testes. */
@Composable
internal fun PoteParaTeste(fracao: Float) = Pote(fracao, false) {}

@Composable
internal fun ComemorarParaTeste(colecao: Int) = Comemorar(colecao) {}
