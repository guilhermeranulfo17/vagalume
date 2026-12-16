package app.vagalume.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import app.vagalume.sistema.Conexao
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vagalume.dados.Fileira
import app.vagalume.dados.Item
import app.vagalume.dados.ItemSerie
import app.vagalume.dados.ItemVideo
import app.vagalume.dados.Perfil
import app.vagalume.dados.Repositorio
import app.vagalume.dados.TipoFileira
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

enum class Zona { BARRA, DESTAQUE, CAPAS }

/** Guarda onde a criança estava, para voltar ao mesmo lugar depois do vídeo. */
class EstadoInicio {
    var fileiraId by mutableStateOf<String?>(null)
    val indices = mutableStateMapOf<String, Int>()
    var zona by mutableStateOf(Zona.CAPAS)
    var botao by mutableIntStateOf(0)
    /** Mostrando o destaque escolhido pelo pai (logo ao abrir), em vez da capa focada. */
    var vendoDestaque by mutableStateOf(false)
    var iniciado = false
    /** Hora do vídeo mais novo que a TV já mostrou (-1 = ainda não sabe). */
    var ultimoNovo = -1L

    fun limpar() { fileiraId = null; indices.clear(); zona = Zona.CAPAS; botao = 0; vendoDestaque = false; iniciado = false; ultimoNovo = -1L }
}

private fun Item.contem(videoId: String) = when (this) {
    is ItemVideo -> video.id == videoId
    is ItemSerie -> episodios.any { it.id == videoId }
}

private const val NOVO_MS = 7L * 86_400_000L
private const val SELO_NOVO_MS = 3L * 86_400_000L

private fun Item.novo(agora: Long, janela: Long) = when (this) {
    is ItemVideo -> agora - video.adicionadoEm < janela
    is ItemSerie -> episodios.any { agora - it.adicionadoEm < janela }
}

