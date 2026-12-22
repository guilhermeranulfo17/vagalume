package app.vagalume.ui

import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import app.vagalume.dados.Bloqueio
import app.vagalume.dados.Fonte
import app.vagalume.dados.Tempo
import app.vagalume.dados.Perfil
import app.vagalume.dados.Repositorio
import app.vagalume.dados.Video
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import kotlinx.coroutines.delay

enum class Problema { NENHUM, REDE, INDISPONIVEL }

class EstadoPlayer {
    var posicaoMs by mutableLongStateOf(0L)
    var duracaoMs by mutableLongStateOf(0L)
    var tocando by mutableStateOf(false)
    /** Já tocou alguma vez (antes disso a capa cobre a tela enquanto o vídeo carrega). */
    var comecou by mutableStateOf(false)
    var carregando by mutableStateOf(true)
    var terminou by mutableStateOf(false)
    var problema by mutableStateOf(Problema.NENHUM)
    /** Áudios do arquivo (nome do idioma). Só aparece a escolha com mais de um. */
    var audios by mutableStateOf(emptyList<String>())
    var audioAtual by mutableIntStateOf(0)
}

/** Nome do idioma em português ("pt" → "Português"). */
fun nomeIdioma(codigo: String?, i: Int): String {
    val c = codigo?.takeIf { it.isNotBlank() && it != "und" } ?: return "Áudio ${i + 1}"
    val nome = java.util.Locale.forLanguageTag(c).getDisplayLanguage(java.util.Locale.forLanguageTag("pt-BR"))
    return nome.ifBlank { c }.replaceFirstChar { it.titlecase() }
}

interface Controle {
    fun play()
    fun pause()
    fun irPara(ms: Long)
    fun recomecar()
    fun tentarDeNovo()
    /** Liga ou desliga a legenda (só no YouTube). */
    fun legenda(ligar: Boolean) {}
    /** Troca o áudio (só arquivo com mais de um idioma). */
    fun escolherAudio(i: Int) {}
}

private const val PULO_MS = 10_000L
const val CONTAGEM_SEG = 10

