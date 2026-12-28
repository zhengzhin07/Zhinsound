package org.spotube.spotube

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.ExperimentalComposeUiApi
import org.spotube.spotube.core.ui.component.LocalZhinCovered
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.viewinterop.UIKitViewController
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import org.spotube.spotube.core.ui.component.ZhinIslandHost
import platform.UIKit.UIViewController
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import org.spotube.spotube.core.ui.component.ZhinDesign
import platform.UIKit.UIView

fun interface ZhinActionSink {
    fun action(code: Int)
}

interface ZhinUIKit {
    fun glassOptions(): Int
    fun createIsland(toolbar: Boolean, sink: ZhinActionSink): UIViewController
    fun applyIsland(controller: UIViewController, selected: Int, first: String, second: String, third: String, light: Boolean)
    fun createGlass(): UIView
    fun feedback()
}

class ZhinAppearance(kit: ZhinUIKit, internal val review: String?) {
    internal val design = IosDesign(kit)

    fun updateAccessibility(motion: Boolean, transparency: Boolean) {
        design.reduceMotion = motion
        design.reduceTransparency = transparency
    }
}

internal class IosDesign(private val kit: ZhinUIKit) : ZhinDesign, ZhinIslandHost {
    private var options by mutableStateOf(kit.glassOptions())
    override val tintedGlass get() = (options and 1) != 0
    override val clearGlass get() = (options and 2) != 0

    @OptIn(ExperimentalForeignApi::class, ExperimentalComposeUiApi::class)
    @Composable
    override fun Island(modifier: Modifier, toolbar: Boolean, selected: Int, labels: List<String>,
                        light: Boolean, onAction: (Int) -> Unit) {
        if (LocalZhinCovered.current) {
            Spacer(modifier)
            return
        }
        val current by rememberUpdatedState(onAction)
        UIKitViewController(
            factory = {
                kit.createIsland(toolbar, ZhinActionSink { code ->
                    if (code < 0) options = kit.glassOptions() else current(code)
                })
            },
            modifier = modifier,
            update = { kit.applyIsland(it, selected, labels[0], labels[1], labels[2], light) },
            properties = UIKitInteropProperties(
                interactionMode = UIKitInteropInteractionMode.NonCooperative,
                isNativeAccessibilityEnabled = true,
                // A transparent hosting controller must sample the music page, not the white
                // UIWindow underneath a rectangular cutout in the Metal framebuffer.
                placedAsOverlay = true
            )
        )
    }
    override var reduceMotion by mutableStateOf(false)
    override var reduceTransparency by mutableStateOf(false)
    override fun feedback() = kit.feedback()

    @OptIn(ExperimentalForeignApi::class)
    @Composable
    override fun Material(modifier: Modifier) {
        UIKitView(
            factory = { kit.createGlass() },
            modifier = modifier,
            properties = UIKitInteropProperties(interactionMode = null, isNativeAccessibilityEnabled = false)
        )
    }
}
