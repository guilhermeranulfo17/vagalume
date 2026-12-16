package app.vagalume.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Ícones próprios, desenhados em grade 24x24. */
object Icones {
    private class Traco(val d: String, val contorno: Boolean = false)

    private fun criar(nome: String, vararg tracos: Traco): ImageVector =
        ImageVector.Builder(nome, 24.dp, 24.dp, 24f, 24f).apply {
            for (t in tracos) {
                if (t.contorno) {
                    addPath(
                        pathData = addPathNodes(t.d), fill = null, stroke = SolidColor(Color.White),
                        strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
                    )
                } else {
                    addPath(pathData = addPathNodes(t.d), fill = SolidColor(Color.White))
                }
            }
        }.build()

    private const val CORACAO = "M12 21s-7.5-4.6-9.5-9.2C1 8.3 3.2 4.5 7 4.5c2.1 0 3.6 1.1 5 2.8 1.4-1.7 2.9-2.8 5-2.8 3.8 0 6 3.8 4.5 7.3C19.5 16.4 12 21 12 21z"

    val Play = criar("play", Traco("M6 3.5v17l14-8.5z"))
    val Pausa = criar("pausa", Traco("M6 4h4v16H6zM14 4h4v16h-4z"))
    val Continuar = criar("continuar", Traco("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", true), Traco("M10 8.5v7l6-3.5z"))
    val Coracao = criar("coracao", Traco(CORACAO))
    val CoracaoVazio = criar("coracao-vazio", Traco(CORACAO, true))
    val Estrela = criar("estrela", Traco("M12 2l2.6 6.6L21 11l-6.4 2.4L12 20l-2.6-6.6L3 11l6.4-2.4z"))
    val Pata = criar(
        "pata",
        Traco("M3.8 9a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0"),
        Traco("M7.8 5a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0"),
        Traco("M11.8 5a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0"),
        Traco("M15.8 9a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0"),
        Traco("M12 10.5c3 0 6 4 6 6.5 0 2-1.6 3-3 3-1.2 0-2-.6-3-.6s-1.8.6-3 .6c-1.4 0-3-1-3-3 0-2.5 3-6.5 6-6.5z"),
    )
    val Livro = criar(
        "livro",
        Traco("M3 5.5C5.5 4 9 4 12 6c3-2 6.5-2 9-.5V19c-2.5-1.5-6-1.5-9 .5-3-2-6.5-2-9-.5z", true),
        Traco("M12 6v13.5", true),
    )
    val DeNovo = criar("de-novo", Traco("M4.5 12a7.5 7.5 0 1 0 2.2-5.3", true), Traco("M4 3.5v4.5h4.5", true))
    val Lua = criar("lua", Traco("M20 14.5A8.5 8.5 0 0 1 9.5 4a8.5 8.5 0 1 0 10.5 10.5z"))
    val Musica = criar("musica", Traco("M9 18V5l11-2v13", true), Traco("M6 18a3 3 0 1 0 6 0a3 3 0 1 0 -6 0"), Traco("M17 16a3 3 0 1 0 6 0a3 3 0 1 0 -6 0"))

    /** Ícone de uma fileira a partir do nome guardado no catálogo. */
    fun porNome(nome: String): ImageVector = when (nome) {
        "continuar" -> Continuar
        "coracao" -> Coracao
        "estrela" -> Estrela
        "pata" -> Pata
        "livro" -> Livro
        "musica" -> Musica
        "lua" -> Lua
        else -> Estrela
    }
}

@Composable
fun Icone(icone: ImageVector, cor: Color, tamanho: Dp, modifier: Modifier = Modifier) {
    Image(icone, contentDescription = null, colorFilter = ColorFilter.tint(cor), modifier = modifier.size(tamanho))
}
