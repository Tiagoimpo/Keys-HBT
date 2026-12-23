package com.keyshbt.app.ui

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.ConsoleMessage
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.keyshbt.app.audio.NativeAudioEngine
import com.keyshbt.app.piano.PianoAudioPlayer
import kotlinx.coroutines.delay
import org.json.JSONObject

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
    val pageReady = remember { mutableStateOf(false) }
    val pageError = remember { mutableStateOf<String?>(null) }
    val webViewRef = remember { mutableStateOf<WebView?>(null) }
    val loadAttempt = remember { mutableIntStateOf(0) }

    LaunchedEffect(loadAttempt.intValue) {
        delay(8000)
        if (!pageReady.value && pageError.value == null) {
            pageError.value = "O Android não confirmou o carregamento da tela HTML em 8 segundos."
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                WebView(viewContext).apply {
                    webViewRef.value = this
                    setBackgroundColor(AndroidColor.rgb(17, 18, 20))
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                            pageReady.value = false
                            pageError.value = null
                        }

                        override fun onReceivedError(
                            view: WebView,
                            request: WebResourceRequest,
                            error: WebResourceError
                        ) {
                            if (request.isForMainFrame) {
                                pageReady.value = false
                                pageError.value = "Falha ao abrir o arquivo da interface: ${error.description}"
                            }
                        }

                        override fun onPageFinished(view: WebView, url: String) {
                            // O elemento #mainScreen é apenas um contêiner. Em alguns WebViews
                            // Android ele pode reportar altura zero mesmo quando o FADER filho
                            // já está renderizado. A validação deve medir a área realmente usada.
                            val probe = """
                                (function() {
                                    var main = document.getElementById('mainScreen');
                                    var fader = document.getElementById('faderArea');
                                    var channels = document.getElementById('channels');
                                    var rect = function(el) {
                                        if (!el) return null;
                                        var r = el.getBoundingClientRect();
                                        var s = getComputedStyle(el);
                                        return {
                                            width: Math.round(r.width), height: Math.round(r.height),
                                            display: s.display, visibility: s.visibility,
                                            opacity: s.opacity, position: s.position,
                                            minHeight: s.minHeight, heightStyle: s.height
                                        };
                                    };
                                    var info = {
                                        main: rect(main),
                                        fader: rect(fader),
                                        channels: rect(channels),
                                        mainChildren: main ? main.children.length : -1,
                                        faderChildren: fader ? fader.children.length : -1,
                                        channelCount: channels ? channels.children.length : -1,
                                        htmlMarker: document.documentElement ? document.documentElement.getAttribute('data-kh-ui') : null,
                                        bodyHeight: document.body ? document.body.clientHeight : 0,
                                        shell: document.querySelector('.shell') ? getComputedStyle(document.querySelector('.shell')).display : null
                                    };
                                    if (!document.body) return 'WAIT: documento sem body';
                                    if (!main) return 'FAIL: elemento mainScreen ausente ' + JSON.stringify(info);
                                    if (!fader) return 'FAIL: elemento faderArea ausente ' + JSON.stringify(info);
                                    if (!channels) return 'FAIL: elemento channels ausente ' + JSON.stringify(info);
                                    var fs = getComputedStyle(fader);
                                    var fr = fader.getBoundingClientRect();
                                    if (fs.display === 'none' || fs.visibility === 'hidden' || fr.width <= 0 || fr.height <= 0) {
                                        return 'WAIT: FADER ainda sem área visível ' + JSON.stringify(info);
                                    }
                                    if (channels.children.length < 8) return 'WAIT: canais ainda sendo montados ' + JSON.stringify(info);
                                    return 'OK';
                                })();
                            """.trimIndent()
                            view.postDelayed({
                                fun check(attempt: Int) {
                                    view.evaluateJavascript(probe) { result ->
                                        when {
                                            result != null && result.contains("OK") -> {
                                                pageReady.value = true
                                                pageError.value = null
                                            }
                                            result != null && result.contains("WAIT:") && attempt < 12 -> {
                                                view.postDelayed({ check(attempt + 1) }, 300)
                                            }
                                            else -> {
                                                pageReady.value = false
                                                pageError.value = "O HTML abriu, mas o FADER não ficou visível. Diagnóstico: ${result ?: "sem resposta do JavaScript"}"
                                            }
                                        }
                                    }
                                }
                                check(0)
                            }, 250)
                        }

                        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                            pageReady.value = false
                            pageError.value = "O processo gráfico do WebView foi encerrado pelo Android."
                            return true
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                            if (message.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                                val quotedMessage = JSONObject.quote(message.message())
                                evaluateJavascript(
                                    """
                                    (function() {
                                        var old = document.getElementById('kh-webview-error');
                                        if (old) old.remove();
                                        var box = document.createElement('div');
                                        box.id = 'kh-webview-error';
                                        box.style.cssText = 'position:fixed;z-index:999999;inset:8px;background:#17191c;color:white;border:2px solid #e34236;border-radius:10px;padding:16px;font:14px sans-serif;overflow:auto';
                                        var title = document.createElement('b');
                                        title.textContent = 'KEYS HBT — ERRO NO SCRIPT';
                                        var detail = document.createElement('p');
                                        detail.textContent = $quotedMessage;
                                        box.append(title, detail);
                                        document.body.appendChild(box);
                                    })();
                                    """.trimIndent(),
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

        if (!pageReady.value) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = AndroidColor.rgb(17, 18, 20).let { androidx.compose.ui.graphics.Color(it) }
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("KEYS HBT", style = MaterialTheme.typography.headlineSmall, color = androidx.compose.ui.graphics.Color.White)
                        Text(
                            pageError.value ?: "CARREGANDO A INTERFACE...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = androidx.compose.ui.graphics.Color.White
                        )
                        if (pageError.value != null) {
                            Button(onClick = {
                                pageReady.value = false
                                pageError.value = null
                                loadAttempt.intValue++
                                webViewRef.value?.reload()
                            }) {
                                Text("TENTAR CARREGAR NOVAMENTE")
                            }
                        }
                    }
                }
            }
        }
    }
}
