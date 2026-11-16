package com.superdash.kiosk.ui

import android.content.ContextWrapper
import android.view.View
import android.webkit.WebView
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class KioskFullscreenStateTest {
    private val context = ContextWrapper(null)
    private val fullscreen = KioskFullscreenState()

    @Test fun `the sidebar returns after fullscreen only when the kiosk is awake`() {
        val dashboard = WebView(context)
        fullscreen.show(dashboard, View(context))
        assertFalse(shouldShowSidebar(idle = false, fullscreen = fullscreen.view != null))

        fullscreen.hide(dashboard)

        assertTrue(shouldShowSidebar(idle = false, fullscreen = fullscreen.view != null))
        assertFalse(shouldShowSidebar(idle = true, fullscreen = fullscreen.view != null))
    }

    @Test fun `a stale release cannot clear the replacement WebView's fullscreen view`() {
        val first = WebView(context)
        val replacement = WebView(context)
        val view = View(context)
        fullscreen.show(first, View(context))
        fullscreen.hide(first)
        assertTrue(fullscreen.show(replacement, view))

        fullscreen.hide(first)

        assertSame(view, fullscreen.view)
        fullscreen.hide(replacement)
        fullscreen.hide(replacement)
        assertNull(fullscreen.view)
    }

    @Test fun `duplicate requests keep the original view and owner`() {
        val owner = WebView(context)
        val view = View(context)
        assertTrue(fullscreen.show(owner, view))
        assertFalse(fullscreen.show(owner, View(context)))
        assertFalse(fullscreen.show(WebView(context), View(context)))
        assertSame(view, fullscreen.view)

        fullscreen.hide(owner)

        assertNull(fullscreen.view)
    }
}
