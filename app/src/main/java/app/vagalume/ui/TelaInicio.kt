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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import app.vagalume.dados.Secao
import app.vagalume.dados.TipoFileira
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

enum class Zona { MENU, DESTAQUE, CAPAS }

/** Guarda onde a criança estava, para voltar ao mesmo lugar depois do vídeo. */
class EstadoInicio {
    var fileiraId by mutableStateOf<String?>(null)
    val indices = mutableStateMapOf<String, Int>()
    var zona by mutableStateOf(Zona.CAPAS)
    var botao by mutableIntStateOf(0)
    /** Item do menu lateral em foco e onde estava antes de abrir o menu. */
    var menu by mutableIntStateOf(0)
    var zonaAntes = Zona.CAPAS
    /** Mostrando o destaque escolhido pelo pai (logo ao abrir), em vez da capa focada. */
    var vendoDestaque by mutableStateOf(false)
    var iniciado = false
    /** Hora do vídeo mais novo que a TV já mostrou (-1 = ainda não sabe). */
    var ultimoNovo = -1L

    fun limpar() { fileiraId = null; indices.clear(); zona = Zona.CAPAS; botao = 0; menu = 0; vendoDestaque = false; iniciado = false; ultimoNovo = -1L }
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

/** Uma linha do menu lateral: perfil, Início ou uma seção (Séries, Filmes, Favoritos). */
private class ItemMenu(val id: String, val titulo: String, val icone: ImageVector?)

private const val MENU_PERFIL = "perfil"
private const val MENU_INICIO = "inicio"

/** Medidas da tela (dp; a tela tem 960x540). */
private val MARGEM = 96.dp
private val LARGURA_CAPA = 228.dp
private val TOPO_FILEIRAS = 278.dp

/**
 * Início no formato dos streamings grandes (decisão 57): a arte do item em foco ocupa o alto da tela,
 * as fileiras ficam empilhadas (a de baixo aparece pela metade, para mostrar que tem mais) e um menu
 * lateral leva às seções. Tudo com as cores, o logo e os ícones do Vagalume.
 */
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
    /** Abre uma seção do menu (Séries, Filmes, Favoritos). */
    aoSecao: (String) -> Unit = {},
    /** Troca de perfil (nulo = só um perfil ligado). */
    aoPerfis: (() -> Unit)? = null,
) {
    val versao = repo.versao
    // Montar as fileiras olha o catálogo todo: é feito fora da linha que desenha a tela.
    // Enquanto isso, a tela continua com as últimas (some o engasgo ao voltar do vídeo ou ao chegar vídeo novo).
    var fileiras by remember(perfil.id) { mutableStateOf(repo.fileirasProntas(perfil.id) ?: repo.montarFileiras(perfil.id, versao)) }
    LaunchedEffect(versao, perfil.id) {
        fileiras = withContext(Dispatchers.Default) { repo.montarFileiras(perfil.id, versao) }
    }
    val secoes by produceState(emptyList<Secao>(), versao, perfil.id) {
        value = withContext(Dispatchers.Default) { repo.secoes(perfil.id) }
    }
    val destaque = remember(versao, perfil.id) { repo.destaque(perfil.id) }
    if (fileiras.isEmpty()) { aoVazio(); return }

    val menu = buildList {
        if (aoPerfis != null) add(ItemMenu(MENU_PERFIL, perfil.nome, null))
        add(ItemMenu(MENU_INICIO, "Início", Icones.Casa))
        secoes.forEach { add(ItemMenu(it.id, it.titulo, Icones.porNome(it.icone))) }
    }
    val posInicio = menu.indexOfFirst { it.id == MENU_INICIO }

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
    val menuSel = estado.menu.coerceIn(0, menu.lastIndex)

    // Busca antes as imagens que vêm a seguir: a arte das capas vizinhas e as capas das fileiras de cima e de baixo.
    val contexto = LocalContext.current
    val dens = LocalDensity.current
    LaunchedEffect(fileira.id, indice, versao) {
        delay(300)
        val (fl, fa) = with(dens) { 720.dp.roundToPx() to 405.dp.roundToPx() }
        val (cl, ca) = with(dens) { LARGURA_CAPA.roundToPx() to (LARGURA_CAPA * 9f / 16f).roundToPx() }
        for (j in listOf(indice + 1, indice - 1, indice + 2)) fileira.itens.getOrNull(j)?.let { Imagens.precarregar(contexto, it.fundo, fl, fa, grande = true) }
        for (vizinha in listOfNotNull(fileiras.getOrNull(linha + 1), fileiras.getOrNull(linha - 1))) {
            val k = estado.indices[vizinha.id] ?: 0
            vizinha.itens.drop((k - 1).coerceAtLeast(0)).take(5).forEach { Imagens.precarregar(contexto, it.capa, cl, ca) }
            vizinha.itens.getOrNull(k)?.let { Imagens.precarregar(contexto, it.fundo, fl, fa, grande = true) }
        }
    }

    fun abrirMenu() {
        estado.zonaAntes = if (estado.zona == Zona.MENU) Zona.CAPAS else estado.zona
        estado.menu = posInicio
        estado.zona = Zona.MENU
        estado.vendoDestaque = false
    }
    fun fecharMenu() { estado.zona = estado.zonaAntes }

    // Voltar, como nos streamings grandes: no meio das fileiras sobe para o topo; no topo abre o menu;
    // com o menu aberto, sai do app. São três toques: a criança não sai sem querer.
    val noTopo = estado.zona == Zona.DESTAQUE || (linha == 0 && indice == 0 && estado.zona == Zona.CAPAS)
    BackHandler(enabled = estado.zona != Zona.MENU) {
        if (noTopo) { abrirMenu(); return@BackHandler }
        val primeira = fileiras.first().id
        estado.fileiraId = primeira
        estado.indices[primeira] = 0
        estado.zona = Zona.DESTAQUE
        estado.botao = 0
        estado.vendoDestaque = destaque != null
    }

    fun irParaLinha(nova: Int) { estado.fileiraId = fileiras[nova.coerceIn(0, fileiras.lastIndex)].id }
    fun irParaIndice(novo: Int) { estado.indices[fileira.id] = novo.coerceIn(0, fileira.itens.lastIndex) }

    val raiz = Modifier.fillMaxSize().background(Cores.Fundo).controleRemoto { t ->
        when (estado.zona) {
            Zona.CAPAS -> when (t) {
                Tecla.ESQUERDA -> if (indice > 0) irParaIndice(indice - 1) else abrirMenu()
                Tecla.DIREITA -> irParaIndice(indice + 1)
                Tecla.CIMA -> if (linha > 0) irParaLinha(linha - 1) else { estado.zona = Zona.DESTAQUE; estado.botao = 0 }
                Tecla.BAIXO -> irParaLinha(linha + 1)
                Tecla.OK, Tecla.PLAY_PAUSE -> aoAbrir(item)
                else -> {}
            }
            Zona.MENU -> when (t) {
                Tecla.CIMA -> estado.menu = (menuSel - 1).coerceAtLeast(0)
                Tecla.BAIXO -> estado.menu = (menuSel + 1).coerceAtMost(menu.lastIndex)
                Tecla.DIREITA -> fecharMenu()
                Tecla.OK, Tecla.PLAY_PAUSE -> when (val id = menu[menuSel].id) {
                    MENU_INICIO -> fecharMenu()
                    MENU_PERFIL -> { fecharMenu(); aoPerfis?.invoke() }
                    else -> { fecharMenu(); aoSecao(id) }
                }
                else -> {}
            }
            Zona.DESTAQUE -> when (t) {
                Tecla.ESQUERDA -> if (estado.botao > 0) estado.botao-- else abrirMenu()
                Tecla.DIREITA -> if (estado.botao < 1) estado.botao++
                Tecla.BAIXO -> { estado.zona = Zona.CAPAS; estado.vendoDestaque = false }
                Tecla.OK -> if (estado.botao == 0) aoAbrir(item) else repo.alternarFavorito(perfil.id, item)
                Tecla.PLAY_PAUSE -> aoAbrir(item)
                else -> {}
            }
        }
        true
    }

    FalarAoParar(if (estado.zona == Zona.MENU) menu[menuSel].titulo else item.titulo)

    Box(raiz) {
        val proximoEp = remember(versao, item.chave) {
            (item as? ItemSerie)?.let { s ->
                val i = repo.proximoEpisodio(perfil.id, s.episodios)
                if (s.episodios.take(i + 1).any { repo.progresso(perfil.id, it.id) != null }) s.episodios.getOrNull(i)?.let { i + 1 } else null
            }
        }
        Arte(item)
        Logo(Modifier.offset(MARGEM, 22.dp), tamanho = 20f)
        // Avisos calmos no canto: sem internet, e pouco tempo de tela sobrando (só nos últimos 15 min).
        val poucoTempo = restanteSeg != null && restanteSeg <= 15 * 60
        if (!Conexao.online || poucoTempo) {
            Row(Modifier.align(Alignment.TopEnd).offset((-40).dp, 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!Conexao.online) Chip(Icones.SemInternet, "Sem internet")
                if (poucoTempo) Chip(Icones.Lua, "Faltam ${((restanteSeg!! + 59) / 60).coerceAtLeast(1)} min")
            }
        }
        Informacoes(item, favorito, estado.zona == Zona.DESTAQUE, estado.botao, agora, repo.duracaoMin(perfil.id, item), proximoEp)

        // As fileiras: a atual inteira e a de baixo aparecendo pela metade. A de cima sai da tela.
        Column(Modifier.offset(0.dp, TOPO_FILEIRAS)) {
            TituloDaFileira(fileira, true)
            // Troca de fileira na hora: animar desenharia duas fileiras inteiras juntas, o que pesa no Stick.
            key(fileira.id) { LinhaDeCapas(fileira, indice, estado.zona == Zona.CAPAS, agora) }
            fileiras.getOrNull(linha + 1)?.let { abaixo ->
                Spacer(Modifier.height(4.dp))
                TituloDaFileira(abaixo, false)
                key(abaixo.id) { Espiada(abaixo, estado.indices[abaixo.id] ?: 0) }
            }
        }

        MenuLateral(menu, menuSel, estado.zona == Zona.MENU, perfil.foto, posInicio)
    }
}