@Composable
fun TelaInicio(
    repo: Repositorio,
    perfil: Perfil,
    estado: EstadoInicio,
    aoAbrir: (Item) -> Unit,
    aoVazio: @Composable () -> Unit = { TelaVazia() },
    agora: Long = System.currentTimeMillis(),
    /** Tempo de tela que ainda resta hoje (nulo = sem limite). */
    restanteSeg: Int? = null,
) {
    val versao = repo.versao
    // Montar as fileiras olha o catálogo todo: é feito fora da linha que desenha a tela.
    // Enquanto isso, a tela continua com as últimas (some o engasgo ao voltar do vídeo ou ao chegar vídeo novo).
    var fileiras by remember(perfil.id) { mutableStateOf(repo.fileirasProntas(perfil.id) ?: repo.montarFileiras(perfil.id, versao)) }
    LaunchedEffect(versao, perfil.id) {
        fileiras = withContext(Dispatchers.Default) { repo.montarFileiras(perfil.id, versao) }
    }
    val destaque = remember(versao, perfil.id) { repo.destaque(perfil.id) }
    if (fileiras.isEmpty()) { aoVazio(); return }

    // Ao abrir, começa no destaque escolhido pelo pai (se houver): OK já assiste.
    if (!estado.iniciado) {
        estado.iniciado = true
        if (destaque != null) { estado.zona = Zona.DESTAQUE; estado.botao = 0; estado.vendoDestaque = true }
    }
    // Chegou vídeo novo pelo painel: a TV vai até ele (primeira capa da fileira onde ele entrou).
    val novo = remember(versao, perfil.id) { repo.maisNovo(perfil.id) }
    val horaNovo = novo?.adicionadoEm ?: 0L
    if (estado.ultimoNovo >= 0 && horaNovo > estado.ultimoNovo && novo != null) {
        val alvo = fileiras.firstOrNull { f -> f.itens.any { it.contem(novo.id) } }
        if (alvo != null) {
            estado.fileiraId = alvo.id
            estado.indices[alvo.id] = alvo.itens.indexOfFirst { it.contem(novo.id) }
            estado.zona = Zona.CAPAS
            estado.vendoDestaque = false
        }
    }
    estado.ultimoNovo = maxOf(estado.ultimoNovo, horaNovo)
    if (estado.vendoDestaque && (destaque == null || estado.zona != Zona.DESTAQUE)) estado.vendoDestaque = false

    val linha = fileiras.indexOfFirst { it.id == estado.fileiraId }.takeIf { it >= 0 } ?: 0
    val fileira = fileiras[linha]
    val indice = (estado.indices[fileira.id] ?: 0).coerceIn(0, fileira.itens.lastIndex)
    val focado = fileira.itens[indice]
    val item = if (estado.vendoDestaque && destaque != null) destaque else focado
    val favorito = remember(versao, item.chave) { repo.ehFavorito(perfil.id, item) }

    // Busca antes as imagens que vêm a seguir: o fundo grande das capas vizinhas e as capas das fileiras de cima e de baixo.
    val contexto = LocalContext.current
    val dens = LocalDensity.current
    LaunchedEffect(fileira.id, indice, versao) {
        delay(300)
        val (fl, fa) = with(dens) { 812.dp.roundToPx() to 240.dp.roundToPx() }
        val (cl, ca) = with(dens) { 245.dp.roundToPx() to (245.dp * 9f / 16f).roundToPx() }
        for (j in listOf(indice + 1, indice - 1, indice + 2)) fileira.itens.getOrNull(j)?.let { Imagens.precarregar(contexto, it.fundo, fl, fa, grande = true) }
        for (vizinha in listOfNotNull(fileiras.getOrNull(linha + 1), fileiras.getOrNull(linha - 1))) {
            val k = estado.indices[vizinha.id] ?: 0
            vizinha.itens.drop((k - 1).coerceAtLeast(0)).take(5).forEach { Imagens.precarregar(contexto, it.capa, cl, ca) }
            vizinha.itens.getOrNull(k)?.let { Imagens.precarregar(contexto, it.fundo, fl, fa, grande = true) }
        }
    }

    // Voltar no meio das fileiras sobe para o topo; só sai do app quem já está no topo (criança não sai sem querer).
    val noTopo = estado.zona == Zona.DESTAQUE || (linha == 0 && indice == 0 && estado.zona == Zona.CAPAS)
    BackHandler(enabled = !noTopo) {
        val primeira = fileiras.first().id
        estado.fileiraId = primeira
        estado.indices[primeira] = 0
        estado.zona = Zona.DESTAQUE
        estado.botao = 0
        estado.vendoDestaque = destaque != null
    }

    fun irParaLinha(nova: Int) { estado.fileiraId = fileiras[nova.coerceIn(0, fileiras.lastIndex)].id }
    fun irParaIndice(novo: Int) { estado.indices[fileira.id] = novo.coerceIn(0, fileira.itens.lastIndex) }

    val raiz = Modifier.fillMaxSize().background(FundoNoite).controleRemoto { t ->
        when (estado.zona) {
            Zona.CAPAS -> when (t) {
                Tecla.ESQUERDA -> if (indice > 0) irParaIndice(indice - 1) else estado.zona = Zona.BARRA
                Tecla.DIREITA -> irParaIndice(indice + 1)
                Tecla.CIMA -> if (linha > 0) irParaLinha(linha - 1) else { estado.zona = Zona.DESTAQUE; estado.botao = 0 }
                Tecla.BAIXO -> irParaLinha(linha + 1)
                Tecla.OK, Tecla.PLAY_PAUSE -> aoAbrir(item)
                else -> {}
            }
            Zona.BARRA -> when (t) {
                Tecla.CIMA -> if (linha > 0) irParaLinha(linha - 1) else { estado.zona = Zona.DESTAQUE; estado.botao = 0 }
                Tecla.BAIXO -> irParaLinha(linha + 1)
                Tecla.DIREITA, Tecla.OK -> estado.zona = Zona.CAPAS
                else -> {}
            }
            Zona.DESTAQUE -> when (t) {
                Tecla.ESQUERDA -> if (estado.botao > 0) estado.botao-- else { estado.zona = Zona.BARRA; estado.vendoDestaque = false }
                Tecla.DIREITA -> if (estado.botao < 1) estado.botao++
                Tecla.BAIXO -> { estado.zona = Zona.CAPAS; estado.vendoDestaque = false }
                Tecla.OK -> if (estado.botao == 0) aoAbrir(item) else repo.alternarFavorito(perfil.id, item)
                Tecla.PLAY_PAUSE -> aoAbrir(item)
                else -> {}
            }
        }
        true
    }

    FalarAoParar(if (estado.zona == Zona.BARRA) fileira.titulo else item.titulo)

    Box(raiz) {
        Logo(Modifier.offset(28.dp, 20.dp))
        FotoPerfil(perfil.foto, 36.dp, modifier = Modifier.align(Alignment.TopEnd).offset((-48).dp, 22.dp))
        // Avisos calmos no canto: sem internet, e pouco tempo de tela sobrando (só nos últimos 15 min).
        val poucoTempo = restanteSeg != null && restanteSeg <= 15 * 60
        if (!Conexao.online || poucoTempo) {
            Row(Modifier.align(Alignment.TopEnd).offset((-100).dp, 27.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!Conexao.online) Chip(Icones.SemInternet, "Sem internet")
                if (poucoTempo) Chip(Icones.Lua, "Faltam ${((restanteSeg!! + 59) / 60).coerceAtLeast(1)} min")
            }
        }

        val proximoEp = remember(versao, item.chave) {
            (item as? ItemSerie)?.let { s ->
                val i = repo.proximoEpisodio(perfil.id, s.episodios)
                if (s.episodios.take(i + 1).any { repo.progresso(perfil.id, it.id) != null }) s.episodios.getOrNull(i)?.let { i + 1 } else null
            }
        }
        Destaque(item, favorito, estado.zona == Zona.DESTAQUE, estado.botao, agora, repo.duracaoMin(perfil.id, item), proximoEp)

        BarraIcones(fileiras, linha, estado.zona == Zona.BARRA)

        Column(Modifier.offset(92.dp, 318.dp)) {
            Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(Cores.Vagalume.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                    Icone(Icones.porNome(fileira.icone), Cores.Vagalume, 12.dp)
                }
                Spacer(Modifier.width(7.dp))
                BasicText(fileira.titulo, style = TituloFileira)
            }
            // Troca de fileira na hora: animar desenharia duas fileiras juntas, o que pesa no Stick.
            key(fileira.id) { LinhaDeCapas(fileira, indice, estado.zona == Zona.CAPAS, agora) }
        }
    }
}

