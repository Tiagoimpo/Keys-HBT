package com.keyshbt.app.ui

import android.annotation.SuppressLint
import android.graphics.Color
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.keyshbt.app.audio.NativeAudioEngine
import com.keyshbt.app.piano.PianoAudioPlayer

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TMWebWorkstationScreen(
    engine: NativeAudioEngine,
    fallbackPlayer: PianoAudioPlayer,
    onOpenSettings: () -> Unit,
    onOpenSoundLibrary: () -> Unit,
    onOpenSoundLibraryForSlot: (Int) -> Unit,
    onActiveSlotChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bridge = remember(context, engine, onOpenSettings, onOpenSoundLibrary, onOpenSoundLibraryForSlot, onActiveSlotChanged) {
        TMWebBridge(context, engine, fallbackPlayer, onOpenSettings, onOpenSoundLibrary, onOpenSoundLibraryForSlot, onActiveSlotChanged)
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(Color.rgb(17, 18, 20))
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                webViewClient = object : WebViewClient() {
                    override fun onReceivedError(
                        view: WebView,
                        request: WebResourceRequest,
                        error: WebResourceError
                    ) {
                        if (request.isForMainFrame) {
                            val message = error.description?.toString() ?: "Falha ao carregar a interface"
                            view.evaluateJavascript(
                                "document.body.innerHTML='<div style=\\"padding:20px;background:#17191c;color:white;font:16px sans-serif;min-height:100vh\\"><h2>KEYS HBT</h2><p>Não foi possível carregar a tela principal.</p><p>${message.replace("\\", "\\\\").replace("'", "\\'")}</p><button onclick=\\"location.reload()\\">TENTAR NOVAMENTE</button></div>'",
                                null
                            )
                        }
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        view.evaluateJavascript(
                            "(function(){var m=document.getElementById('mainScreen');var c=document.getElementById('channels');if(!m||!c){document.body.insertAdjacentHTML('beforeend','<div style=\\"position:fixed;z-index:999999;inset:8px;background:#17191c;color:white;border:2px solid #e34236;border-radius:10px;padding:16px;font:14px sans-serif\\"><b>KEYS HBT — INTERFACE INCOMPLETA</b><p>Não foi possível encontrar os elementos do mixer.</p><button onclick=\\"location.reload()\\">RECARREGAR</button></div>');return;}if(!c.children.length){document.body.insertAdjacentHTML('beforeend','<div style=\\"position:fixed;z-index:999999;inset:8px;background:#17191c;color:white;border:2px solid #e34236;border-radius:10px;padding:16px;font:14px sans-serif\\"><b>KEYS HBT — MIXER NÃO INICIALIZADO</b><p>O script não montou os oito canais. Recarregue o aplicativo.</p><button onclick=\\"location.reload()\\">RECARREGAR</button></div>');}})();",
                            null
                        )
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                        if (message.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                            val safe = message.message()
                                .replace("\\", "\\\\")
                                .replace("'", "\\'")
                            evaluateJavascript(
                                "document.getElementById('kh-webview-error')?.remove();document.body.insertAdjacentHTML('beforeend','<div id=\\"kh-webview-error\\" style=\\"position:fixed;z-index:999999;inset:8px;background:#17191c;color:white;border:2px solid #e34236;border-radius:10px;padding:16px;font:14px sans-serif;overflow:auto\\"><b>KEYS HBT — ERRO NO SCRIPT</b><p>$safe</p><button onclick=\\"location.reload()\\">RECARREGAR</button></div>')",
                                null
                            )
                        }
                        return true
                    }
                }
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = true
                    allowContentAccess = true
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    mediaPlaybackRequiresUserGesture = false
                }
                addJavascriptInterface(bridge, "TMBridge")
                loadUrl("file:///android_asset/tm_timbres_workstation.html")
            }
        }
    )
}