@Composable
fun TelaPlayer(
    repo: Repositorio,
    perfil: Perfil,
    video: Video,
    aoSair: () -> Unit,
    aoAbrirOutro: (Video) -> Unit,
    pinTv: PinDaTv? = null,
    /** Fim do desenho e já assistiu muito seguido: a TV vai para a Hora de brincar. */
    aoBrincar: (() -> Unit)? = null,
) {
    val estado = remember(video.id) { EstadoPlayer() }
    var controle by remember(video.id) { mutableStateOf<Controle?>(null) }
    val inicioMs = remember(video.id) { repo.progresso(perfil.id, video.id)?.takeIf { !it.terminou }?.posicaoMs ?: 0L }
    // Sugestões do fim: calculadas fora da linha da tela, enquanto o vídeo começa.
    val sugestoes by produceState(emptyList<Video>(), video.id) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { repo.sugestoes(perfil.id, video) }
    }
    var controlesVisiveis by remember { mutableStateOf(true) }
    var toque by remember { mutableIntStateOf(0) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var selFim by remember { mutableIntStateOf(0) }
    var legenda by remember { mutableStateOf(false) }
    /** Botão escolhido no menu da pausa (-1 = nenhum: as setas mexem no vídeo). */
    var opcao by remember(video.id) { mutableIntStateOf(-1) }

    fun salvar(avisar: Boolean = true) {
        val dur = estado.duracaoMs
        if (dur <= 0) return
        val pos = if (estado.terminou) dur else estado.posicaoMs
        repo.salvarProgresso(perfil.id, video.id, pos, dur, avisar)
        if (video.duracaoMin <= 0) repo.aprenderDuracao(video.id, dur)
    }
    val salvarAtual by rememberUpdatedState({ salvar(true) })
    val salvarQuieto by rememberUpdatedState({ salvar(false) })

    // ---- Tempo de tela: conta só o tempo com o vídeo tocando, grava a cada 5 s.
    val falador = LocalFalador.current
    val contador = remember(video.id) { Contador() }
    /** Tempo acabou e o vídeo parou (mostra a tela calma por cima). */
    var acabou by remember(video.id) { mutableStateOf<Bloqueio?>(null) }
    /** Tempo acabou, mas falta pouco do vídeo: deixa terminar e depois descansa. */
    var ultimoVideo by remember(video.id) { mutableStateOf(false) }
    var avisouTempo by remember(video.id) { mutableStateOf(false) }
    var avisoTempo by remember { mutableStateOf<String?>(null) }

    fun conferirTempo() {
        val seg = contador.tirarSegundos()
        if (seg > 0) repo.somarTempo(perfil.id, video.id, seg)
        val s = repo.situacao(perfil)
        val r = s.restanteSeg
        if (s.livre && r != null && r <= Tempo.AVISO_SEG && !avisouTempo) {
            avisouTempo = true
            avisoTempo = "Faltam 5 minutinhos"
            falador?.falar("Faltam cinco minutinhos")
        }
        if (s.livre) { if (acabou != null) acabou = null; return }
        if (acabou != null || ultimoVideo || estado.terminou) return
        val falta = estado.duracaoMs - estado.posicaoMs
        if (estado.comecou && estado.duracaoMs > 0 && Tempo.deixaTerminar(perfil, falta)) {
            ultimoVideo = true
            avisoTempo = "Último vídeo de hoje"
        } else {
            controle?.pause()
            acabou = s.bloqueio
        }
    }
    val conferir by rememberUpdatedState(::conferirTempo)

    LaunchedEffect(video.id) {
        conferir() // abriu um vídeo sem tempo: nem começa
        while (true) {
            delay(1_000)
            contador.passou(estado.tocando)
            if (contador.ticks % 5 == 0) { salvarQuieto(); conferir() }
        }
    }
    LaunchedEffect(avisoTempo) { if (avisoTempo != null) { delay(7_000); avisoTempo = null } }
    DisposableEffect(video.id) { onDispose { contador.tirarSegundos().let { if (it > 0) repo.somarTempo(perfil.id, video.id, it) } } }
    // Liberou mais tempo pelo celular: a tela calma some sozinha (confere a cada 2 s enquanto parado).
    LaunchedEffect(acabou) { while (acabou != null) { delay(2_000); conferir() } }
    DisposableEffect(video.id) { onDispose { salvarAtual() } }
    // Fim do vídeo: o próximo já vem selecionado e começa sozinho depois de uma contagem
    // (como nos streamings grandes). Mexer nas setas cancela; sem tempo de tela, não começa.
    var contagem by remember(video.id) { mutableIntStateOf(-1) }
    LaunchedEffect(estado.terminou) {
        if (!estado.terminou) { contagem = -1; return@LaunchedEffect }
        if (aoBrincar != null && acabou == null && !ultimoVideo && repo.precisaBrincar(perfil)) {
            salvarAtual()
            aoBrincar()
            return@LaunchedEffect
        }
        val automatico = repo.catalogo.autoplay && sugestoes.isNotEmpty() && !ultimoVideo && acabou == null
        selFim = if (automatico) 1 else 0
        contagem = if (automatico) CONTAGEM_SEG else -1
        salvarAtual()
    }
    LaunchedEffect(contagem) {
        if (contagem > 0) { delay(1_000); contagem-- }
        else if (contagem == 0) {
            contagem = -1
            if (repo.situacao(perfil).livre && !ultimoVideo && acabou == null) aoAbrirOutro(sugestoes[0])
        }
    }
    LaunchedEffect(toque, estado.tocando) {
        controlesVisiveis = true
        if (estado.tocando) { delay(3_500); controlesVisiveis = false }
    }
    LaunchedEffect(aviso, toque) { if (aviso != null) { delay(900); aviso = null } }
    // Internet caiu: tenta de novo sozinho, sem mensagem técnica.
    LaunchedEffect(estado.problema) {
        while (estado.problema == Problema.REDE) { delay(5_000); controle?.tentarDeNovo() }
    }
    // A internet voltou: tenta na hora, sem esperar a próxima volta.
    val voltou = app.vagalume.sistema.Conexao.voltou
    LaunchedEffect(voltou) { if (voltou > 0 && estado.problema == Problema.REDE) controle?.tentarDeNovo() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { controle?.pause(); salvarAtual() }

    // Menu da pausa: próximo episódio (série), legenda (YouTube) e áudio (arquivo com mais de um idioma).
    // A primeira sugestão é o episódio seguinte quando o vídeo é de uma série.
    val proximoEp = sugestoes.firstOrNull()?.takeIf { video.serieId != null && it.serieId == video.serieId }
    val opcoes = buildList {
        if (proximoEp != null) add("proximo")
        if (video.fonte == Fonte.YOUTUBE) add("legenda")
        if (estado.audios.size > 1) add("audio")
    }
    val pausado = estado.comecou && !estado.tocando && !estado.carregando && !estado.terminou && estado.problema == Problema.NENHUM
    LaunchedEffect(pausado) { if (!pausado) opcao = -1 }
    fun acionar(qual: String) {
        when (qual) {
            "proximo" -> proximoEp?.let { if (repo.situacao(perfil).livre && !ultimoVideo) aoAbrirOutro(it) }
            "legenda" -> {
                legenda = !legenda
                controle?.legenda(legenda)
                aviso = if (legenda) "Legenda ligada" else "Legenda desligada"
            }
            "audio" -> {
                val proximo = (estado.audioAtual + 1) % estado.audios.size
                controle?.escolherAudio(proximo)
                aviso = "Áudio: " + estado.audios[proximo]
            }
        }
    }

    fun pular(delta: Long) {
        val c = controle ?: return
        val dur = estado.duracaoMs
        val alvo = (estado.posicaoMs + delta).coerceIn(0L, if (dur > 0) dur - 1_000 else Long.MAX_VALUE)
        estado.posicaoMs = alvo
        c.irPara(alvo)
        aviso = if (delta > 0) "+10" else "−10"
    }

    Box(
        Modifier.fillMaxSize().background(Color.Black).controleRemoto { t ->
            when {
                acabou != null -> {}
                estado.problema == Problema.INDISPONIVEL -> if (t == Tecla.OK) aoSair()
                estado.terminou -> when (t) {
                    Tecla.ESQUERDA -> { contagem = -1; if (selFim > 0) selFim-- }
                    Tecla.DIREITA -> { contagem = -1; if (selFim < sugestoes.size) selFim++ }
                    Tecla.OK, Tecla.PLAY_PAUSE ->
                        if (selFim == 0) { estado.terminou = false; controle?.recomecar() } else aoAbrirOutro(sugestoes[selFim - 1])
                    else -> {}
                }
                // Pausado, com um botão do menu escolhido: as setas andam entre os botões.
                opcao >= 0 && pausado -> {
                    toque++
                    when (t) {
                        Tecla.ESQUERDA -> opcao = (opcao - 1).coerceAtLeast(0)
                        Tecla.DIREITA -> opcao = (opcao + 1).coerceAtMost(opcoes.lastIndex)
                        Tecla.CIMA -> opcao = -1
                        Tecla.OK -> opcoes.getOrNull(opcao)?.let { acionar(it) }
                        Tecla.PLAY_PAUSE -> { opcao = -1; controle?.play() }
                        else -> {}
                    }
                }
                else -> {
                    toque++
                    when (t) {
                        Tecla.OK, Tecla.PLAY_PAUSE -> controle?.let { if (estado.tocando) it.pause() else it.play() }
                        Tecla.ESQUERDA, Tecla.VOLTAR_10 -> pular(-PULO_MS)
                        Tecla.DIREITA, Tecla.AVANCAR_10 -> pular(PULO_MS)
                        // ↑/↓ com o vídeo tocando só mostram os controles (antes trocavam a legenda sem querer).
                        Tecla.BAIXO -> if (pausado && opcoes.isNotEmpty()) opcao = 0
                        else -> {}
                    }
                }
            }
            true
        },
    ) {
        when (video.fonte) {
            Fonte.ARQUIVO -> PlayerArquivo(video.endereco, inicioMs, estado) { controle = it }
            Fonte.YOUTUBE -> PlayerYoutube(video.endereco, inicioMs, estado, { legenda }) { controle = it }
        }

        // Enquanto o vídeo não começa, e na pausa do YouTube: a capa em tela cheia, escurecida.
        // Na pausa o YouTube mostra miniaturas de outros vídeos (que o pai não escolheu): a capa cobre.
        val pausadoYoutube = video.fonte == Fonte.YOUTUBE && estado.comecou && !estado.tocando && !estado.carregando && !estado.terminou
        if ((!estado.comecou || pausadoYoutube) && estado.problema == Problema.NENHUM) {
            Box(Modifier.fillMaxSize().background(Cores.Fundo)) {
                Imagem(video.fundo.ifBlank { video.capa }, Modifier.fillMaxSize(), alpha = 0.55f, grande = true)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x66070B16), Color(0xE6070B16)))))
            }
        }
        if (estado.carregando && estado.problema == Problema.NENHUM && !estado.terminou) Carregando(Modifier.align(Alignment.Center))

        AnimatedVisibility(
            controlesVisiveis && !estado.terminou && estado.problema == Problema.NENHUM,
            enter = fadeIn(tween(150)), exit = fadeOut(tween(300)),
        ) {
            Controles(video.titulo, estado, aviso, if (pausado) opcoes.map { q ->
                when (q) {
                    "proximo" -> "Próximo episódio"
                    "legenda" -> "Legenda: " + if (legenda) "ligada" else "desligada"
                    else -> "Áudio: " + estado.audios.getOrElse(estado.audioAtual) { "" }
                }
            } else emptyList(), opcao)
        }

        when (estado.problema) {
            Problema.REDE -> Aviso(Icones.Lua, "Já, já volta…")
            Problema.INDISPONIVEL -> Aviso(Icones.Lua, "Esse vídeo não quis abrir. Vamos escolher outro?")
            Problema.NENHUM -> {}
        }

        avisoTempo?.let { AvisoTempo(it, Modifier.align(Alignment.TopCenter)) }

        // Acabou o tempo: no fim do último vídeo, ou parando o vídeo (se faltava muito).
        val descanso = acabou ?: if (estado.terminou && ultimoVideo) repo.situacao(perfil).bloqueio.takeIf { it != Bloqueio.NENHUM } else null
        if (descanso != null) {
            TelaDescanso(descanso, pinTv, aoLiberar = { m ->
                repo.darMaisTempo(perfil.id, m)
                ultimoVideo = false; avisouTempo = false
                if (acabou != null) { acabou = null; controle?.play() }
            }, abrirQr = null)
        } else if (estado.terminou) TelaFim(video, sugestoes, selFim, contagem)
    }
}

