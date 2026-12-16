package app.vagalume.ui

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import app.vagalume.R

/**
 * Visual "Vagalume" (ver design/final-vagalume.png).
 * As medidas em dp são metade dos pixels do desenho em 1920x1080: a tela tem 960x540 dp.
 */
object Cores {
    val Fundo = Color(0xFF070B16)
    val Navy = Color(0xFF16254A)
    val NavyEscuro = Color(0xFF121A33)
    val Vagalume = Color(0xFFFFE27A)
    val TextoEscuro = Color(0xFF1B1B10)
    val Texto = Color(0xFFF3F5FA)
    val TextoSuave = Color(0xFFC9D2E6)
    val Apagado = Color(0xFF6F7C9C)
    val Vidro = Color(0x29FFFFFF)
}

val Nunito = FontFamily(
    Font(R.font.nunito, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.nunito, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
    Font(R.font.nunito, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900))),
)

fun texto(tamanho: TextUnit, peso: FontWeight = FontWeight.ExtraBold, cor: Color = Cores.Texto) =
    TextStyle(fontFamily = Nunito, fontSize = tamanho, fontWeight = peso, color = cor)

val TituloGrande = texto(50.sp, FontWeight.Black)
val TituloFileira = texto(15.sp, FontWeight.Black)

/** Fundo azul-noite com brilho suave no canto (barato de desenhar). */
val FundoNoite: Brush = Brush.radialGradient(
    colors = listOf(Cores.Navy, Cores.Fundo),
    center = Offset(1600f, -100f),
    radius = 1400f,
)
