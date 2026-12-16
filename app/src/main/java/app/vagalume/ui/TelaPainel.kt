package app.vagalume.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.nayuki.qrcodegen.QrCode
import kotlinx.coroutines.delay

/** O que a tela do painel precisa saber da TV. */
data class InfoPainel(
    val endereco: String?, // "192.168.0.12:8765" ou null sem Wi-Fi
    val codigo: String,
    val versao: String,
    val versaoNova: String?,
)

/**
 * "Painel dos pais" na TV: um QR para abrir no celular. Nada aqui muda o app;
 * tudo é feito no celular, com PIN. Botão ☰ (menu) do controle abre esta tela.
 */
@Composable
fun TelaPainel(lerInfo: () -> InfoPainel, aoVoltar: (() -> Unit)?) {
    var info by remember { mutableStateOf(lerInfo()) }
    // O Wi-Fi pode demorar a conectar quando a TV liga: confere de novo de vez em quando.
    LaunchedEffect(Unit) { while (true) { delay(4_000); info = lerInfo() } }

    Box(
        Modifier.fillMaxSize().background(FundoNoite).controleRemoto { t ->
            if (t == Tecla.OK || t == Tecla.MENU) aoVoltar?.invoke()
            true
        },
    ) {
        Logo(Modifier.offset(48.dp, 22.dp))
        Row(
            Modifier.fillMaxSize().padding(start = 96.dp, end = 96.dp, top = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(56.dp),
        ) {
            val url = info.endereco?.let { "http://$it/#c=${info.codigo}" }
            Box(
                Modifier.size(280.dp).brilho(true, RoundedCornerShape(28.dp)).clip(RoundedCornerShape(28.dp)).background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                if (url != null) Qr(url, Modifier.size(236.dp))
                else Icone(Icones.Lua, Cores.NavyEscuro, 96.dp)
            }
            Column(Modifier.width(420.dp)) {
                BasicText("Painel dos pais", style = texto(34.sp, FontWeight.Black))
                Spacer(Modifier.height(6.dp))
                BasicText("Escolha os vídeos pelo celular.", style = texto(16.sp, FontWeight.Bold, Cores.TextoSuave))
                Spacer(Modifier.height(26.dp))
                val endereco = info.endereco
                if (endereco == null) {
                    BasicText("A TV não está no Wi-Fi.", style = texto(18.sp, FontWeight.Black, Cores.Vagalume))
                    Spacer(Modifier.height(8.dp))
                    BasicText("Conecte a TV ao Wi-Fi de casa e volte aqui.", style = texto(15.sp, FontWeight.Bold, Cores.TextoSuave))
                } else {
                    Passo("1", "Ligue o celular no mesmo Wi-Fi da TV")
                    Passo("2", "Aponte a câmera do celular para o código")
                    Passo("3", "Na primeira vez, crie um PIN")
                    Spacer(Modifier.height(14.dp))
                    BasicText("Sem câmera? Digite no navegador:", style = texto(13.sp, FontWeight.Bold, Cores.Apagado))
                    Spacer(Modifier.height(3.dp))
                    BasicText("${info.endereco}   ·   código ${info.codigo}", style = texto(17.sp, FontWeight.Black, Cores.Texto))
                    Spacer(Modifier.height(10.dp))
                    BasicText("Endereço fixo para salvar no celular:", style = texto(13.sp, FontWeight.Bold, Cores.Apagado))
                    Spacer(Modifier.height(3.dp))
                    BasicText("vagalume.local:${endereco.substringAfter(':', "8765")}", style = texto(17.sp, FontWeight.Black, Cores.Vagalume))
                }
                Spacer(Modifier.height(22.dp))
                if (info.versaoNova != null) {
                    Row(
                        Modifier.clip(CircleShape).background(Cores.Vagalume).padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icone(Icones.Estrela, Cores.TextoEscuro, 13.dp)
                        Spacer(Modifier.width(7.dp))
                        BasicText("Versão nova ${info.versaoNova}: atualize pelo painel", style = texto(13.sp, FontWeight.Black, Cores.TextoEscuro))
                    }
                } else {
                    BasicText("Vagalume ${info.versao}", style = texto(12.sp, FontWeight.Bold, Cores.Apagado))
                }
            }
        }
        if (aoVoltar != null) {
            BasicText(
                "Para voltar, aperte o botão de voltar do controle", style = texto(12.sp, FontWeight.Bold, Cores.Apagado),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp),
            )
        }
    }
}

@Composable
private fun Passo(numero: String, frase: String) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(Cores.Vagalume), contentAlignment = Alignment.Center) {
            BasicText(numero, style = texto(15.sp, FontWeight.Black, Cores.TextoEscuro))
        }
        Spacer(Modifier.width(12.dp))
        BasicText(frase, style = texto(16.sp, FontWeight.ExtraBold))
    }
}

/** Desenha o QR quadradinho por quadradinho (sem imagem, fica nítido em qualquer TV). */
@Composable
fun Qr(texto: String, modifier: Modifier = Modifier) {
    val qr = remember(texto) { QrCode.encodeText(texto, QrCode.Ecc.MEDIUM) }
    Canvas(modifier) {
        val lado = size.minDimension / qr.size
        for (y in 0 until qr.size) for (x in 0 until qr.size) {
            if (qr.getModule(x, y)) drawRect(Color(0xFF070B16), Offset(x * lado, y * lado), Size(lado + 0.5f, lado + 0.5f))
        }
    }
}
