package org.spotube.spotube.modules

import kotlin.test.*
import org.spotube.plugin_interfaces.plugin_apis.metadata.artist.MetadataArtist
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.modules.plugin.*
import org.spotube.spotube.modules.shell.directVisual

class ZhinSourceTest {
    private fun song(title: String, artist: String) = MetadataTrack("id", title, 210_000, null, null,
        listOf(MetadataArtist.Basic(id = "artist", name = artist, thumbnails = emptyList(), externalUri = null)),
        null, null, null, null, null, null)

    @Test fun alternateRecordingMustMatch() {
        val original = song("Cho em", "AN")
        assertTrue(sameRecording(original, song("Cho em (Visualizer)", "An")))
        assertFalse(sameRecording(original, song("Cho em (live)", "An")))
        assertFalse(sameRecording(original, song("Cho em", "Other")))
        assertFalse(sameRecording(original, original.copy(durationMs = 320000)))
        assertFalse(sameRecording(original.copy(isrcCode = "A"), original.copy(isrcCode = "B")))
    }

    @Test fun packageAndRepositoryLinks() {
        val base = "https://github.com/test-org/plugin"
        val url = base + "/releases/download/v1/build.smplug"
        val releases = listOf(GitHubRelease(tagName = "v1", assets = listOf(
            GitHubAsset("source.zip", "https://example.org/a.zip"), GitHubAsset("build.smplug", url)), htmlUrl = base))
        for (suffix in listOf("", ".git", "/releases/latest", "/releases/tag/v1", "/?ref=test"))
            assertEquals(url, ZhinRepository.parse(base + suffix)?.packageUrl(releases))
        assertEquals(url, ZhinRepository.parse(url)?.asset)
        assertNull(ZhinRepository.parse(base + "/releases/tag/v2")?.packageUrl(releases))
        assertNull(ZhinRepository.parse(base)?.packageUrl(releases.map { it.copy(draft = true) }))
        assertNull(ZhinRepository.parse("https://github.com.example.org/x/y"))
        assertNull(ZhinRepository.parse("https://github.com/x/../y"))
        assertNull(ZhinRepository.parse("https://github.com/x/y/blob/main/file.kt"))
        assertNull(ZhinRepository.parse("https://github.com/elsewhere/plugin")?.packageUrl(releases))
    }

    @Test fun noWatchPageOrCredentialsInVideo() {
        val video = "https://cdn.example.org/video.mp4?quality=hd"
        assertEquals(video, directVisual(video))
        assertNull(directVisual("https://www.youtube.com/watch?v=foo"))
        assertNull(directVisual("https://user:password@a.org/video.mp4"))
        assertNull(directVisual("file:///tmp/video.mov"))
        assertNull(directVisual("https://127.0.0.1/video.mp4"))
    }

    @Test fun userPluginsRemainSelectable() {
        val cloud = NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN.copy(name = "SoundCloud Audio", author = "artemkaVG")
        val mine = cloud.copy(author = "custom")
        val data = PluginManagerStates.Data(plugins = listOf(cloud, mine), selectedPlugins = emptyMap())
        assertEquals(listOf(mine), data.plugins.filterNot { it.zhinBundled })
        assertEquals(cloud, data.zhinDefault(PluginAbility.AUDIO))
        assertTrue(ZhinCatalog.SoundCloudAudio.shouldSelect(data))
        assertFalse(ZhinCatalog.SoundCloudAudio.shouldSelect(data.copy(selectedPlugins = mapOf(PluginAbility.AUDIO to mine))))
    }
}
