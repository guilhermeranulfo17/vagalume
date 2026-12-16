package app.vagalume.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import java.io.File

/** Brilho amarelo em volta do que está selecionado (visível de longe). */
fun Modifier.brilho(ativo: Boolean, forma: androidx.compose.ui.graphics.Shape): Modifier =
    if (!ativo) this else this.shadow(22.dp, forma, clip = false, ambientColor = Cores.Vagalume, spotColor = Cores.Vagalume)

@Composable
fun Imagem(
    endereco: String,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    grande: Boolean = false,
    reserva: (@Composable () -> Unit)? = null,
) {
    if (endereco.isBlank()) { reserva?.invoke(); return }
    val context = LocalContext.current
    // Áreas grandes tentam a capa em alta do YouTube e descem de qualidade se ela não existir.
    val opcoes = remember(endereco, grande) { Imagens.opcoes(endereco, grande) }
    val voltou = app.vagalume.sistema.Conexao.voltou
    var tentativa by remember(endereco, grande, voltou) { mutableIntStateOf(0) }
    val modelo = remember(opcoes, tentativa) { Imagens.resolver(context, opcoes[tentativa.coerceAtMost(opcoes.lastIndex)]) }
    // Imagem que não abriu (internet caiu, link quebrado): mostra a reserva em vez de um quadrado vazio.
    var falhou by remember(endereco, grande, voltou) { mutableStateOf(false) }
    if (falhou && reserva != null) { reserva(); return }
    key(voltou) { AsyncImage(
        model = modelo, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier, alpha = alpha,
        onError = {
            Imagens.naoExiste(opcoes[tentativa.coerceAtMost(opcoes.lastIndex)])
            if (tentativa < opcoes.lastIndex) tentativa++ else falhou = true
        },
        onSuccess = { falhou = false },
    ) }
}

/** Imagens enviadas pelo painel ficam numa pasta do app: "imagem:nome.jpg". */
object Imagens {
    const val PREFIXO = "imagem:"
    private val CAPA_YOUTUBE = Regex("""^https://i\.ytimg\.com/vi/([\w-]{11})/\w+\.jpg$""")
    private val semVersao: MutableSet<String> = java.util.Collections.synchronizedSet(mutableSetOf())

    /** Endereços a tentar, do melhor para o mais simples. Lembra quais não existem para não pedir de novo. */
    fun opcoes(endereco: String, grande: Boolean): List<String> {
        val id = CAPA_YOUTUBE.find(endereco)?.groupValues?.get(1)
        if (!grande || id == null) return listOf(endereco)
        val lista = (listOf("maxresdefault", "sddefault").map { "https://i.ytimg.com/vi/$id/$it.jpg" } + endereco).distinct()
        return lista.filter { it !in semVersao }.ifEmpty { listOf(endereco) }
    }

    fun naoExiste(endereco: String) { if (CAPA_YOUTUBE.matches(endereco)) semVersao += endereco }

    /** Busca a imagem antes de ela aparecer (já no tamanho em que vai ser desenhada). */
    fun precarregar(context: Context, endereco: String, larguraPx: Int, alturaPx: Int, grande: Boolean = false) {
        if (endereco.isBlank()) return
        val url = opcoes(endereco, grande).first()
        val pedido = coil3.request.ImageRequest.Builder(context)
            .data(resolver(context, url))
            .size(larguraPx, alturaPx)
            .scale(coil3.size.Scale.FILL)
            .listener(onError = { _, _ -> naoExiste(url) })
            .build()
        coil3.SingletonImageLoader.get(context).enqueue(pedido)
    }

    fun pasta(context: Context) = File(context.filesDir, "imagens")
    fun resolver(context: Context, endereco: String): Any =
        if (endereco.startsWith(PREFIXO)) File(pasta(context), endereco.removePrefix(PREFIXO).substringAfterLast('/')) else endereco
}

/** Uma capa 16:9. Selecionada: cresce, ganha contorno amarelo e brilho. */
@Composable
fun Capa(
    imagem: String,
    nome: String?,
    selecionada: Boolean,
    largura: Dp,
    modifier: Modifier = Modifier,
    progresso: Float? = null,
    selo: String? = null,
    novo: Boolean = false,
) {
    val altura = largura * 9f / 16f
    val forma = RoundedCornerShape(12.dp)
    val escala by animateFloatAsState(if (selecionada) 1.06f else 1f, tween(120), label = "escala")
    Box(
        modifier
            .size(largura, altura)
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .brilho(selecionada, forma)
            .clip(forma)
            .background(Cores.NavyEscuro),
    ) {
        Imagem(imagem, Modifier.fillMaxSize(), alpha = if (selecionada) 1f else 0.8f) { CapaSemImagem(nome ?: "", Modifier.fillMaxSize()) }
        if (nome != null) {
            Box(
                Modifier.fillMaxWidth().height(altura * 0.5f).align(Alignment.BottomStart)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xC0000000)))),
            )
            BasicText(
                nome, style = texto(15.sp, FontWeight.Black), maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 13.dp, end = 13.dp, bottom = if (progresso != null) 16.dp else 10.dp),
            )
        }
        if (selo != null) {
            BasicText(
                selo, style = texto(11.sp, FontWeight.Black),
                modifier = Modifier.padding(8.dp).background(Color(0x99000000), RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }
        // Chegou há pouco: estrelinha amarela no canto (dá para entender sem ler).
        if (novo) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(8.dp).size(24.dp).clip(CircleShape).background(Cores.Vagalume),
                contentAlignment = Alignment.Center,
            ) { Icone(Icones.Estrela, Cores.TextoEscuro, 14.dp) }
        }
        if (progresso != null) {
            Box(Modifier.align(Alignment.BottomStart).padding(horizontal = 13.dp, vertical = 8.dp).fillMaxWidth().height(4.dp).clip(CircleShape).background(Color(0x55FFFFFF))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progresso.coerceIn(0.04f, 1f)).background(Cores.Vagalume))
            }
        }
        if (selecionada) Box(Modifier.fillMaxSize().border(3.5.dp, Cores.Vagalume, forma))
    }
}

