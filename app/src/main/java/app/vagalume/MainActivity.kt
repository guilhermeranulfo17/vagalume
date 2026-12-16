package app.vagalume

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import app.vagalume.sistema.Rede
import app.vagalume.ui.AppVagalume
import app.vagalume.ui.ConferePin
import app.vagalume.ui.InfoPainel
import app.vagalume.ui.PinDaTv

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
        val pinTv = object : PinDaTv {
            override val temPin get() = app.seguranca.temPin
            override fun conferir(pin: String) = app.seguranca.conferir(pin).let { ConferePin(it.ok, it.esperaSeg) }
        }
        setContent {
            TelaDeTV { AppVagalume(repo, aoSair = { finish() }, infoPainel = infoPainel, falador = app.falador, pinTv = pinTv) }
        }
    }
}

/**
 * Faz a tela ter sempre 960x540 dp, seja qual for a resolução da TV.
 * Assim o layout fica igual ao desenho em qualquer aparelho.
 */
@Composable
fun TelaDeTV(conteudo: @Composable () -> Unit) {
    // Lida direto da tela (sem BoxWithConstraints, que acrescenta uma camada de composição ao app inteiro).
    val larguraPx = LocalContext.current.resources.displayMetrics.widthPixels.toFloat()
    val densidade = remember(larguraPx) { Density(density = larguraPx / 960f, fontScale = 1f) }
    CompositionLocalProvider(LocalDensity provides densidade) { conteudo() }
}
