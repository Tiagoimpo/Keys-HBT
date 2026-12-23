package com.keyshbt.app.ui

import android.annotation.SuppressLint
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
                webViewClient = WebViewClient()
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = true
                    allowContentAccess = true
                    cacheMode = WebSettings.LOAD_DEFAULT
                    mediaPlaybackRequiresUserGesture = false
                }
                addJavascriptInterface(bridge, "TMBridge")
                loadUrl("file:///android_asset/tm_timbres_workstation.html")
            }
        }
    )
}
