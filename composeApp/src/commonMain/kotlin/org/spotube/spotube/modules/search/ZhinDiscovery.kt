package org.spotube.spotube.modules.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.plugin_interfaces.plugin_apis.metadata.browse.MetadataBrowseItem
import org.spotube.spotube.core.ui.component.*
import org.spotube.spotube.core.ui.image.artworkModel
import org.spotube.spotube.core.ui.image.asArtworkModel
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.modules.home.HomeScreenState
import org.spotube.spotube.modules.home.HomeScreenViewModel
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset
import org.spotube.spotube.resources.iconsax.*
import spotube.composeapp.generated.resources.*

@Composable
internal fun ZhinSearchField(
    query: String, edit: (String) -> Unit, recent: List<String>,
    choose: (String) -> Unit, clearHistory: () -> Unit
) {
    val ink = AppTheme.colors.onSurface
    val hint = stringResource(Res.string.search_placeholder)
    val focus = LocalFocusManager.current
    ZhinGlass(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            AppIcon(Iconsax.IconsaxSearch, null, tint = ink, modifier = Modifier.size(21.dp))
            BasicTextField(
                value = query, onValueChange = edit, singleLine = true,
                textStyle = TextStyle(fontSize = 16.sp, color = ink),
                cursorBrush = SolidColor(ink),
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                decorationBox = { inner ->
                    Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text(hint, color = ink.copy(alpha = .74f),
                            fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        inner()
                    }
                })
            if (query.isNotEmpty()) ZhinAction(Iconsax.IconsaxCloseSquare, stringResource(Res.string.zhin_clear)) {
                edit("")
            }
        }
    }
    if (recent.isNotEmpty()) {
        LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { ZhinAction(Iconsax.IconsaxTrash, stringResource(Res.string.search_clear_history), onClick = clearHistory) }
            items(recent.size) { index ->
                Text(recent[index], color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 225.dp).clip(RoundedCornerShape(22.dp))
                        .background(ink.copy(alpha = .1f)).clickable(role = Role.Button) {
                            focus.clearFocus()
                            choose(recent[index])
                        }.padding(horizontal = 15.dp, vertical = 12.dp))
            }
        }
    }
}

private val swatches = listOf(0xFFB51668, 0xFF006960, 0xFF374CA5, 0xFF7034A7,
    0xFF804569, 0xFF8C3A1B, 0xFF545E00, 0xFF88253C)

private fun MetadataBrowseItem.cover(): Any? = when (this) {
    is MetadataBrowseItem.Track -> data.artworkModel()
    is MetadataBrowseItem.Playlist -> data.thumbnails.asArtworkModel()
    is MetadataBrowseItem.Artist -> data.thumbnails.asArtworkModel()
    is MetadataBrowseItem.Album -> data.thumbnails.asArtworkModel()
    is MetadataBrowseItem.User -> null
}

@Composable
internal fun ZhinDiscovery(choose: (String) -> Unit) {
    val browse: HomeScreenViewModel = koinViewModel()
    val state by browse.uiState.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val appearance = LocalZhin.current
    val current = state
    when (current) {
        HomeScreenState.Loading -> SearchLoadingIndicator(modifier = Modifier.fillMaxSize())
        is HomeScreenState.Error -> ErrorDisplay(errorMessage = current.message, onRetry = browse::refresh)
        is HomeScreenState.Data -> {
            val categories = remember(current) {
                val sections = current.selectedGenreId?.let { current.browseSections[it] }.orEmpty()
                val art = current.featuredItems.mapNotNull { it.cover() }
                buildList<Pair<String, Any?>> {
                    current.genres.forEachIndexed { index, genre ->
                        add(genre.name to art.getOrNull(index))
                    }
                    sections.forEach { section ->
                        add(section.title to section.items.firstNotNullOfOrNull { it.cover() })
                    }
                }.filter { it.first.isNotBlank() }.distinctBy { it.first.lowercase() }
            }
            LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp,
                    bottom = 20.dp + LocalAppShellBottomInset.current),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(stringResource(if (categories.isEmpty()) Res.string.zhin_empty else Res.string.zhin_browse),
                        fontWeight = FontWeight.Bold, color = AppTheme.colors.onSurface,
                        fontSize = if (categories.isEmpty()) 16.sp else 21.sp)
                }
                itemsIndexed(categories, key = { _, pair -> pair.first }) { index, (name, image) ->
                    val color = Color(swatches[index % swatches.size])
                    Box(Modifier.fillMaxWidth().heightIn(min = 96.dp).clip(RoundedCornerShape(17.dp))
                        .background(Brush.linearGradient(listOf(color, Color(0xFF191427))))
                        .clickable(role = Role.Button) {
                            appearance?.feedback()
                            focus.clearFocus()
                            choose(name)
                        }) {
                        Box(Modifier.align(Alignment.CenterEnd).offset(x = 12.dp, y = 8.dp).rotate(17f)
                            .size(65.dp).clip(RoundedCornerShape(10.dp)).background(color),
                            contentAlignment = Alignment.Center) {
                            if (image != null) AsyncImage(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            else AppIcon(Iconsax.IconsaxMusic, null, tint = Color.White.copy(alpha = .58f),
                                modifier = Modifier.size(32.dp))
                        }
                        Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                            lineHeight = 20.sp, maxLines = 3, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 12.dp, top = 12.dp, end = 52.dp, bottom = 12.dp))
                    }
                }
            }
        }
    }
}
