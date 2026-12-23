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
                            val probe = """
                                (function() {
                                    var main = document.getElementById('mainScreen');
                                    var channels = document.getElementById('channels');
                                    var rect = main ? main.getBoundingClientRect() : null;
                                    var style = main ? getComputedStyle(main) : null;
                                    var parent = main ? main.parentElement : null;
                                    var parentRect = parent ? parent.getBoundingClientRect() : null;
                                    var info = {
                                        display: style ? style.display : null,
                                        visibility: style ? style.visibility : null,
                                        opacity: style ? style.opacity : null,
                                        width: rect ? Math.round(rect.width) : 0,
                                        height: rect ? Math.round(rect.height) : 0,
                                        top: rect ? Math.round(rect.top) : 0,
                                        parent: parent ? parent.tagName + '.' + parent.className : null,
                                        parentWidth: parentRect ? Math.round(parentRect.width) : 0,
                                        parentHeight: parentRect ? Math.round(parentRect.height) : 0,
                                        bodyWidth: document.body ? document.body.clientWidth : 0,
                                        bodyHeight: document.body ? document.body.clientHeight : 0,
                                        classes: main ? main.className : null
                                    };
                                    if (!document.body) return 'FAIL: documento sem body';
                                    if (!main) return 'FAIL: elemento mainScreen ausente';
                                    if (!channels) return 'FAIL: elemento channels ausente';
                                    if (!style || style.display === 'none' || !rect || rect.width <= 0 || rect.height <= 0) return 'FAIL: layout ' + JSON.stringify(info);
                                    if (channels.children.length < 8) return 'FAIL: menos de oito canais renderizados (' + channels.children.length + ')';
                                    return 'OK';
                                })();
                            """.trimIndent()
                            // Aguarda o WebView concluir o primeiro layout antes de medir os elementos.
                            view.postDelayed({
                                view.evaluateJavascript(probe) { result ->
                                    if (result != null && result.contains("OK")) {
                                        pageReady.value = true
                                        pageError.value = null
                                    } else {
                                        pageReady.value = false
                                        pageError.value = "O HTML abriu, mas a tela do mixer não ficou visível. Diagnóstico: ${result ?: "sem resposta do JavaScript"}"
                                    }
                                }
                            }, 400)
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
