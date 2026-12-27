// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.shell

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.use
import java.io.File
import kotlin.test.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.spotube.spotube.core.ui.component.LocalZhin
import org.spotube.spotube.core.ui.component.ZhinDesign
import org.spotube.spotube.core.ui.theming.SpotubeTheme
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.modules.lyrics.*
import org.spotube.spotube.modules.settings.*

@OptIn(ExperimentalComposeUiApi::class)
class ZhinTimedLyricsTest {
    private fun nodes(root: SemanticsNode): List<SemanticsNode> =
        listOf(root) + root.children.flatMap(::nodes)

    @Test fun eachTimedLineSeeksAndProvidesFeedbackOnSmallAndLargeDisplays() {
        val lines = listOf("Dòng đầu tiên", "Kiểm tra dấu tiếng Việt", "Chạm để tua đến đây", "Dòng thứ tư")
            .mapIndexed { i, label ->
                LyricsViewLine.Vocal(i * 3000L, (i + 1) * 3000L, label, emptyList(),
                    emptyList(), false, false, null, i)
            }
        val anchor = MutableStateFlow(LyricsClockAnchor(positionMs = 4150))
        for ((width, height) in listOf(320 to 340, 375 to 420, 440 to 645)) {
            val seeks = mutableListOf<Long>()
            var feedbacks = 0
            val design = object : ZhinDesign {
                override val reduceMotion = width == 320
                override val reduceTransparency = width != 440
                override fun feedback() { feedbacks++ }
                @Composable override fun Material(modifier: Modifier) = error("No glass required for the lyric rows")
            }
            ImageComposeScene(width, height) {
                CompositionLocalProvider(LocalZhin provides design) {
                    SpotubeTheme(UserSettings(theme = Theme.DARK)) {
                        LyricsView(lines, 1, setOf(1), anchor, LyricsSettings(), emptyList(),
                            null, { seeks += it }, Modifier.fillMaxSize().appBackground())
                    }
                }
            }.use { scene ->
                repeat(40) { scene.render(it * 16_666_667L).close() }
                scene.render(700_000_000L).use { image ->
                    image.encodeToData()?.use { data ->
                        File("build/reports/zhin-controls").apply { mkdirs() }
                            .resolve("lyrics-$width.png").writeBytes(data.bytes)
                    }
                }
                val rows = scene.semanticsOwners.flatMap { nodes(it.unmergedRootSemanticsNode) }
                    .filter { it.boundsInRoot.height > 0f }
                    .mapNotNull { it.config.getOrNull(SemanticsActions.OnClick)?.action }
                assertTrue(rows.size >= 2, "Expected tappable lyrics at width $width")
                rows.forEach { assertTrue(it.invoke()) }
                assertEquals(rows.size, feedbacks)
                assertTrue(3000L in seeks && 6000L in seeks, "Missing active or next line at $width: $seeks")
                assertEquals(rows.size, seeks.distinct().size)
            }
        }
    }
}