/** A arte grande do item em foco, no alto e à direita, sumindo no fundo à esquerda e embaixo. */
@Composable
internal fun Arte(item: Item) {
    // Espera um instante antes de trocar a imagem grande: rolar rápido não pesa no aparelho.
    val fundo by produceState(item.fundo, item.fundo) { delay(120); value = item.fundo }
    Box(Modifier.offset(240.dp, 0.dp).size(720.dp, 405.dp)) {
        Crossfade(fundo, animationSpec = tween(220), label = "arte") {
            Imagem(it, Modifier.fillMaxSize(), grande = true) { CapaSemImagem(item.titulo, Modifier.fillMaxSize()) }
        }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Cores.Fundo, 0.42f to Color(0x99070B16), 0.75f to Color(0x00070B16))))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color(0x00070B16), 0.72f to Color(0xCC070B16), 1f to Cores.Fundo)))
    }
}

/** Nome, duração e (no topo) os botões Assistir e Favorito do item em foco. */
@Composable
private fun Informacoes(item: Item, favorito: Boolean, comFoco: Boolean, botao: Int, agora: Long, minutos: Int, proximoEp: Int?) {
    // Encostado nas fileiras (como nos streamings grandes): a arte respira em cima, sem buraco embaixo.
    Box(Modifier.offset(MARGEM, 60.dp).size(460.dp, TOPO_FILEIRAS - 72.dp), contentAlignment = Alignment.BottomStart) {
    Column(Modifier.width(440.dp)) {
        val novo = when (item) {
            is ItemVideo -> agora - item.video.adicionadoEm < NOVO_MS
            is ItemSerie -> item.episodios.any { agora - it.adicionadoEm < NOVO_MS }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(22.dp)) {
            if (item is ItemSerie) {
                Icone(Icones.Serie, Cores.Vagalume, 13.dp)
                Spacer(Modifier.width(6.dp))
                BasicText("SÉRIE", style = texto(11.sp, FontWeight.Black, Cores.Vagalume).copy(letterSpacing = 2.sp))
                Spacer(Modifier.width(10.dp))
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
            }
        }
        Spacer(Modifier.height(6.dp))
        BasicText(item.titulo, style = TituloGrande.copy(fontSize = 42.sp, lineHeight = 44.sp, letterSpacing = (-1).sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        val meta = when (item) {
            is ItemVideo -> listOfNotNull(
                minutos.takeIf { it > 0 }?.let { "$it min" },
                item.video.episodio?.let { "Episódio $it" },
            ).joinToString(" · ").ifEmpty { "Vídeo" }
            is ItemSerie -> "${item.episodios.size} " + (if (item.episodios.size == 1) "episódio" else "episódios") +
                (proximoEp?.let { " · Próximo: episódio $it" } ?: "")
        }
        BasicText(meta, style = texto(14.sp, FontWeight.Bold, Cores.TextoSuave))
        // Os botões só aparecem no topo: com o foco nas capas, não parece que o "Assistir" está escolhido.
        if (comFoco) {
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Botao(Icones.Play, if (item is ItemSerie && proximoEp != null) "Continuar" else "Assistir", botao == 0)
                Botao(if (favorito) Icones.Coracao else Icones.CoracaoVazio, null, botao == 1)
            }
        }
    }
    }
}

@Composable
private fun TituloDaFileira(fileira: Fileira, atual: Boolean) {
    Row(Modifier.padding(start = MARGEM).height(20.dp), verticalAlignment = Alignment.CenterVertically) {
        Icone(Icones.porNome(fileira.icone), if (atual) Cores.Vagalume else Cores.Apagado, 14.dp)
        Spacer(Modifier.width(7.dp))
        BasicText(fileira.titulo, style = TituloFileira.copy(fontSize = 16.sp, color = if (atual) Cores.Texto else Cores.TextoSuave))
    }
}

@Composable
private fun LinhaDeCapas(fileira: Fileira, indice: Int, comFoco: Boolean, agora: Long) {
    val lista = remember(fileira.id) { LazyListState(firstVisibleItemIndex = minOf(indice, (fileira.itens.size - 3).coerceAtLeast(0))) }
    // A capa em foco fica sempre no primeiro lugar e a fileira anda (o olho não precisa procurar o foco).
    // Também confere quando o painel coloca vídeo novo no começo da lista.
    LaunchedEffect(fileira.id, indice, fileira.itens.size, fileira.itens.firstOrNull()?.chave) {
        // Perto do fim a fileira para de andar: assim ela nunca termina com um buraco vazio à direita.
        val alvo = minOf(indice, (fileira.itens.size - 3).coerceAtLeast(0))
        if (lista.firstVisibleItemIndex != alvo || lista.firstVisibleItemScrollOffset != 0) lista.animateScrollToItem(alvo)
    }
    LazyRow(
        state = lista,
        userScrollEnabled = false,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        // A fileira vai até a borda da tela: a capa anterior aparece cortada lá no canto, atrás do menu.
        contentPadding = PaddingValues(start = MARGEM, end = 40.dp, top = 12.dp, bottom = 12.dp),
        modifier = Modifier.width(960.dp),
    ) {
        itemsIndexed(fileira.itens, key = { _, it -> it.chave }) { i, it ->
            Capa(
                imagem = it.capa,
                nome = it.titulo,
                selecionada = comFoco && i == indice,
                largura = LARGURA_CAPA,
                progresso = (it as? ItemVideo)?.progresso,
                // Na fileira "Novidades" tudo é novo: lá a estrela não ajuda.
                novo = fileira.tipo != TipoFileira.NOVIDADES && it.novo(agora, SELO_NOVO_MS),
            )
        }
    }
}

/** A fileira de baixo, só o começo das capas (cortadas pela borda da tela). Sem lista: é barato. */
@Composable
private fun Espiada(fileira: Fileira, indice: Int) {
    val inicio = minOf(indice, (fileira.itens.size - 3).coerceAtLeast(0))
    Row(Modifier.padding(start = MARGEM, top = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        fileira.itens.drop(inicio).take(4).forEach {
            Capa(imagem = it.capa, nome = null, selecionada = false, largura = LARGURA_CAPA, modifier = Modifier.graphicsLayer { alpha = 0.55f })
        }
    }
}

/**
 * Menu lateral: fechado, uma coluna de ícones discretos; com o foco (← na primeira capa), abre por cima
 * da tela com os nomes. O item atual fica amarelo.
 */
@Composable
private fun MenuLateral(menu: List<ItemMenu>, selecionado: Int, aberto: Boolean, foto: String, posInicio: Int) {
    // Faixa escura atrás dos ícones: as capas passam por baixo sem brigar com eles.
    Box(Modifier.fillMaxHeight().width(88.dp).background(Brush.horizontalGradient(0f to Cores.Fundo, 0.55f to Color(0xCC070B16), 1f to Color(0x00070B16))))
    if (aberto) {
        // Menu aberto: a tela toda escurece e o menu fica na frente (nada embola com as fileiras).
        Box(Modifier.fillMaxSize().background(Color(0xB3070B16)))
        Box(Modifier.fillMaxHeight().width(420.dp).background(Brush.horizontalGradient(0f to Color(0xFA070B16), 0.55f to Color(0xE6070B16), 1f to Color(0x00070B16))))
    }
    Column(
        Modifier.fillMaxHeight().padding(start = 18.dp, top = 150.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        menu.forEachIndexed { i, m ->
            val foco = aberto && i == selecionado
            // Fechado, o Início fica marcado (é onde ela está); aberto, marca o item em foco.
            val atual = if (aberto) foco else i == posInicio
            Row(
                Modifier.height(40.dp)
                    .then(if (foco) Modifier.brilho(true, CircleShape).clip(CircleShape).background(Cores.Vagalume) else Modifier)
                    .padding(start = 9.dp, end = if (aberto) 22.dp else 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (m.icone == null) FotoPerfil(foto, 24.dp, selecionada = foco)
                else Icone(m.icone, if (foco) Cores.TextoEscuro else if (atual) Cores.Vagalume else Cores.Apagado, 22.dp)
                if (aberto) {
                    Spacer(Modifier.width(12.dp))
                    BasicText(m.titulo, maxLines = 1, style = texto(17.sp, FontWeight.Black, if (foco) Cores.TextoEscuro else Cores.TextoSuave))
                }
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