@Composable
private fun LinhaDeCapas(fileira: Fileira, indice: Int, comFoco: Boolean, agora: Long) {
    val lista = remember(fileira.id) { LazyListState(firstVisibleItemIndex = (indice - 2).coerceAtLeast(0)) }
    // A lista muda quando o painel coloca vídeo novo no começo: confere de novo se a capa escolhida está à vista.
    LaunchedEffect(fileira.id, indice, fileira.itens.size, fileira.itens.firstOrNull()?.chave) {
        val primeiro = lista.firstVisibleItemIndex
        if (indice < primeiro) lista.animateScrollToItem(indice)
        else if (indice > primeiro + 2) lista.animateScrollToItem(indice - 2)
    }
    LazyRow(
        state = lista,
        userScrollEnabled = false,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
        modifier = Modifier.width(868.dp),
    ) {
        itemsIndexed(fileira.itens, key = { _, it -> it.chave }) { i, it ->
            Capa(
                imagem = it.capa,
                nome = it.titulo,
                selecionada = comFoco && i == indice,
                largura = 245.dp,
                progresso = (it as? ItemVideo)?.progresso,
                // Na fileira "Novidades" tudo é novo: lá a estrela não ajuda.
                novo = fileira.tipo != TipoFileira.NOVIDADES && it.novo(agora, SELO_NOVO_MS),
            )
        }
    }
}

