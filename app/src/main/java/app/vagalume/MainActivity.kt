package app.vagalume

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import app.vagalume.sistema.Rede
import app.vagalume.ui.AppVagalume
import app.vagalume.ui.InfoPainel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as VagalumeApp
        val repo = app.repositorio
        val infoPainel = {
            val ip = Rede.enderecoLocal(app)
            InfoPainel(
                endereco = if (ip != null && app.portaPainel > 0) "$ip:${app.portaPainel}" else null,
                codigo = app.seguranca.codigoAtual() ?: app.seguranca.novoCodigo(),
                versao = BuildConfig.VERSION_NAME,
                versaoNova = app.atualizador.nova,
            )
        }
        setContent {
            TelaDeTV { AppVagalume(repo, aoSair = { finish() }, infoPainel = infoPainel) }
        }
    }
}

/**
 * Faz a tela ter sempre 960x540 dp, seja qual for a resolução da TV.
 * Assim o layout fica igual ao desenho em qualquer aparelho.
 */
@Composable
fun TelaDeTV(conteudo: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val atual = LocalDensity.current
        val larguraPx = with(atual) { maxWidth.toPx() }
        val densidade = Density(density = larguraPx / 960f, fontScale = 1f)
        CompositionLocalProvider(LocalDensity provides densidade) { conteudo() }
    }
}
