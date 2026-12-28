// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import java.io.File
import kotlin.test.*
import org.spotube.spotube.core.ui.component.*
import org.spotube.spotube.core.ui.theming.SpotubeTheme
import org.spotube.spotube.modules.settings.Theme
import org.spotube.spotube.modules.settings.UserSettings

@OptIn(ExperimentalComposeUiApi::class)
class ZhinTransportTest {
    private fun descendants(node: SemanticsNode): List<SemanticsNode> =
        listOf(node) + node.children.flatMap(::descendants)

    @Test fun actionsAndSeekRemainIndependent() {
        for (width in listOf(320, 375, 440)) {
            val actions = mutableListOf<String>()
            var seek = -1f
            var committed = 0
            ImageComposeScene(width, 172) {
                SpotubeTheme(UserSettings(theme = Theme.DARK)) {
                    Column(Modifier.fillMaxSize().background(ZhinSky).padding(22.dp)) {
                        ZhinSlider(.35f, { seek = it }, "Tua", Modifier.fillMaxWidth(),
                            onValueChangeFinished = { committed++ }, height = 6.dp,
                            leading = "1:08", trailing = "3:14")
                        ZhinTransport(PlayerUiState(), guest = false, playing = true, short = width < 400,
                            shuffle = { actions.add("shuffle") }, previous = { actions.add("previous") },
                            play = { actions.add("pause") }, next = { actions.add("next") },
                            repeat = { actions.add("repeat") })
                    }
                }
            }.use { scene ->
                repeat(6) { scene.render().close() }
                scene.render().use { image ->
                    image.encodeToData()?.use { data ->
                        File("build/reports/zhin-controls").apply { mkdirs() }
                            .resolve("transport-$width.png").writeBytes(data.bytes)
                    }
                }
                val nodes = scene.semanticsOwners.flatMap { descendants(it.unmergedRootSemanticsNode) }
                val buttons = nodes.filter { it.config.getOrNull(SemanticsActions.OnClick)?.action != null }
                    .sortedBy { it.boundsInRoot.left }
                assertEquals(5, buttons.size)
                var right = 0f
                for (button in buttons) {
                    val bounds = button.boundsInRoot
                    assertTrue(bounds.left >= right && bounds.right <= width && bounds.width >= 44 && bounds.height >= 44,
                        "Control overlap or clipping at width $width, $bounds")
                    right = bounds.right
                    assertTrue(button.config[SemanticsActions.OnClick].action!!.invoke())
                }
                assertEquals(listOf("shuffle", "previous", "pause", "next", "repeat"), actions)
                val scrubber = nodes.single { it.config.getOrNull(SemanticsActions.SetProgress) != null }
                assertTrue(scrubber.config[SemanticsActions.SetProgress].action!!.invoke(.63f))
                assertEquals(.63f, seek)
                assertEquals(1, committed)
            }
        }
    }
}