@Composable
private fun Destaque(item: Item, favorito: Boolean, comFoco: Boolean, botao: Int, agora: Long, minutos: Int, proximoEp: Int? = null) {
    // Espera um instante antes de trocar a imagem grande: rolar rápido não pesa no aparelho.
    val fundo by produceState(item.fundo, item.fundo) { delay(120); value = item.fundo }
    val forma = RoundedCornerShape(16.dp)
    Box(Modifier.offset(100.dp, 68.dp).size(812.dp, 240.dp).clip(forma).background(Cores.NavyEscuro)) {
        Crossfade(fundo, animationSpec = tween(220), label = "fundo") {
            Imagem(it, Modifier.fillMaxSize(), grande = true) { CapaSemImagem(item.titulo, Modifier.fillMaxSize()) }
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(0f to Color(0xF2070B16), 0.34f to Color(0xBF070B16), 0.62f to Color(0x00070B16)),
            ),
        )
        Column(Modifier.padding(start = 32.dp, top = 30.dp).width(420.dp)) {
            val novo = when (item) {
                is ItemVideo -> agora - item.video.adicionadoEm < NOVO_MS
                is ItemSerie -> item.episodios.any { agora - it.adicionadoEm < NOVO_MS }
            }
            if (novo) {
                Row(
                    Modifier.clip(CircleShape).background(Cores.Vagalume).padding(horizontal = 9.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icone(Icones.Estrela, Cores.TextoEscuro, 10.dp)
                    Spacer(Modifier.width(5.dp))
                    BasicText("Novo", style = texto(11.sp, FontWeight.Black, Cores.TextoEscuro))
                }
                Spacer(Modifier.height(10.dp))
            } else Spacer(Modifier.height(4.dp))
            BasicText(item.titulo, style = TituloGrande.copy(letterSpacing = (-1).sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            val meta = when (item) {
                is ItemVideo -> listOfNotNull(
                    minutos.takeIf { it > 0 }?.let { "$it min" },
                    item.video.episodio?.let { "Episódio $it" },
                ).joinToString(" · ").ifEmpty { "Filme" }
                is ItemSerie -> "Série · ${item.episodios.size} " + (if (item.episodios.size == 1) "episódio" else "episódios") +
                    (proximoEp?.let { " · Próximo: episódio $it" } ?: "")
            }
            BasicText(meta, style = texto(13.sp, FontWeight.Bold, Cores.TextoSuave))
            Spacer(Modifier.height(17.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Botao(Icones.Play, "Assistir", comFoco && botao == 0)
                Botao(if (favorito) Icones.Coracao else Icones.CoracaoVazio, null, comFoco && botao == 1)
            }
        }
    }
}

@Composable
private fun BarraIcones(fileiras: List<Fileira>, linha: Int, comFoco: Boolean) {
    Column(Modifier.offset(26.dp, 150.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        fileiras.forEachIndexed { i, f ->
            val atual = i == linha
            val focado = atual && comFoco
            val escala by animateFloatAsState(if (focado) 1.12f else 1f, tween(120), label = "barra")
            Box(
                Modifier.size(42.dp)
                    .graphicsLayer { scaleX = escala; scaleY = escala }
                    .brilho(focado, CircleShape)
                    .clip(CircleShape)
                    .background(if (atual) Cores.Vagalume else Color(0x14FFFFFF))
                    .then(if (focado) Modifier.border(3.dp, Color.White, CircleShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Icone(Icones.porNome(f.icone), if (atual) Cores.TextoEscuro else Color(0xB3E6ECFA), 19.dp)
            }
        }
    }
}

/** Nada para mostrar ainda (catálogo vazio para este perfil). */
@Composable
fun TelaVazia() {
    Box(Modifier.fillMaxSize().background(FundoNoite), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icone(Icones.Lua, Cores.Vagalume, 64.dp)
            Spacer(Modifier.height(18.dp))
            BasicText("Logo, logo tem vídeo aqui", style = texto(20.sp, FontWeight.Black, Cores.TextoSuave))
        }
    }
}

@Composable
private fun Chip(icone: androidx.compose.ui.graphics.vector.ImageVector, texto: String) {
    Row(
        Modifier.clip(CircleShape).background(Color(0x33FFFFFF)).padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icone(icone, Cores.Vagalume, 15.dp)
        Spacer(Modifier.width(7.dp))
        BasicText(texto, style = texto(12.sp, FontWeight.Black, Cores.TextoSuave))
    }
}
