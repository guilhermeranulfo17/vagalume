package app.vagalume.painel

import app.vagalume.dados.Repositorio
import org.json.JSONArray
import org.json.JSONObject

/** Liga o painel ao tempo de tela guardado na TV. [avisar] redesenha a TV (na linha principal). */
class TempoPainel(
    private val repo: Repositorio,
    private val avisar: () -> Unit = {},
    private val relogio: () -> Long = System::currentTimeMillis,
) : TempoDaTv {

    override fun resumo(): JSONObject {
        val agora = relogio()
        val cat = repo.catalogo
        val perfis = cat.perfis.map { p ->
            val s = repo.situacao(p, agora)
            val dia = repo.uso.hoje(agora)
            val historico = repo.uso.historico(p.id, 7).map { d ->
                JSONObject().put("dia", d.dia).put("minutos", minutos(d.segundos)).put("videos", JSONArray(
                    d.videos.entries.sortedByDescending { it.value }.map { (id, seg) ->
                        val v = cat.video(id)
                        val serie = v?.serieId?.let { cat.serie(it)?.titulo }
                        JSONObject().put("titulo", v?.titulo ?: "Vídeo apagado").put("serie", serie ?: JSONObject.NULL)
                            .put("capa", v?.capa ?: "").put("minutos", minutos(seg))
                    },
                ))
            }
            JSONObject().put("id", p.id)
                .put("usadoMin", minutos(repo.uso.usadoSeg(p.id, dia)))
                .put("vagalumes", repo.vagalumes(p.id))
                .put("extraMin", repo.uso.extraMin(p.id, dia))
                .put("bloqueio", s.bloqueio.name)
                .put("restanteMin", s.restanteSeg?.let { (it + 59) / 60 } ?: JSONObject.NULL)
                .put("historico", JSONArray(historico))
        }
        return JSONObject().put("perfis", JSONArray(perfis)).put("relogioOk", repo.uso.relogioConfiavel(agora))
    }

    override fun darMais(perfil: String, minutos: Int) {
        repo.uso.darMais(perfil, minutos)
        avisar()
    }

    private fun minutos(seg: Int) = (seg + 30) / 60
}