/** Vídeo sem capa: fundo com degradê e um vagalume, nunca um buraco preto. */
@Composable
fun CapaSemImagem(nome: String, modifier: Modifier = Modifier) {
    val tom = remember(nome) { TONS[(nome.hashCode() and 0x7fffffff) % TONS.size] }
    Box(modifier.background(Brush.linearGradient(listOf(tom, Cores.NavyEscuro))), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(18.dp).shadow(14.dp, CircleShape, ambientColor = Cores.Vagalume, spotColor = Cores.Vagalume)
                .clip(CircleShape).background(Cores.Vagalume),
        )
    }
}

private val TONS = listOf(Color(0xFF2A3F7A), Color(0xFF4A2F6E), Color(0xFF1F5A63), Color(0xFF6B3A3A), Color(0xFF3B5A2E))

/** Botão em forma de pílula. Selecionado fica amarelo com brilho. */
@Composable
fun Botao(icone: ImageVector, rotulo: String?, selecionado: Boolean, modifier: Modifier = Modifier) {
    val forma = CircleShape
    val escala by animateFloatAsState(if (selecionado) 1.08f else 1f, tween(120), label = "escala-botao")
    val fundo = if (selecionado) Cores.Vagalume else Cores.Vidro
    val frente = if (selecionado) Cores.TextoEscuro else Cores.Texto
    Row(
        modifier
            .height(38.dp)
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .brilho(selecionado, forma)
            .clip(forma)
            .background(fundo)
            .then(if (rotulo == null) Modifier.width(38.dp) else Modifier.padding(start = 15.dp, end = 20.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (rotulo == null) androidx.compose.foundation.layout.Arrangement.Center else androidx.compose.foundation.layout.Arrangement.Start,
    ) {
        Icone(icone, frente, 17.dp)
        if (rotulo != null) {
            Spacer(Modifier.width(8.dp))
            BasicText(rotulo, style = texto(14.sp, FontWeight.Black, frente))
        }
    }
}

/** Logo: "vagalume" + pontinho brilhante. */
@Composable
fun Logo(modifier: Modifier = Modifier, tamanho: Float = 24f) {
    Row(modifier, verticalAlignment = Alignment.Top) {
        BasicText(LocalNomeApp.current, maxLines = 1, style = texto(tamanho.sp, FontWeight.Black).copy(letterSpacing = (-0.5).sp))
        Box(
            Modifier.padding(start = (tamanho * 0.12f).dp, top = (tamanho * 0.12f).dp)
                .size((tamanho * 0.32f).dp)
                .shadow(8.dp, CircleShape, ambientColor = Cores.Vagalume, spotColor = Cores.Vagalume)
                .clip(CircleShape).background(Cores.Vagalume),
        )
    }
}

/** Voz que fala o nome das capas. Nula = calada (desligada no painel, no player ou sem voz em português). */
val LocalFalador = androidx.compose.runtime.staticCompositionLocalOf<app.vagalume.sistema.Falador?> { null }

/** Fala [texto] quando o foco para nele um instantinho (andar rápido pelas capas não vira falatório). */
@Composable
fun FalarAoParar(texto: String?) {
    val falador = LocalFalador.current
    androidx.compose.runtime.LaunchedEffect(texto, falador) {
        if (texto.isNullOrBlank() || falador == null) return@LaunchedEffect
        kotlinx.coroutines.delay(650)
        falador.falar(texto)
    }
}

/** Nome escrito no logo da TV (o pai escolhe no painel, em "Na TV"). */
val LocalNomeApp = androidx.compose.runtime.staticCompositionLocalOf { "vagalume" }

/** Foto redonda de um perfil, com anel amarelo. */
@Composable
fun FotoPerfil(foto: String, tamanho: Dp, selecionada: Boolean = true, modifier: Modifier = Modifier) {
    Box(
        modifier.size(tamanho).brilho(selecionada, CircleShape).clip(CircleShape)
            .border(if (selecionada) (tamanho.value / 20f).dp else 0.dp, Cores.Vagalume, CircleShape)
            .padding(if (selecionada) (tamanho.value / 14f).dp else 0.dp).clip(CircleShape),
    ) { Imagem(foto, Modifier.fillMaxSize()) }
}
