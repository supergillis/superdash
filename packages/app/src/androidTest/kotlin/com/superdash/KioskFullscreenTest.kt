package com.superdash

import android.view.View
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.superdash.ha.HaOAuthInterceptor
import com.superdash.kiosk.SidebarPosition
import com.superdash.kiosk.ui.AppState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KioskFullscreenTest {
    @get:Rule val composeRule = createComposeRule()

    private val haUrl = "https://ha.invalid"
    private var state by
        mutableStateOf(
            MainUiState.empty().copy(
                appState = AppState.Configured(haUrl),
                sidebar = SidebarUiState.empty().copy(position = SidebarPosition.Left, pinned = true),
            ),
        )
    private lateinit var dashboard: WebView

    @Test
    fun fullscreenCoversThePinnedEdgeAndRestoresTheRailWithoutResizingTheDashboard() {
        state = state.copy(sidebar = state.sidebar.copy(position = SidebarPosition.Right))
        showDashboard {}
        val original = composeRule.runOnIdle { dashboard }
        val unpin = composeRule.runOnIdle { original.context.getString(R.string.sidebar_unpin_content_description) }
        val rail = composeRule.onNodeWithContentDescription(unpin)
        rail.assertIsDisplayed()
        val width =
            composeRule.runOnIdle {
                val view = View(original.context)
                checkNotNull(original.webChromeClient).onShowCustomView(view) {}
                view.setBackgroundColor(android.graphics.Color.MAGENTA)
                original.width
            }

        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        assertEquals(Color.Magenta, pixels[pixels.width - 1, pixels.height / 2])
        rail.assertDoesNotExist()
        composeRule.runOnIdle {
            assertSame(original, dashboard)
            assertTrue(original.isAttachedToWindow)
            assertEquals(width, original.width)
            checkNotNull(original.webChromeClient).onHideCustomView()
        }

        rail.assertIsDisplayed()
        composeRule.runOnIdle {
            assertSame(original, dashboard)
            assertEquals(width, original.width)
        }
    }

    @Test
    fun screensaverCoversFullscreenAndReauthenticationDetachesItBeforeRelease() {
        lateinit var customView: View
        var detachedAtRelease = false
        showDashboard { detachedAtRelease = customView.parent == null }
        val original =
            composeRule.runOnIdle {
                customView = View(dashboard.context)
                checkNotNull(dashboard.webChromeClient).onShowCustomView(customView) {}
                dashboard
            }
        composeRule.runOnIdle {
            assertTrue(customView.isAttachedToWindow)
            assertTrue(customView.width > dashboard.width)
            state = state.copy(isIdle = true)
        }

        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        assertEquals(Color.Green, pixels[pixels.width / 2, pixels.height / 2])
        composeRule.runOnIdle {
            assertSame(original, dashboard)
            assertTrue(dashboard.isAttachedToWindow)
            assertTrue(customView.isAttachedToWindow)
            state = state.copy(isIdle = false, appState = AppState.NeedsReauth(haUrl, "expired"))
        }

        composeRule.onNodeWithTag("ha_url_field").assertIsDisplayed()
        composeRule.runOnIdle {
            assertTrue(detachedAtRelease)
            assertNull(customView.parent)
        }
    }

    @Test
    fun pageExitOnlyNotifiesTheRejectedDuplicate() {
        state = state.copy(sidebar = state.sidebar.copy(pinned = false, edgeHandle = true))
        showDashboard {}
        val open = composeRule.runOnIdle { dashboard.context.getString(R.string.sidebar_open_content_description) }
        val handle = composeRule.onNodeWithContentDescription(open)
        handle.assertIsDisplayed()
        val callbacks = mutableListOf<String>()
        val customView =
            composeRule.runOnIdle {
                val client = checkNotNull(dashboard.webChromeClient)
                val view = View(dashboard.context)
                client.onShowCustomView(view) { callbacks += "original" }
                client.onShowCustomView(View(dashboard.context)) { callbacks += "duplicate" }
                view
            }
        handle.assertDoesNotExist()
        composeRule.runOnIdle {
            assertTrue(customView.isAttachedToWindow)
            checkNotNull(dashboard.webChromeClient).onHideCustomView()
        }
        handle.assertIsDisplayed()
        composeRule.runOnIdle {
            assertNull(customView.parent)
            assertEquals(listOf("duplicate"), callbacks)
        }
    }

    private fun showDashboard(onRelease: () -> Unit) {
        val interceptor = HaOAuthInterceptor(haBaseUrl = { haUrl }, onAuthCode = {})
        composeRule.setContent {
            MainContent(
                state = state,
                oauthInterceptor = interceptor,
                onWebViewCreated = { dashboard = it },
                onWebViewReleased = { onRelease() },
                screensaverContent = { Box(Modifier.fillMaxSize().background(Color.Green)) },
                bearerTokenProvider = { null },
                fetchHlsUrl = { error("Unexpected feed request") },
                onCloseFeed = {},
                onSubmitUrl = {},
                onCancelVoice = {},
                onSidebarPinnedChange = {},
                onSidebarShortcut = {},
            )
        }
    }
}
