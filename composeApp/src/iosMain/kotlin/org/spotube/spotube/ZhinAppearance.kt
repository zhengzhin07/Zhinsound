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
import org.spotube.spotube.core.ui.component.ZhinLyricsHost
import org.spotube.spotube.core.ui.component.ZhinSettingsHost
import androidx.compose.runtime.key
import platform.UIKit.UIViewController
import platform.UIKit.UIImage
import org.spotube.spotube.core.ui.component.ZhinMiniHost
import org.spotube.spotube.core.ui.component.ZhinVideoHost
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.SingletonImageLoader
import coil3.BitmapImage
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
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

fun interface ZhinSettingsSink {
    fun filter(query: String, mask: Int)
}

fun interface ZhinSeekSink {
    fun seek(fraction: Float)
}

interface ZhinUIKit {
    fun createLyricsControls(sink: ZhinActionSink, seeker: ZhinSeekSink): UIViewController
    fun updateLyricsControls(controller: UIViewController, labels: List<String>, playing: Boolean,
        guest: Boolean, position: Float, buffered: Float, durationMs: Long)
    fun settingsSearch(catalog: String, query: String, light: Boolean, sink: ZhinSettingsSink): UIViewController
    fun createMini(sink: ZhinActionSink): UIViewController
    fun applyMini(controller: UIViewController, title: String, artist: String, playing: Boolean,
                  tight: Boolean, light: Boolean, canSkip: Boolean, toggleText: String, nextText: String)
    fun miniArtwork(controller: UIViewController, image: UIImage?)
    fun miniProgress(controller: UIViewController, elapsed: Float, buffered: Float)
    fun glassOptions(): Int
    fun createTransport(sink: ZhinActionSink): UIViewController
    fun setTransport(controller: UIViewController, flags: Int, labels: List<String>)
    fun createPlayerIsland(toggle: Boolean, sink: ZhinActionSink): UIViewController
    fun createIsland(toolbar: Boolean, sink: ZhinActionSink): UIViewController
    fun applyIsland(controller: UIViewController, selected: Int, first: String, second: String, third: String, light: Boolean)
    fun mediaArtwork(image: UIImage?): Any?
    fun localVideo(audioPath: String): String?
    fun videoView(url: String, sink: ZhinActionSink): UIView
    fun syncVideo(view: UIView, playing: Boolean, elapsed: Double)
    fun stopVideo(view: UIView)
    fun createGlass(): UIView
    fun feedback()
}

internal var mediaKit: ZhinUIKit? = null
internal var mediaContext: coil3.PlatformContext? = null

class ZhinAppearance(kit: ZhinUIKit, internal val review: String?) {
    init { mediaKit = kit }
    internal val design = IosDesign(kit, review == "player", review == "lyrics")

    fun updateAccessibility(motion: Boolean, transparency: Boolean) {
        design.reduceMotion = motion
        design.reduceTransparency = transparency
    }
}

