package org.spotube.spotube

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import org.spotube.spotube.core.ui.component.ZhinDesign
import platform.UIKit.UIView

interface ZhinUIKit {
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

internal class IosDesign(private val kit: ZhinUIKit) : ZhinDesign {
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
