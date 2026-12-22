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
    val Brilho = criar(
        "brilho",
        Traco("M10 3l1.9 5.1L17 10l-5.1 1.9L10 17l-1.9-5.1L3 10l5.1-1.9z"),
        Traco("M18.5 13.5l.9 2.1 2.1.9-2.1.9-.9 2.1-.9-2.1-2.1-.9 2.1-.9z"),
        Traco("M18 2.5l.7 1.6 1.6.7-1.6.7-.7 1.6-.7-1.6-1.6-.7 1.6-.7z"),
    )
    val Claquete = criar("claquete", Traco("M3 10h18v9.5a1.5 1.5 0 0 1-1.5 1.5h-15A1.5 1.5 0 0 1 3 19.5z"), Traco("M2.6 6.2l16.6-3.4.8 3.9-16.6 3.4z"))
    val Cadeado = criar("cadeado", Traco("M5 11h14v10H5z"), Traco("M8 11V8a4 4 0 0 1 8 0v3", true))
    val Lua = criar("lua", Traco("M20 14.5A8.5 8.5 0 0 1 9.5 4a8.5 8.5 0 1 0 10.5 10.5z"))
    val SemInternet = criar(
        "sem-internet",
        Traco("M2.5 8.8a14 14 0 0 1 19 0", true), Traco("M5.8 12.3a9.2 9.2 0 0 1 12.4 0", true),
        Traco("M9.2 15.7a4.4 4.4 0 0 1 5.6 0", true), Traco("M12 19.3h.01", true), Traco("M3.5 3.5l17 17", true),
    )
    val Musica = criar("musica", Traco("M9 18V5l11-2v13", true), Traco("M6 18a3 3 0 1 0 6 0a3 3 0 1 0 -6 0"), Traco("M17 16a3 3 0 1 0 6 0a3 3 0 1 0 -6 0"))

    // Ícones para as categorias do pai (os mesmos desenhos aparecem no painel do celular).
    val Carro = criar(
        "carro",
        Traco("M2.5 14v-2.5l2.2-4.8c.3-.6.9-1 1.6-1h11.4c.7 0 1.3.4 1.6 1l2.2 4.8V14z"),
        Traco("M4.7 17.2a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0 -4.6 0"),
        Traco("M14.7 17.2a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0 -4.6 0"),
    )
    val Bola = criar(
        "bola",
        Traco("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", true),
        Traco("M12 3c-3.2 3-3.2 15 0 18M12 3c3.2 3 3.2 15 0 18M3 12h18", true),
    )
    val Foguete = criar(
        "foguete",
        Traco("M12 2.5c3 2 4.5 5.5 4.5 9.5v4h-9v-4c0-4 1.5-7.5 4.5-9.5z"),
        Traco("M7.5 12.5l-3 3.2V19l3-1.5zM16.5 12.5l3 3.2V19l-3-1.5z"),
        Traco("M10 17.5h4l-2 4.2z"),
    )
    val Flor = criar(
        "flor",
        Traco("M8.8 7a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0M8.8 17a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0"),
        Traco("M3.8 12a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0M13.8 12a3.2 3.2 0 1 0 6.4 0a3.2 3.2 0 1 0 -6.4 0"),
    )
    val Peixe = criar(
        "peixe",
        Traco("M2.5 12c2.5-4 6-5.5 9.5-5.5 3.2 0 5.5 2.2 7 5.5-1.5 3.3-3.8 5.5-7 5.5-3.5 0-7-1.5-9.5-5.5z"),
        Traco("M18 12l3.8-4v8z"),
    )
    val Sol = criar(
        "sol",
        Traco("M7.5 12a4.5 4.5 0 1 0 9 0a4.5 4.5 0 1 0 -9 0"),
        Traco("M12 1.8v2.4M12 19.8v2.4M1.8 12h2.4M19.8 12h2.4M4.8 4.8l1.7 1.7M17.5 17.5l1.7 1.7M4.8 19.2l1.7-1.7M17.5 6.5l1.7-1.7", true),
    )
    val Dino = criar(
        "dino",
        Traco("M3.5 20v-4c0-3 2-5 5-5h4V6c0-1.7 1.3-3 3-3h2c1.7 0 3 1.3 3 3v1.5h-4V12c0 3-1.5 5-3.5 6v2H10v-2H7.5v2z"),
    )
    val Pincel = criar(
        "pincel",
        Traco("M12 3a9 9 0 0 0 0 18c1.2 0 1.8-.8 1.8-1.7 0-1.2-1-1.6-1-2.6 0-.9.7-1.4 1.7-1.4H17a4 4 0 0 0 4-4C21 6.7 17 3 12 3z"),
    )

    val Casa = criar("casa", Traco("M3.5 10.5 12 3.5l8.5 7V20a1 1 0 0 1-1 1H15v-6.5H9V21H4.5a1 1 0 0 1-1-1z"))
    /** Uma TV com antena (séries: vários episódios). */
    val Serie = criar("serie", Traco("M4.5 8h15A1.5 1.5 0 0 1 21 9.5v9A1.5 1.5 0 0 1 19.5 20h-15A1.5 1.5 0 0 1 3 18.5v-9A1.5 1.5 0 0 1 4.5 8z", true), Traco("M8.5 3.5 12 7l3.5-3.5", true), Traco("M10.2 11v6l5-3z"))

    /** Ícone de uma fileira a partir do nome guardado no catálogo. */
    fun porNome(nome: String): ImageVector = when (nome) {
        "continuar" -> Continuar
        "coracao" -> Coracao
        "estrela" -> Estrela
        "brilho" -> Brilho
        "pata" -> Pata
        "livro" -> Livro
        "musica" -> Musica
        "lua" -> Lua
        "carro" -> Carro
        "bola" -> Bola
        "foguete" -> Foguete
        "flor" -> Flor
        "peixe" -> Peixe
        "sol" -> Sol
        "dino" -> Dino
        "pincel" -> Pincel
        "claquete" -> Claquete
        "serie" -> Serie
        "casa" -> Casa
        else -> Estrela
    }
}

@Composable
fun Icone(icone: ImageVector, cor: Color, tamanho: Dp, modifier: Modifier = Modifier) {
    Image(icone, contentDescription = null, colorFilter = ColorFilter.tint(cor), modifier = modifier.size(tamanho))
}
