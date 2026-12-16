package app.vagalume

import app.vagalume.dados.Formato
import app.vagalume.dados.Loja
import app.vagalume.dados.Repositorio
import app.vagalume.painel.Atualizacoes
import app.vagalume.painel.Painel
import app.vagalume.painel.Seguranca
import app.vagalume.painel.Youtube
import org.json.JSONObject
import org.junit.Assume
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * Liga o painel de verdade (com o YouTube de verdade) para testar no navegador do computador.
 * Só roda com -PpainelDemo=<pasta>. Fica ligado até aparecer o arquivo "parar" na pasta.
 */
@RunWith(RobolectricTestRunner::class)
class PainelDemo {
    @Test fun ligar() {
        val pastaDemo = System.getProperty("painel.demo")
        Assume.assumeTrue(!pastaDemo.isNullOrBlank())
        val pasta = File(pastaDemo!!).apply { mkdirs() }
        val semente = File("src/main/assets/teste/catalogo.json").readText()
        val loja = Loja(File(pasta, "catalogo.json")) { Repositorio.marcarTeste(Formato.ler(semente)) }
        val seg = Seguranca(File(pasta, "seguranca.json"))
        val atualizacoes = object : Atualizacoes {
            override fun estado() = JSONObject().put("atual", "0.4.0").put("nova", "0.4.1").put("notas", "Melhorias no painel.")
                .put("baixando", false).put("progresso", 0).put("podeInstalar", false)
            override fun verificar() {}
            override fun instalar(): String? = "Só um teste."
        }
        val painel = Painel(8790, loja, seg, Youtube(), File(pasta, "imagens"), "0.4.0", { nome ->
            if (nome == "painel/nunito.ttf") File("src/main/res/font/nunito.ttf").inputStream()
            else File("src/main/assets/$nome").takeIf { it.isFile }?.inputStream()
        }, atualizacoes)
        painel.start(15_000, false)
        File(pasta, "codigo.txt").writeText(seg.novoCodigo())
        val parar = File(pasta, "parar")
        val limite = System.currentTimeMillis() + 40 * 60_000L
        while (!parar.exists() && System.currentTimeMillis() < limite) {
            Thread.sleep(500)
            File(pasta, "catalogo-atual.json").writeText(Formato.paraJson(loja.catalogo).toString(2))
        }
        painel.stop()
    }
}
