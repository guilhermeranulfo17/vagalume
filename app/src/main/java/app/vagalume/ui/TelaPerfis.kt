package app.vagalume.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vagalume.dados.Perfil

/** "Quem vai assistir?" — fotos grandes, nome só de apoio. */
@Composable
fun TelaPerfis(perfis: List<Perfil>, inicial: Int = 0, aoEscolher: (Perfil) -> Unit) {
    var sel by remember { mutableIntStateOf(inicial.coerceIn(0, (perfis.size - 1).coerceAtLeast(0))) }
    FalarAoParar(perfis.getOrNull(sel)?.nome)

    Box(
        Modifier.fillMaxSize().background(FundoNoite).controleRemoto { t ->
            when (t) {
                Tecla.ESQUERDA -> { if (sel > 0) sel--; true }
                Tecla.DIREITA -> { if (sel < perfis.lastIndex) sel++; true }
                Tecla.OK, Tecla.PLAY_PAUSE -> { perfis.getOrNull(sel)?.let(aoEscolher); true }
                else -> true
            }
        },
    ) {
        Logo(Modifier.padding(start = 48.dp, top = 22.dp))
        Column(Modifier.fillMaxSize().padding(top = 96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText("Quem vai assistir?", style = texto(26.sp, FontWeight.Black))
            Spacer(Modifier.height(48.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(64.dp)) {
                perfis.forEachIndexed { i, p ->
                    val ativo = i == sel
                    val escala by animateFloatAsState(if (ativo) 1.08f else 1f, tween(120), label = "perfil")
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.graphicsLayer { scaleX = escala; scaleY = escala; alpha = if (ativo) 1f else 0.55f },
                    ) {
                        FotoPerfil(p.foto, 150.dp, selecionada = ativo)
                        Spacer(Modifier.height(18.dp))
                        BasicText(p.nome, style = texto(18.sp, FontWeight.Black, if (ativo) Cores.Texto else Cores.TextoSuave))
                    }
                }
            }
        }
    }
}
