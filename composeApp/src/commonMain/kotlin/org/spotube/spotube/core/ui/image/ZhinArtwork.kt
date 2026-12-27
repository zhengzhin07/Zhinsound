// Zhinmusic • SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.core.ui.image

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Scale
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.Thumbnail
import org.spotube.spotube.core.audioplayer.QueueEntry

private val youtubeThumb = Regex("""^https://(?:i|i[1-4])\.ytimg\.com/vi(?:_webp)?/([a-zA-Z0-9_-]{11})/(?:default|mqdefault|hqdefault|sddefault|maxresdefault|[0123])\.(?:jpg|webp)$""")
private val sizedPicture = Regex("""^(https://(?:lh[1-6]\.googleusercontent\.com|yt3\.googleusercontent\.com|yt3\.ggpht\.com)/[^?#=]+)=((?:w\d+-h\d+|s\d+))([-a-zA-Z0-9]*)$""")

/** Only request public thumbnail sizes. Keep signed URLs intact and always keep an original fallback. */
internal fun detailedImageUrl(url: String): String {
    youtubeThumb.matchEntire(url)?.let { return "https://i.ytimg.com/vi/" + it.groupValues[1] + "/maxresdefault.jpg" }
    sizedPicture.matchEntire(url)?.let { match ->
        val (root, size, suffix) = match.destructured
        val pixels = size.drop(1).substringBefore('-').toIntOrNull() ?: return url
        if (pixels in 1..1199) return root + "=s1200" + suffix
    }
    return url
}

internal fun rankedCovers(art: List<Thumbnail>): List<String> {
    val originals = art.filter { it.url.isNotBlank() }
        .sortedByDescending { it.width.coerceAtLeast(0).toLong() * it.height.coerceAtLeast(0) }
        .map { it.url }.distinct()
    if (originals.isEmpty()) return emptyList()
    return (listOf(detailedImageUrl(originals.first())) + originals).distinct().take(5)
}

internal fun QueueEntry.coverSources(): List<Any> = when (this) {
    is QueueEntry.StreamingTrack -> rankedCovers(track.thumbnails.orEmpty() + track.album?.thumbnails.orEmpty())
    is QueueEntry.LocalTrack -> listOfNotNull(artworkModel)
}

/** Independent of the tiny image cached by the dock, and restricted to cover-sized decodes. */
@Composable
internal fun DetailedCover(
    sources: List<Any>, modifier: Modifier, crop: Boolean = false, onRatio: (Float) -> Unit = {}
) {
    val context = LocalPlatformContext.current
    var index by remember(sources) { mutableIntStateOf(0) }
    val candidate = sources.getOrNull(index) ?: return
    val request = remember(context, candidate) {
        ImageRequest.Builder(context).data(candidate).size(1440, 1440).scale(Scale.FIT).build()
    }
    key(request) {
        AsyncImage(model = request, contentDescription = null, modifier = modifier,
            contentScale = if (crop) ContentScale.Crop else ContentScale.Fit,
            filterQuality = FilterQuality.High,
            onSuccess = { state ->
                val image = state.result.image
                if (image.width > 0 && image.height > 0) {
                    if (maxOf(image.width, image.height) < 200 && index == 0 && sources.size > 1) index++
                    else onRatio(image.width.toFloat() / image.height)
                }
            },
            onError = { if (index < sources.lastIndex) index++ })
    }
}
