package app.vagalume.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vagalume.dados.Perfil
import app.vagalume.dados.Repositorio
import app.vagalume.dados.Serie
import app.vagalume.dados.Video

/** Episódios em capas grandes, já parado no próximo a assistir. */
@Composable
fun TelaSerie(repo: Repositorio, perfil: Perfil, serie: Serie, aoAssistir: (Video) -> Unit) {
    val versao = repo.versao
    val episodios = remember(versao, serie.id) { repo.catalogo.episodios(serie.id).filter { v -> v.perfis.isEmpty() || perfil.id in v.perfis } }
    val proximo = remember(versao, serie.id) { repo.proximoEpisodio(perfil.id, episodios) }
    var indice by remember { mutableIntStateOf(proximo) }
    val comecou = remember(versao, serie.id) { episodios.any { repo.progresso(perfil.id, it.id) != null } }
    val lista = remember { LazyListState(firstVisibleItemIndex = (indice - 2).coerceAtLeast(0)) }
    LaunchedEffect(indice) {
        val primeiro = lista.firstVisibleItemIndex
        if (indice < primeiro) lista.animateScrollToItem(indice) else if (indice > primeiro + 2) lista.animateScrollToItem(indice - 2)
    }

    FalarAoParar(episodios.getOrNull(indice)?.titulo)

    Box(
        Modifier.fillMaxSize().background(Cores.Fundo).controleRemoto { t ->
            when (t) {
                Tecla.ESQUERDA -> if (indice > 0) indice--
                Tecla.DIREITA -> if (indice < episodios.lastIndex) indice++
                Tecla.OK, Tecla.PLAY_PAUSE -> episodios.getOrNull(indice)?.let(aoAssistir)
                else -> {}
            }
            true
        },
    ) {
        Box(Modifier.fillMaxWidth().height(340.dp)) {
            Imagem(serie.fundo, Modifier.fillMaxSize(), grande = true)
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color(0xF2070B16), 0.45f to Color(0x99070B16), 0.75f to Color(0x00070B16))))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color(0x00070B16), 1f to Cores.Fundo)))
        }
        Logo(Modifier.offset(48.dp, 20.dp))
        Column(Modifier.offset(48.dp, 120.dp)) {
            BasicText("Série", style = texto(13.sp, FontWeight.Black, Cores.Vagalume))
            Spacer(Modifier.height(4.dp))
            BasicText(serie.titulo, style = TituloGrande)
            Spacer(Modifier.height(4.dp))
            BasicText(
                if (episodios.size == 1) "1 episódio" else "${episodios.size} episódios",
                style = texto(13.sp, FontWeight.Bold, Cores.TextoSuave),
            )
            // O episódio escolhido agora, em letra grande (o pai lê; a criança vê a capa).
            episodios.getOrNull(indice)?.let { v ->
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (indice == proximo && comecou) {
                        BasicText(
                            "Próximo", style = texto(11.sp, FontWeight.Black, Cores.TextoEscuro),
                            modifier = Modifier.clip(CircleShape).background(Cores.Vagalume).padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                        Spacer(Modifier.width(9.dp))
                    }
                    BasicText(
                        v.episodio.let { n -> if (n == null || n == indice + 1) "Episódio ${indice + 1} de ${episodios.size}" else "Episódio $n · ${indice + 1} de ${episodios.size}" },
                        style = texto(14.sp, FontWeight.Black, Cores.Vagalume),
                    )
                }
                Spacer(Modifier.height(3.dp))
                BasicText(v.titulo, style = texto(20.sp, FontWeight.Black), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(560.dp))
            }
        }
        LazyRow(
            state = lista,
            userScrollEnabled = false,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
            modifier = Modifier.offset(40.dp, 318.dp).width(880.dp),
        ) {
            itemsIndexed(episodios, key = { _, v -> v.id }) { i, v ->
                val p = repo.progresso(perfil.id, v.id)
                Capa(
                    imagem = v.capa, nome = v.titulo, selecionada = i == indice, largura = 270.dp,
                    progresso = p?.fracao?.takeIf { it > 0.02f }, selo = v.episodio?.let { "Ep. $it" },
                )
            }
        }
    }
}
