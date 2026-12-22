package app.vagalume.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.vagalume.dados.ItemSerie
import app.vagalume.dados.ItemVideo
import app.vagalume.dados.Repositorio
import kotlinx.coroutines.delay

sealed interface Tela {
    data object Abertura : Tela
    data object Perfis : Tela
    data object Inicio : Tela
    data class Serie(val id: String) : Tela
    /** Seção do menu lateral (Séries, Filmes, Favoritos). */
    data class Grade(val secao: String) : Tela
    data class Player(val videoId: String) : Tela
    data object Painel : Tela
    /** Hora de brincar: no fim de um desenho, ou teste pedido pelo painel. */
    data class Brincar(val teste: Boolean) : Tela
}

@Composable
fun AppVagalume(
    repo: Repositorio,
    aoSair: () -> Unit,
    telaInicial: Tela = Tela.Abertura,
    infoPainel: () -> InfoPainel = { InfoPainel(null, "", "", null) },
    falador: app.vagalume.sistema.Falador? = null,
    pinTv: PinDaTv? = null,
) {
    val versao = repo.versao // o painel mudou algo: redesenha
    val pilha = remember { mutableStateListOf(telaInicial) }
    var perfilId by remember { mutableStateOf(repo.perfisAtivos.singleOrNull()?.id ?: repo.perfisAtivos.firstOrNull()?.id) }
    val estadoInicio = remember { EstadoInicio() }
    val indicesGrade = remember { androidx.compose.runtime.mutableStateMapOf<String, Int>() }
    val perfil = repo.catalogo.perfis.firstOrNull { it.id == perfilId } ?: repo.catalogo.perfis.first()

    fun ir(t: Tela) { pilha.add(t) }
    fun voltar() { if (pilha.size > 1) pilha.removeAt(pilha.lastIndex) else aoSair() }
    fun recomecarCom(t: Tela) { pilha.clear(); pilha.add(t) }

    BackHandler { voltar() }

    val atual = pilha.last()

    // Tempo de tela: confere de novo a cada 15 s fora do vídeo (o horário pode acabar com a criança no menu).
    // Durante o vídeo quem confere é o player, sem redesenhar o app.
    var tique by remember { mutableIntStateOf(0) }
    val noVideo = atual is Tela.Player
    LaunchedEffect(noVideo) { if (!noVideo) while (true) { delay(15_000); tique++ } }
    val situacao = remember(perfil, versao, tique, atual) { repo.situacao(perfil) }
    val bloqueado = !situacao.livre && (atual == Tela.Inicio || atual is Tela.Serie || atual is Tela.Grade)
    // Pausa da Hora de brincar em andamento (app reaberto no meio dela): o pote continua.
    val pausa = remember(perfil, versao, tique, atual) { repo.pausaRestanteMs(perfil) }
    val emPausa = pausa != null && (atual == Tela.Inicio || atual is Tela.Serie || atual is Tela.Grade || atual is Tela.Player)
    // O pai pediu pelo painel para ver a Hora de brincar na TV.
    val teste = repo.testeBrincar
    LaunchedEffect(teste) { if (teste > 0 && pilha.last() !is Tela.Brincar && pilha.last() != Tela.Abertura) ir(Tela.Brincar(teste = true)) }
    val abrirPainel: (() -> Unit)? = when (atual) {
        is Tela.Player, Tela.Painel, Tela.Abertura, is Tela.Brincar -> null
        else -> { { ir(Tela.Painel) } }
    }

    // Começou um vídeo: a voz para na hora.
    LaunchedEffect(atual) { if (atual is Tela.Player) falador?.parar() }

    CompositionLocalProvider(LocalAbrirPainel provides abrirPainel, LocalNomeApp provides (repo.catalogo.nome ?: "vagalume"),
        LocalFalador provides falador?.takeIf { repo.catalogo.falar }) {
    Box(Modifier.fillMaxSize().background(Cores.Fundo)) {
        if (emPausa) TelaBrincar(repo, perfil, teste = false, comVideo = false, pinTv = pinTv, aoTerminar = { cumpriu -> repo.terminarPausa(perfil, cumpriu) })
        else if (bloqueado) TelaDescanso(situacao.bloqueio, pinTv, aoLiberar = { m -> repo.darMaisTempo(perfil.id, m) }, abrirQr = { ir(Tela.Painel) })
        else when (atual) {
            Tela.Abertura -> TelaAbertura {
                val ativos = repo.perfisAtivos
                if (ativos.size <= 1) recomecarCom(Tela.Inicio) else recomecarCom(Tela.Perfis)
            }
            Tela.Perfis -> TelaPerfis(repo.perfisAtivos, repo.perfisAtivos.indexOfFirst { it.id == perfilId }.coerceAtLeast(0)) { p ->
                if (p.id != perfilId) estadoInicio.limpar()
                perfilId = p.id
                ir(Tela.Inicio)
            }
            Tela.Inicio -> TelaInicio(repo, perfil, estadoInicio, restanteSeg = situacao.restanteSeg, aoAbrir = { item ->
                when (item) {
                    is ItemSerie -> ir(Tela.Serie(item.serie.id))
                    is ItemVideo -> ir(Tela.Player(item.video.id))
                }
            }, aoVazio = { TelaPainel(infoPainel, aoVoltar = null) }, aoSecao = { ir(Tela.Grade(it)) },
                aoPerfis = if (repo.perfisAtivos.size > 1) ({ recomecarCom(Tela.Perfis) }) else null)
            is Tela.Grade -> TelaGrade(repo, perfil, atual.secao, indicesGrade, aoAbrir = { item ->
                when (item) {
                    is ItemSerie -> ir(Tela.Serie(item.serie.id))
                    is ItemVideo -> ir(Tela.Player(item.video.id))
                }
            }, aoVoltar = { voltar() })
            is Tela.Brincar -> TelaBrincar(repo, perfil, teste = atual.teste, comVideo = true, pinTv = pinTv, aoTerminar = { cumpriu ->
                if (!atual.teste) repo.terminarPausa(perfil, cumpriu)
                voltar()
            })
            Tela.Painel -> {
                // Chegou vídeo novo pelo celular: a TV sai do QR sozinha e mostra o Início.
                val versaoAoAbrir = remember { versao }
                LaunchedEffect(versao) { if (versao != versaoAoAbrir) voltar() }
                TelaPainel(infoPainel, aoVoltar = { voltar() })
            }
            is Tela.Serie -> {
                val serie = repo.catalogo.serie(atual.id)
                // O pai apagou pelo painel: volta (fora do desenho da tela, sem risco de piscar).
                if (serie == null) LaunchedEffect(atual) { voltar() } else TelaSerie(repo, perfil, serie) { v -> ir(Tela.Player(v.id)) }
            }
            is Tela.Player -> {
                val video = repo.catalogo.video(atual.videoId)
                if (video == null) LaunchedEffect(atual) { voltar() } else key(video.id) {
                    TelaPlayer(repo, perfil, video, pinTv = pinTv, aoSair = { voltar() }, aoAbrirOutro = { outro ->
                        pilha[pilha.lastIndex] = Tela.Player(outro.id)
                    }, aoBrincar = {
                        // Fim de um desenho depois de muito tempo seguido: hora de brincar.
                        repo.comecarPausa(perfil)
                        pilha[pilha.lastIndex] = Tela.Brincar(teste = false)
                    })
                }
            }
        }
    }
    }
}
