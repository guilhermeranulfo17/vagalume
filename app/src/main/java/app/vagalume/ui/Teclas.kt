package app.vagalume.ui

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import kotlinx.coroutines.delay

enum class Tecla { CIMA, BAIXO, ESQUERDA, DIREITA, OK, PLAY_PAUSE, VOLTAR_10, AVANCAR_10, MENU }

/** Botão ☰ do controle abre o painel dos pais (onde fizer sentido). Nulo = ignora. */
val LocalAbrirPainel = staticCompositionLocalOf<(() -> Unit)?> { null }

fun traduzir(key: Key): Tecla? = when (key) {
    Key.DirectionUp -> Tecla.CIMA
    Key.DirectionDown -> Tecla.BAIXO
    Key.DirectionLeft -> Tecla.ESQUERDA
    Key.DirectionRight -> Tecla.DIREITA
    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> Tecla.OK
    Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause, Key.Spacebar -> Tecla.PLAY_PAUSE
    Key.MediaRewind -> Tecla.VOLTAR_10
    Key.MediaFastForward -> Tecla.AVANCAR_10
    Key.Menu -> Tecla.MENU
    else -> null
}

/**
 * Cada tela tem UM único ponto de foco, e o "item selecionado" é só um estado desenhado.
 * Assim o foco nunca some nem trava: se por algum motivo ele sair, é pedido de volta na hora.
 */
@Composable
fun Modifier.controleRemoto(aoApertar: (Tecla) -> Boolean): Modifier {
    val foco = remember { FocusRequester() }
    val abrirPainel = LocalAbrirPainel.current
    LaunchedEffect(Unit) {
        // A primeira tentativa pode acontecer antes da tela estar pronta.
        repeat(5) { runCatching { foco.requestFocus() }; delay(60) }
    }
    return this
        .focusRequester(foco)
        .onFocusChanged { estado -> if (!estado.hasFocus) runCatching { foco.requestFocus() } }
        .onKeyEvent { evento ->
            if (evento.type != KeyEventType.KeyDown) return@onKeyEvent false
            val tecla = traduzir(evento.key) ?: return@onKeyEvent false
            if (tecla == Tecla.MENU && abrirPainel != null) { abrirPainel(); return@onKeyEvent true }
            aoApertar(tecla)
        }
        .focusable()
}
