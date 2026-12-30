package com.superdash.kiosk.ui

import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.superdash.core.log.Log

private val log = Log("KioskFullscreen")

internal class KioskFullscreenState {
    private var owner: WebView? = null
    var view by mutableStateOf<View?>(null)
        private set

    fun show(webView: WebView, customView: View): Boolean {
        if (view != null) {
            return false
        }
        customView.setBackgroundColor(Color.BLACK)
        owner = webView
        view = customView
        log.i("WebView fullscreen enter")
        return true
    }

    fun hide(webView: WebView) {
        if (owner !== webView) {
            return
        }
        val customView = view ?: return
        owner = null
        view = null
        // Compose removes the overlay on its next frame. The WebView can be
        // destroyed before that frame, so detach its custom view now.
        (customView.parent as? ViewGroup)?.removeView(customView)
        log.i("WebView fullscreen exit")
    }
}

@Composable
internal fun KioskFullscreenOverlay(fullscreen: KioskFullscreenState) {
    val view = fullscreen.view ?: return
    key(view) {
        AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
    }
}
