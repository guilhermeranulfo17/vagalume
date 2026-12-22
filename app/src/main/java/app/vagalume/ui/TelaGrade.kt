package app.vagalume.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vagalume.dados.Item
import app.vagalume.dados.ItemSerie
import app.vagalume.dados.ItemVideo
import app.vagalume.dados.Perfil
import app.vagalume.dados.Repositorio
import app.vagalume.dados.Secao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val COLUNAS = 4
private const val LINHAS_VISIVEIS = 3 // a terceira aparece pela metade, cortada pela borda
private val LARGURA = 180.dp

/**
 * Uma seção do menu lateral (Séries, Filmes, Favoritos) em grade de 4 colunas, 3 linhas por vez.
 * Só desenha o que está na tela (sem lista preguiçosa: é pouco e fica leve no Stick).
 * [indices] guarda a capa focada de cada seção, para voltar ao mesmo lugar depois do vídeo.
 */
@Composable
fun TelaGrade(
    repo: Repositorio,
    perfil: Perfil,
    secaoId: String,
    indices: SnapshotStateMap<String, Int>,
    aoAbrir: (Item) -> Unit,
    aoVoltar: () -> Unit,
) {
    val versao = repo.versao
    val secao by produceState<Secao?>(null, versao, perfil.id, secaoId) {
        value = withContext(Dispatchers.Default) { repo.secao(perfil.id, secaoId) }
    }
    BackHandler { aoVoltar() }
    val s = secao
    if (s == null) {
        Box(Modifier.fillMaxSize().background(Cores.Fundo))
        return
    }
    if (s.itens.isEmpty()) { LaunchedEffect(Unit) { aoVoltar() }; return }
    val i = (indices[secaoId] ?: 0).coerceIn(0, s.itens.lastIndex)
    val linha = i / COLUNAS
    val totalLinhas = (s.itens.size + COLUNAS - 1) / COLUNAS
    // A linha em foco fica sempre na primeira ou segunda posição: a grade anda junto.
    val primeira = (linha - 1).coerceIn(0, (totalLinhas - 2).coerceAtLeast(0))

    fun ir(novo: Int) { indices[secaoId] = novo.coerceIn(0, s.itens.lastIndex) }
    val raiz = Modifier.fillMaxSize().background(Cores.Fundo).controleRemoto { t ->
        when (t) {
            Tecla.ESQUERDA -> if (i % COLUNAS == 0) aoVoltar() else ir(i - 1)
            Tecla.DIREITA -> if (i % COLUNAS < COLUNAS - 1) ir(i + 1)
            Tecla.CIMA -> if (linha > 0) ir(i - COLUNAS)
            Tecla.BAIXO -> if (linha < totalLinhas - 1) ir(i + COLUNAS)
            Tecla.OK, Tecla.PLAY_PAUSE -> aoAbrir(s.itens[i])
            else -> {}
        }
        true
    }
    FalarAoParar(s.itens[i].titulo)

    val foco = s.itens[i]
    Box(raiz) {
        Arte(foco)
        Logo(Modifier.offset(96.dp, 22.dp), tamanho = 20f)
        Column(Modifier.offset(96.dp, 64.dp).width(460.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icone(Icones.porNome(s.icone), Cores.Vagalume, 15.dp)
                Spacer(Modifier.width(7.dp))
                BasicText(s.titulo.uppercase(), style = texto(12.sp, FontWeight.Black, Cores.Vagalume).copy(letterSpacing = 2.sp))
                Spacer(Modifier.width(10.dp))
                BasicText(contagem(s), style = texto(12.sp, FontWeight.Bold, Cores.TextoSuave))
            }
            Spacer(Modifier.height(8.dp))
            BasicText(foco.titulo, style = TituloGrande.copy(fontSize = 34.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            BasicText(meta(repo, perfil, foco), style = texto(14.sp, FontWeight.Bold, Cores.TextoSuave))
        }
        Column(Modifier.offset(88.dp, 176.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (l in primeira until minOf(totalLinhas, primeira + LINHAS_VISIVEIS)) {
                Row(Modifier.padding(start = 8.dp, top = 10.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    for (c in 0 until COLUNAS) {
                        val k = l * COLUNAS + c
                        val it = s.itens.getOrNull(k) ?: break
                        Capa(
                            imagem = it.capa, nome = it.titulo, selecionada = k == i, largura = LARGURA,
                            progresso = (it as? ItemVideo)?.progresso,
                        )
                    }
                }
            }
        }
    }
}

private fun contagem(s: Secao): String {
    val n = s.itens.size
    return when (s.id) {
        Repositorio.SECAO_SERIES -> if (n == 1) "1 série" else "$n séries"
        Repositorio.SECAO_FILMES -> if (n == 1) "1 filme" else "$n filmes"
        else -> if (n == 1) "1 vídeo" else "$n vídeos"
    }
}

private fun meta(repo: Repositorio, perfil: Perfil, item: Item): String = when (item) {
    is ItemSerie -> "${item.episodios.size} " + if (item.episodios.size == 1) "episódio" else "episódios"
    is ItemVideo -> repo.duracaoMin(perfil.id, item).takeIf { it > 0 }?.let { "$it min" } ?: "Vídeo"
}
