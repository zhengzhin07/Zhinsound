// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.shell

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import java.io.File
import java.util.Locale
import org.spotube.spotube.core.i18n.AppLocaleProvider
import kotlin.test.*
import org.spotube.spotube.core.ui.component.*
import org.spotube.spotube.core.ui.theming.SpotubeTheme
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.modules.home.*
import org.spotube.spotube.modules.settings.*

@OptIn(ExperimentalComposeUiApi::class)
class ZhinLayoutTest {
    private fun flatten(node: SemanticsNode): List<SemanticsNode> =
        listOf(node) + node.children.flatMap(::flatten)

    @Test fun chartCardAndQueueActionsAreSeparate() {
        val original = Locale.getDefault()
        try {
            verifyChart()
        } finally {
            Locale.setDefault(original)
        }
    }

    private fun verifyChart() {
        val file = System.getenv("ZHIN_CHART_FIXTURE")?.let(::File)
        val songs = if (file == null) {
            List(7) {
                ChartSong("id-$it", "Bài hát tiếng Việt có tên dài để kiểm tra", "Nghệ sĩ", null, "", "14", it + 1)
            }
        } else readVietChart(file.readText()).map { it.copy(cover = null) }
        assertTrue(songs.size >= 5)
        if (file != null) {
            File("build/reports/zhin-controls").apply { mkdirs() }.resolve("selection.txt")
                .writeText(songs.joinToString("\n") { "${it.rank}  ${it.title} — ${it.artist}" })
        }
        for ((w, h) in listOf(320 to 568, 375 to 667, 440 to 956)) {
            val calls = mutableListOf<Pair<ChartSong, Boolean>>()
            fun chart(height: Int) = ImageComposeScene(w, height) {
                AppLocaleProvider(SupportedLanguages.VI) {
                    SpotubeTheme(UserSettings(theme = Theme.DARK)) {
                        Column(Modifier.fillMaxSize().appBackground()) {
                            ZhinHeading("Trang chủ")
                            VietChartContent(VietHomeState(false, songs, shelves = VietShelf.entries),
                                choose = {}, pick = { item, queue -> calls.add(item to queue) })
                        }
                    }
                }
            }
            chart(h).use { scene ->
                repeat(8) { scene.render().close() }
                scene.render().use { image ->
                    image.encodeToData()?.use { data ->
                        File("build/reports/zhin-controls").apply { mkdirs() }
                            .resolve("chart-$w.png").writeBytes(data.bytes)
                    }
                }
                val nodes = scene.semanticsOwners.flatMap { flatten(it.unmergedRootSemanticsNode) }
                val hero = nodes.first { it.config.getOrNull(SemanticsProperties.Role) == Role.Button }
                assertTrue(hero.boundsInRoot.width >= w - 34 && hero.boundsInRoot.height >= 204)
                assertTrue(hero.config[SemanticsActions.OnClick].action!!.invoke())
                assertEquals(listOf(songs.first() to false), calls)
                val range = nodes.firstNotNullOf { it.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) }
                assertTrue(range.maxValue() > 0f, "Chart should be scrollable at $w")
            }
            // Measure the whole first row at the same width. ImageComposeScene cannot synchronously
            // resolve new string resources during a ScrollToIndex callback on the test thread.
            calls.clear()
            chart(maxOf(h, 1120)).use { scene ->
                repeat(8) { scene.render().close() }
                val buttons = scene.semanticsOwners.flatMap { flatten(it.unmergedRootSemanticsNode) }
                    .filter { it.config.getOrNull(SemanticsProperties.Role) == Role.Button }
                    .filter { it.boundsInRoot.width >= 43f && it.boundsInRoot.height >= 43f }
                assertTrue(buttons.size >= 3, "Expected the hero, a row and its queue control at $w")
                buttons.forEach { it.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() }
                assertTrue(calls.count { it == songs.first() to false } >= 2)
                assertTrue(calls.contains(songs.first() to true))
                assertTrue(calls.contains(songs.first() to false))
            }
        }
    }
}
