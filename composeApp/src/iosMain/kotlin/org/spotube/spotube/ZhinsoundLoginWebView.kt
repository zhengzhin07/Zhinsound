/*
 * Web content for the Zhinsound sign-in sheet, using Spotube's plugin permission checks.
 * Distributed under the GNU Affero General Public License, version 3 or later.
 */
package org.spotube.spotube

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeUIViewController
import dev.nucleusframework.webview.jsbridge.rememberWebViewJsBridge
import dev.nucleusframework.webview.web.LoadingState
import dev.nucleusframework.webview.web.WebView
import dev.nucleusframework.webview.web.WebViewState
import dev.nucleusframework.webview.web.rememberWebViewNavigator
import org.spotube.spotube.core.webview.PostMessageHandler
import org.spotube.spotube.core.webview.WebViewController

private const val MESSAGE_BRIDGE = """
    (() => {
        if (!window.kmpJsBridge || window.bridgeReady) return;
        window.sendMessage = message => {
            if (typeof message === "string") window.kmpJsBridge.callNative("sendMessage", message);
        };
        window.bridgeReady = true;
        window.dispatchEvent(new CustomEvent("onBridgeReady"));
    })();
"""

internal fun zhinsoundLoginViewController(controller: WebViewController, session: Int) = ComposeUIViewController {
    if (controller.currentSession != session || controller.getContent() == null) return@ComposeUIViewController

    val state = remember { WebViewState(controller.getWebContent()) }
    val navigator = rememberWebViewNavigator()
    val bridge = rememberWebViewJsBridge(navigator)

    LaunchedEffect(bridge) {
        bridge.register(PostMessageHandler { message ->
            if (controller.currentSession == session) controller.emitPostMessage(message)
        })
    }
    LaunchedEffect(state.cookieManager, navigator) {
        if (controller.currentSession == session) {
            controller.setCookieManager(state.cookieManager)
            controller.webViewNavigator = navigator
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.loadingState to state.lastLoadedUrl }.collect { (loading, url) ->
            if (controller.currentSession != session || controller.currentPluginId == null) return@collect
            url?.let(controller::emitUrlChange)
            if (loading is LoadingState.Finished) {
                navigator.evaluateJavaScript(MESSAGE_BRIDGE)
                controller.emitWebViewCreated()
            }
        }
    }

    WebView(
        state = state,
        modifier = Modifier.fillMaxSize(),
        navigator = navigator,
        webViewJsBridge = bridge,
        onCreated = { navigator.evaluateJavaScript(MESSAGE_BRIDGE) }
    )
}