/** Conta o tempo com o vídeo tocando (a pausa não gasta o tempo da criança). */
private class Contador {
    private var ms = 0L
    private var ultimo = android.os.SystemClock.elapsedRealtime()
    var ticks = 0
        private set

    fun passou(tocando: Boolean) {
        val agora = android.os.SystemClock.elapsedRealtime()
        if (tocando) ms += (agora - ultimo).coerceIn(0, 2_000)
        ultimo = agora
        ticks++
    }

    fun tirarSegundos(): Int { val s = (ms / 1000).toInt(); ms -= s * 1000L; return s }
}

/** Aviso calmo no alto da tela (pouco tempo sobrando). */
@Composable
private fun AvisoTempo(frase: String, modifier: Modifier = Modifier) {
    Row(
        modifier.padding(top = 28.dp).clip(CircleShape).background(Color(0xD9121A33)).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icone(Icones.Lua, Cores.Vagalume, 20.dp)
        Spacer(Modifier.width(10.dp))
        BasicText(frase, style = texto(17.sp, FontWeight.Black))
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun PlayerArquivo(url: String, inicioMs: Long, estado: EstadoPlayer, aoPronto: (Controle) -> Unit) {
    val context = LocalContext.current
    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            // Arquivo com vários áudios: começa no português.
            trackSelectionParameters = trackSelectionParameters.buildUpon().setPreferredAudioLanguages("pt", "pt-BR", "pt-PT").build()
            setMediaItem(MediaItem.fromUri(url), inicioMs)
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        val ouvinte = object : Player.Listener {
            override fun onPlaybackStateChanged(s: Int) {
                estado.carregando = s == Player.STATE_BUFFERING || s == Player.STATE_IDLE
                if (s == Player.STATE_READY) { estado.problema = Problema.NENHUM; estado.duracaoMs = player.duration.coerceAtLeast(0) }
                if (s == Player.STATE_ENDED) estado.terminou = true
            }
            override fun onIsPlayingChanged(tocando: Boolean) { estado.tocando = tocando; if (tocando) estado.comecou = true }
            override fun onTracksChanged(tracks: Tracks) {
                val grupos = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                estado.audios = grupos.mapIndexed { i, g -> nomeIdioma(g.getTrackFormat(0).language, i) }
                estado.audioAtual = grupos.indexOfFirst { it.isSelected }.coerceAtLeast(0)
            }
            override fun onPlayerError(error: PlaybackException) {
                estado.problema = when (error.errorCode) {
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                    PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
                    PlaybackException.ERROR_CODE_TIMEOUT -> Problema.REDE
                    else -> if (error.errorCode in 2000..2999) Problema.REDE else Problema.INDISPONIVEL
                }
            }
        }
        player.addListener(ouvinte)
        aoPronto(object : Controle {
            override fun play() = player.play()
            override fun pause() = player.pause()
            override fun irPara(ms: Long) = player.seekTo(ms)
            override fun recomecar() { player.seekTo(0); player.play() }
            override fun tentarDeNovo() { player.prepare(); player.play() }
            override fun escolherAudio(i: Int) {
                val g = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }.getOrNull(i) ?: return
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, 0)).build()
            }
        })
        onDispose { player.removeListener(ouvinte); player.release() }
    }
    LaunchedEffect(player) {
        while (true) {
            estado.posicaoMs = player.currentPosition
            if (player.duration > 0) estado.duracaoMs = player.duration
            delay(500)
        }
    }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                this.player = player
                keepScreenOn = true
                isFocusable = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setShutterBackgroundColor(AndroidColor.BLACK)
            }
        },
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun PlayerYoutube(id: String, inicioMs: Long, estado: EstadoPlayer, legendaLigada: () -> Boolean, aoPronto: (Controle) -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    AndroidView(
        factory = { ctx ->
            YouTubePlayerView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                enableAutomaticInitialization = false
                keepScreenOn = true
                // A WebView nunca recebe o foco: quem manda é o controle remoto do app.
                isFocusable = false
                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                lifecycle.addObserver(this)
                val vista = this
                val opcoes = comIdiomaPortugues(
                    IFramePlayerOptions.Builder(ctx)
                        .controls(0).rel(0).ivLoadPolicy(3).ccLoadPolicy(0).fullscreen(0).autoplay(1).langPref("pt")
                        .build(),
                )
                fun js(codigo: String) { acharWebView(vista)?.evaluateJavascript("try{$codigo}catch(e){}", null) }
                // Antes de abrir o YouTube: pede o formato que o Stick decodifica no chip (H.264, até 30 quadros).
                acharWebView(vista)?.let { app.vagalume.sistema.FormatoLeve.aplicar(it) }
                initialize(object : AbstractYouTubePlayerListener() {
                    override fun onReady(youTubePlayer: YouTubePlayer) {
                        youTubePlayer.loadVideo(id, inicioMs / 1000f)
                        aoPronto(object : Controle {
                            override fun play() = youTubePlayer.play()
                            override fun pause() = youTubePlayer.pause()
                            override fun irPara(ms: Long) = youTubePlayer.seekTo(ms / 1000f)
                            override fun recomecar() { youTubePlayer.seekTo(0f); youTubePlayer.play() }
                            override fun tentarDeNovo() { youTubePlayer.loadVideo(id, estado.posicaoMs / 1000f) }
                            override fun legenda(ligar: Boolean) = js(if (ligar) "player.loadModule('captions')" else "player.unloadModule('captions')")
                        })
                    }
                    override fun onStateChange(youTubePlayer: YouTubePlayer, state: PlayerConstants.PlayerState) {
                        estado.tocando = state == PlayerConstants.PlayerState.PLAYING
                        if (estado.tocando) estado.comecou = true
                        estado.carregando = state == PlayerConstants.PlayerState.BUFFERING || state == PlayerConstants.PlayerState.UNSTARTED
                        if (state == PlayerConstants.PlayerState.PLAYING) {
                            estado.problema = Problema.NENHUM
                            // Alguns vídeos ligam a legenda sozinhos: começa sempre desligada (↑/↓ liga).
                            if (!legendaLigada()) js("player.unloadModule('captions')")
                        }
                        if (state == PlayerConstants.PlayerState.ENDED) estado.terminou = true
                    }
                    // O YouTube avisa a posição 10 vezes por segundo: só atualiza a tela a cada meio segundo.
                    override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) {
                        val ms = (second * 1000).toLong()
                        if (kotlin.math.abs(ms - estado.posicaoMs) >= 500) estado.posicaoMs = ms
                    }
                    override fun onVideoDuration(youTubePlayer: YouTubePlayer, duration: Float) { estado.duracaoMs = (duration * 1000).toLong() }
                    override fun onError(youTubePlayer: YouTubePlayer, error: PlayerConstants.PlayerError) {
                        estado.problema = when (error) {
                            PlayerConstants.PlayerError.HTML_5_PLAYER, PlayerConstants.PlayerError.UNKNOWN -> Problema.REDE
                            else -> Problema.INDISPONIVEL
                        }
                    }
                }, true, opcoes)
            }
        },
        onRelease = { lifecycle.removeObserver(it); it.release() },
        modifier = Modifier.fillMaxSize(),
    )
}

