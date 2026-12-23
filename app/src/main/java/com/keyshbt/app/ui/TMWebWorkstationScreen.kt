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
                            val quotedMessage = JSONObject.quote(message)
                            view.evaluateJavascript(
                                """
                                (function() {
                                    document.body.innerHTML = '';
                                    var box = document.createElement('div');
                                    box.style.cssText = 'padding:20px;background:#17191c;color:white;font:16px sans-serif;min-height:100vh';
                                    var title = document.createElement('h2');
                                    title.textContent = 'KEYS HBT';
                                    var detail = document.createElement('p');
                                    detail.textContent = 'Não foi possível carregar a tela principal: ' + $quotedMessage;
                                    var button = document.createElement('button');
                                    button.textContent = 'TENTAR NOVAMENTE';
                                    button.onclick = function() { location.reload(); };
                                    box.append(title, detail, button);
                                    document.body.appendChild(box);
                                })();
                                """.trimIndent(),
                                null
                            )
                        }
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        view.evaluateJavascript(
                            """
                            (function() {
                                var main = document.getElementById('mainScreen');
                                var channels = document.getElementById('channels');
                                var problem = '';
                                if (!main || !channels) {
                                    problem = 'Não foi possível encontrar os elementos do mixer.';
                                } else if (!channels.children.length) {
                                    problem = 'O script não montou os oito canais.';
                                }
                                if (!problem) return;
                                var box = document.createElement('div');
                                box.style.cssText = 'position:fixed;z-index:999999;inset:8px;background:#17191c;color:white;border:2px solid #e34236;border-radius:10px;padding:16px;font:14px sans-serif';
                                var title = document.createElement('b');
                                title.textContent = 'KEYS HBT — INTERFACE INCOMPLETA';
                                var detail = document.createElement('p');
                                detail.textContent = problem;
                                var button = document.createElement('button');
                                button.textContent = 'RECARREGAR';
                                button.onclick = function() { location.reload(); };
                                box.append(title, detail, button);
                                document.body.appendChild(box);
                            })();
                            """.trimIndent(),
                            null
                        )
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
                                    var button = document.createElement('button');
                                    button.textContent = 'RECARREGAR';
                                    button.onclick = function() { location.reload(); };
                                    box.append(title, detail, button);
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
}
