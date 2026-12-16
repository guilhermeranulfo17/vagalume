package app.vagalume.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Abertura curta (1,3 s): a marca acende como um vagalume. */
@Composable
fun TelaAbertura(aoTerminar: () -> Unit) {
    val alfa = remember { Animatable(0f) }
    val escala = remember { Animatable(0.92f) }
    LaunchedEffect(Unit) {
        launch { alfa.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
        launch { escala.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        delay(1300)
        aoTerminar()
    }
    Box(Modifier.fillMaxSize().background(FundoNoite), contentAlignment = Alignment.Center) {
        Logo(
            tamanho = 64f,
            modifier = Modifier.graphicsLayer { alpha = alfa.value; scaleX = escala.value; scaleY = escala.value },
        )
    }
}