/**
 * Diz ao YouTube que a TV é em português (`hl`, parâmetro oficial do player). Com o navegador da TV também
 * em português (`VagalumeApp`), vídeo com dublagem em português começa nela. A biblioteca não tem
 * esse ajuste, então ele vai direto na lista de parâmetros; se um dia mudar, o vídeo toca igual.
 */
fun comIdiomaPortugues(o: IFramePlayerOptions): IFramePlayerOptions {
    runCatching {
        val campo = IFramePlayerOptions::class.java.getDeclaredField("playerOptions").apply { isAccessible = true }
        (campo.get(o) as org.json.JSONObject).put("hl", "pt-BR")
    }
    return o
}

private fun acharWebView(v: android.view.View): android.webkit.WebView? = when (v) {
    is android.webkit.WebView -> v
    is ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { acharWebView(v.getChildAt(it)) }
    else -> null
}

@Composable
internal fun Controles(titulo: String, estado: EstadoPlayer, aviso: String?, opcoes: List<String>, opcao: Int) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(120.dp).background(Brush.verticalGradient(listOf(Color(0xB0000000), Color.Transparent))))
        Box(Modifier.fillMaxWidth().height(150.dp).align(Alignment.BottomStart).background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xC0000000)))))
        BasicText(titulo, style = texto(24.sp, FontWeight.Black), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.offset(48.dp, 30.dp).width(700.dp))

        if (!estado.tocando && !estado.carregando) {
            Box(Modifier.align(Alignment.Center).size(96.dp).brilho(true, CircleShape).clip(CircleShape).background(Cores.Vagalume), contentAlignment = Alignment.Center) {
                Icone(Icones.Play, Cores.TextoEscuro, 42.dp, Modifier.offset(x = 3.dp))
            }
        }
        // Pausado: botões de legenda e áudio embaixo do ▶ (↓ chega neles, OK troca).
        if (opcoes.isNotEmpty()) {
            Column(Modifier.align(Alignment.Center).offset(y = 104.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    opcoes.forEachIndexed { i, rotulo ->
                        val sel = i == opcao
                        Box(
                            Modifier.brilho(sel, CircleShape).clip(CircleShape)
                                .background(if (sel) Cores.Vagalume else Color(0x99000000))
                                .then(if (sel) Modifier.border(3.dp, Color.White, CircleShape) else Modifier)
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                        ) { BasicText(rotulo, style = texto(16.sp, FontWeight.Black, if (sel) Cores.TextoEscuro else Cores.Texto)) }
                    }
                }
                if (opcao < 0) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icone(Icones.Play, Cores.TextoSuave, 11.dp, Modifier.graphicsLayer { rotationZ = 90f })
                        Spacer(Modifier.width(6.dp))
                        BasicText("para escolher", style = texto(13.sp, FontWeight.Bold, Cores.TextoSuave))
                    }
                }
            }
        }
        if (aviso != null && aviso.length > 3) {
            Box(Modifier.align(Alignment.Center).clip(CircleShape).background(Color(0xB3000000)).padding(horizontal = 26.dp, vertical = 14.dp)) {
                BasicText(aviso, style = texto(22.sp, FontWeight.Black))
            }
        } else if (aviso != null) {
            Box(
                Modifier.align(if (aviso.startsWith("+")) Alignment.CenterEnd else Alignment.CenterStart).padding(horizontal = 120.dp)
                    .size(84.dp).clip(CircleShape).background(Color(0x99000000)),
                contentAlignment = Alignment.Center,
            ) { BasicText(aviso, style = texto(26.sp, FontWeight.Black)) }
        }

        Column(Modifier.align(Alignment.BottomStart).padding(start = 48.dp, end = 48.dp, bottom = 34.dp)) {
            val dur = estado.duracaoMs
            val fracao = if (dur > 0) (estado.posicaoMs.toFloat() / dur).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color(0x40FFFFFF))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(fracao).background(Cores.Vagalume))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                BasicText(tempo(estado.posicaoMs), style = texto(14.sp, FontWeight.Bold, Cores.TextoSuave))
                BasicText(if (dur > 0) tempo(dur) else "", style = texto(14.sp, FontWeight.Bold, Cores.TextoSuave))
            }
        }
    }
}

