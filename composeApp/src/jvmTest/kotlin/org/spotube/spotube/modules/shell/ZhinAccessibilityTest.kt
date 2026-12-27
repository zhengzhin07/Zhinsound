package org.spotube.spotube.modules.shell

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.use
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.spotube.spotube.core.ui.theming.SpotubeTheme
import org.spotube.spotube.modules.settings.Theme
import org.spotube.spotube.modules.settings.UserSettings
import org.spotube.spotube.modules.settings.components.ZhinPreference

@OptIn(ExperimentalComposeUiApi::class)
class ZhinAccessibilityTest {
    private fun flatten(node: SemanticsNode): List<SemanticsNode> =
        listOf(node) + node.children.flatMap(::flatten)

    @Test
    fun narrowAndLargeMiniPlayerControlsRemainAccessible() {
        for (width in listOf(175, 351, 406)) {
            val compact = width == 175
            var play = 0
            var next = 0
            var preference = false
            ImageComposeScene(width, 360) {
                SpotubeTheme(UserSettings(theme = Theme.DARK)) {
                    Column {
                        CompositionLocalProvider(LocalDockProgress provides if (compact) 1f else 0f) {
                            ZhinMiniPlayer(
                                PlayerUiState(title = "Thử hiển thị tiêu đề tiếng Việt rất dài", artists = "Nghệ sĩ"),
                                Modifier, true, { play++ }, { next++ }
                            )
                        }
                        ZhinPreference("Tự động cuộn lời bài hát", null, null, preference) { preference = it }
                    }
                }
            }.use { scene ->
                repeat(8) { scene.render().close() }
                scene.render().use { image ->
                    image.encodeToData()?.use { png ->
                        java.io.File("build/reports/zhin-controls").apply { mkdirs() }
                            .resolve("controls-$width.png").writeBytes(png.bytes)
                    }
                }
                val nodes = scene.semanticsOwners.flatMap { flatten(it.unmergedRootSemanticsNode) }
                val actions = nodes.filter { it.config.getOrNull(SemanticsActions.OnClick)?.action != null }
                assertEquals(if (compact) 2 else 3, actions.size)
                assertEquals(1, actions.count { it.config.getOrNull(SemanticsProperties.Role) == Role.Switch })
                for (action in actions) {
                    val bounds = action.boundsInRoot
                    assertTrue(bounds.left >= 0 && bounds.right <= width && bounds.width >= 44 && bounds.height >= 44,
                        "Control bounds at width $width were $bounds")
                    assertTrue(action.config[SemanticsActions.OnClick].action!!.invoke())
                }
                assertEquals(1, play)
                assertEquals(if (compact) 0 else 1, next)
                assertTrue(preference)
            }
        }
    }
}
