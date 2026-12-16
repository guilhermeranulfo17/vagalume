package app.vagalume.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.vagalume.dados.ItemSerie
import app.vagalume.dados.ItemVideo
import app.vagalume.dados.Repositorio

sealed interface Tela {
    data object Abertura : Tela
    data object Perfis : Tela
    data object Inicio : Tela
    data class Serie(val id: String) : Tela
    data class Player(val videoId: String) : Tela
}

@Composable
fun AppVagalume(repo: Repositorio, aoSair: () -> Unit, telaInicial: Tela = Tela.Abertura) {
    val pilha = remember { mutableStateListOf(telaInicial) }
    var perfilId by remember { mutableStateOf(repo.perfisAtivos.singleOrNull()?.id ?: repo.perfisAtivos.firstOrNull()?.id) }
    val estadoInicio = remember { EstadoInicio() }
    val perfil = repo.catalogo.perfis.firstOrNull { it.id == perfilId } ?: repo.catalogo.perfis.first()

    fun ir(t: Tela) { pilha.add(t) }
    fun voltar() { if (pilha.size > 1) pilha.removeAt(pilha.lastIndex) else aoSair() }
    fun recomecarCom(t: Tela) { pilha.clear(); pilha.add(t) }

    BackHandler { voltar() }

    Box(Modifier.fillMaxSize().background(Cores.Fundo)) {
        when (val atual = pilha.last()) {
            Tela.Abertura -> TelaAbertura {
                val ativos = repo.perfisAtivos
                if (ativos.size <= 1) recomecarCom(Tela.Inicio) else recomecarCom(Tela.Perfis)
            }
            Tela.Perfis -> TelaPerfis(repo.perfisAtivos, repo.perfisAtivos.indexOfFirst { it.id == perfilId }.coerceAtLeast(0)) { p ->
                if (p.id != perfilId) estadoInicio.limpar()
                perfilId = p.id
                ir(Tela.Inicio)
            }
            Tela.Inicio -> TelaInicio(repo, perfil, estadoInicio, aoAbrir = { item ->
                when (item) {
                    is ItemSerie -> ir(Tela.Serie(item.serie.id))
                    is ItemVideo -> ir(Tela.Player(item.video.id))
                }
            })
            is Tela.Serie -> {
                val serie = repo.catalogo.serie(atual.id)
                if (serie == null) voltar() else TelaSerie(repo, perfil, serie) { v -> ir(Tela.Player(v.id)) }
            }
            is Tela.Player -> {
                val video = repo.catalogo.video(atual.videoId)
                if (video == null) voltar() else key(video.id) {
                    TelaPlayer(repo, perfil, video, aoSair = { voltar() }, aoAbrirOutro = { outro ->
                        pilha[pilha.lastIndex] = Tela.Player(outro.id)
                    })
                }
            }
        }
    }
}