internal class IosDesign(private val kit: ZhinUIKit, override val reviewPlayer: Boolean = false,
    override val reviewLyrics: Boolean = false) : ZhinDesign, ZhinIslandHost, ZhinSettingsHost, ZhinMiniHost, ZhinVideoHost, ZhinLyricsHost {
    @OptIn(ExperimentalForeignApi::class, ExperimentalComposeUiApi::class)
    @Composable
    override fun LyricsControls(modifier: Modifier, labels: List<String>, playing: Boolean, guest: Boolean,
        position: Float, buffered: Float, durationMs: Long, onAction: (Int) -> Unit, onSeek: (Float) -> Unit) {
        val action by rememberUpdatedState(onAction)
        val seek by rememberUpdatedState(onSeek)
        UIKitViewController(
            factory = { kit.createLyricsControls(ZhinActionSink { action(it) }, ZhinSeekSink { seek(it) }) },
            modifier = modifier,
            update = { kit.updateLyricsControls(it, labels, playing, guest, position, buffered, durationMs) },
            properties = UIKitInteropProperties(
                interactionMode = UIKitInteropInteractionMode.NonCooperative,
                isNativeAccessibilityEnabled = true, placedAsOverlay = true)
        )
    }

    override val marketingVersion = platform.Foundation.NSBundle.mainBundle
        .objectForInfoDictionaryKey("CFBundleShortVersionString") as? String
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
    @OptIn(ExperimentalForeignApi::class, ExperimentalComposeUiApi::class)
    @Composable
    override fun Transport(modifier: Modifier, flags: Int, labels: List<String>, onAction: (Int) -> Unit) {
        val current by rememberUpdatedState(onAction)
        UIKitViewController(
            factory = { kit.createTransport(ZhinActionSink { code -> current(code) }) },
            modifier = modifier,
            update = { kit.setTransport(it, flags, labels) },
            properties = UIKitInteropProperties(
                interactionMode = UIKitInteropInteractionMode.NonCooperative,
                isNativeAccessibilityEnabled = true, placedAsOverlay = true)
        )
    }

    @OptIn(ExperimentalForeignApi::class, ExperimentalComposeUiApi::class)
    @Composable
    override fun PlayerSurface(modifier: Modifier, toggle: Boolean, playing: Boolean, labels: List<String>,
                               onAction: (Int) -> Unit) {
        val current by rememberUpdatedState(onAction)
        UIKitViewController(
            factory = { kit.createPlayerIsland(toggle, ZhinActionSink { code -> current(code) }) },
            modifier = modifier,
            update = { kit.applyIsland(it, if (playing) 1 else 0, labels[0], labels[1], labels[2], false) },
            properties = UIKitInteropProperties(
                interactionMode = UIKitInteropInteractionMode.NonCooperative,
                isNativeAccessibilityEnabled = true,
                placedAsOverlay = true
            )
        )
    }

    @OptIn(ExperimentalForeignApi::class, ExperimentalComposeUiApi::class)
    @Composable
    override fun Search(modifier: Modifier, catalog: String, query: String, light: Boolean, onChange: (String, Int) -> Unit) {
        if (LocalZhinCovered.current) {
            Spacer(modifier)
            return
        }
        val current by rememberUpdatedState(onChange)
        key(catalog, light) {
            UIKitViewController(
                factory = { kit.settingsSearch(catalog, query, light, ZhinSettingsSink { value, mask -> current(value, mask) }) },
                modifier = modifier,
                properties = UIKitInteropProperties(
                    interactionMode = UIKitInteropInteractionMode.NonCooperative,
                    isNativeAccessibilityEnabled = true,
                    placedAsOverlay = true
                )
            )
        }
    }

    @OptIn(ExperimentalForeignApi::class, ExperimentalComposeUiApi::class, BetaInteropApi::class)
    @Composable
    override fun Mini(modifier: Modifier, title: String, artist: String, cover: Any?, playing: Boolean,
                      tight: Boolean, light: Boolean, canSkip: Boolean, toggleText: String, nextText: String,
                      elapsed: () -> Float, buffered: () -> Float, onAction: (Int) -> Unit) {
        if (LocalZhinCovered.current) {
            Spacer(modifier)
            return
        }
        val current by rememberUpdatedState(onAction)
        val host = remember { kit.createMini(ZhinActionSink { code -> current(code) }) }
        val position by rememberUpdatedState(elapsed)
        val buffer by rememberUpdatedState(buffered)
        LaunchedEffect(host) {
            snapshotFlow { position() to buffer() }.collect { (value, loaded) ->
                kit.miniProgress(host, value, loaded)
            }
        }
        val context = LocalPlatformContext.current
        LaunchedEffect(cover, host) {
            kit.miniArtwork(host, null)
            if (cover == null) return@LaunchedEffect
            // Share Coil's thumbnail cache. Do not re-fetch a full cover in the native host.
            kit.miniArtwork(host, decodeZhinArt(context, cover, 144))
        }
        UIKitViewController(
            factory = { host }, modifier = modifier,
            update = { kit.applyMini(it, title, artist, playing, tight, light, canSkip, toggleText, nextText) },
            properties = UIKitInteropProperties(
                interactionMode = UIKitInteropInteractionMode.NonCooperative,
                isNativeAccessibilityEnabled = true,
                placedAsOverlay = true
            )
        )
    }

    override var reduceMotion by mutableStateOf(false)
    override var reduceTransparency by mutableStateOf(false)
    override fun localVisual(audioPath: String) = kit.localVideo(audioPath)

    @OptIn(ExperimentalForeignApi::class, ExperimentalComposeUiApi::class)
    @Composable
    override fun Visual(modifier: Modifier, url: String, playing: Boolean, elapsed: Double, fail: () -> Unit) {
        val onFail by rememberUpdatedState(fail)
        key(url) {
            UIKitView(factory = { kit.videoView(url, ZhinActionSink { onFail() }) },
                modifier = modifier,
                update = { kit.syncVideo(it, playing, elapsed) },
                onRelease = { kit.stopVideo(it) },
                properties = UIKitInteropProperties(interactionMode = null,
                    isNativeAccessibilityEnabled = false, placedAsOverlay = true))
        }
    }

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

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal suspend fun decodeZhinArt(context: coil3.PlatformContext, cover: Any, pixels: Int): UIImage? {
    val request = ImageRequest.Builder(context).data(cover).size(pixels, pixels).build()
    val source = SingletonImageLoader.get(context).execute(request).image as? BitmapImage
        ?: return null
    val data = withContext(Dispatchers.Default) {
        val image = org.jetbrains.skia.Image.makeFromBitmap(source.bitmap)
        val bytes = try {
            val encoded = image.encodeToData() ?: return@withContext null
            try { encoded.bytes } finally { encoded.close() }
        } finally { image.close() }
        if (bytes.isEmpty()) null else bytes.usePinned {
            NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong())
        }
    }
    return data?.let { UIImage(data = it) }
}