private fun tempo(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    val h = s / 3600; val m = (s % 3600) / 60; val ss = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, ss) else "%d:%02d".format(m, ss)
}

/** Anel girando, calmo, enquanto o vídeo carrega. */
@Composable
fun Carregando(modifier: Modifier = Modifier) {
    val giro = rememberInfiniteTransition(label = "giro")
    val angulo by giro.animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "angulo")
    Canvas(modifier.size(56.dp).graphicsLayer { rotationZ = angulo }) {
        drawArc(Cores.Vagalume, 0f, 260f, false, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
internal fun Aviso(icone: androidx.compose.ui.graphics.vector.ImageVector, frase: String) {
    Box(Modifier.fillMaxSize().background(FundoNoite), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(120.dp).brilho(true, CircleShape).clip(CircleShape).background(Cores.NavyEscuro), contentAlignment = Alignment.Center) {
                Icone(icone, Cores.Vagalume, 60.dp)
            }
            Spacer(Modifier.height(26.dp))
            BasicText(frase, style = texto(20.sp, FontWeight.Black, Cores.TextoSuave))
        }
    }
}

/** Fim do vídeo: "ver de novo" + até 3 sugestões. Nada começa sozinho. */
@Composable
internal fun TelaFim(video: Video, sugestoes: List<Video>, sel: Int, contagem: Int = -1) {
    FalarAoParar(if (sel == 0) "Ver de novo" else sugestoes.getOrNull(sel - 1)?.titulo)
    Box(Modifier.fillMaxSize().background(Color(0xE6070B16))) {
        Box(Modifier.fillMaxSize().background(FundoNoite.let { Brush.verticalGradient(listOf(Color(0x80070B16), Cores.Fundo)) }))
        Row(
            Modifier.align(Alignment.Center).padding(horizontal = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(26.dp),
        ) {
            val deNovo = sel == 0
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(118.dp).graphicsLayer { val e = if (deNovo) 1.08f else 1f; scaleX = e; scaleY = e }
                        .brilho(deNovo, CircleShape).clip(CircleShape)
                        .background(if (deNovo) Cores.Vagalume else Cores.Vidro)
                        .then(if (deNovo) Modifier.border(3.dp, Color.White, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) { Icone(Icones.DeNovo, if (deNovo) Cores.TextoEscuro else Cores.Texto, 56.dp) }
                Spacer(Modifier.height(12.dp))
                BasicText("Ver de novo", style = texto(14.sp, FontWeight.Black, if (deNovo) Cores.Texto else Cores.TextoSuave))
            }
            sugestoes.forEachIndexed { i, s ->
                Column {
                    // Em cima do próximo: um anel que vai se fechando (dá para entender sem ler).
                    Row(Modifier.height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (i == 0 && contagem >= 0) {
                            val alvo = 1f - contagem.toFloat() / CONTAGEM_SEG
                            val progresso by androidx.compose.animation.core.animateFloatAsState(alvo, tween(1_000, easing = LinearEasing), label = "contagem")
                            Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                                Canvas(Modifier.fillMaxSize()) {
                                    drawArc(Color(0x40FFFFFF), 0f, 360f, false, style = Stroke(4.dp.toPx()))
                                    drawArc(Cores.Vagalume, -90f, 360f * progresso, false, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                                }
                                Icone(Icones.Play, Cores.Vagalume, 10.dp, Modifier.offset(x = 1.dp))
                            }
                            Spacer(Modifier.width(9.dp))
                            BasicText("Próximo em $contagem", style = texto(15.sp, FontWeight.Black, Cores.Vagalume))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Capa(s.capa, s.titulo, sel == i + 1, 200.dp)
                    Spacer(Modifier.height(40.dp))
                }
            }
        }
    }
}
