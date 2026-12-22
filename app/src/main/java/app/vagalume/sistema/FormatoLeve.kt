package app.vagalume.sistema

import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

/**
 * Vídeo do YouTube travando em cena rápida (muita troca de take): o YouTube manda AV1 ou VP9, e às vezes 60 quadros,
 * que o Fire Stick HD decodifica com esforço. Este script roda no começo da página do YouTube (dentro do player
 * oficial, sem mexer no vídeo) e responde que só H.264 até 30 quadros é suportado, o formato que o chip do Stick
 * decodifica sozinho. Mesma ideia da extensão "h264ify". Se a WebView do aparelho não aceitar, fica como estava.
 */
object FormatoLeve {
    const val SCRIPT = """(function(){try{
var ruim=function(t){t=String(t||'');return /webm|vp8|vp9|vp09|av01/i.test(t)||/framerate=(3[1-9]|[4-9]\d|\d{3,})/.test(t)};
var MS=window.MediaSource;if(MS&&MS.isTypeSupported){var o=MS.isTypeSupported.bind(MS);MS.isTypeSupported=function(t){return ruim(t)?false:o(t)};}
var p=HTMLMediaElement.prototype,c=p.canPlayType;p.canPlayType=function(t){return ruim(t)?'':c.call(this,t)};
var mc=navigator.mediaCapabilities;if(mc&&mc.decodingInfo){var d=mc.decodingInfo.bind(mc);mc.decodingInfo=function(cfg){var v=cfg&&cfg.video;if(v&&(ruim(v.contentType)||v.framerate>30))return Promise.resolve({supported:false,smooth:false,powerEfficient:false});return d(cfg)};}
}catch(e){}})();"""

    private val ORIGENS = setOf("https://www.youtube.com", "https://www.youtube-nocookie.com", "https://youtube.com")

    fun aplicar(webView: WebView): Boolean = runCatching {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return false
        WebViewCompat.addDocumentStartJavaScript(webView, SCRIPT, ORIGENS)
        true
    }.getOrDefault(false)
}
