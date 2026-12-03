package dev.margbug.mydouyin.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import dev.margbug.mydouyin.tv.core.Aspect
import dev.margbug.mydouyin.tv.core.MediaCard
import dev.margbug.mydouyin.tv.core.Mode
import dev.margbug.mydouyin.tv.core.ModeInfo
import dev.margbug.mydouyin.tv.ui.theme.TvColors
import dev.margbug.mydouyin.tv.ui.theme.accentOf

/** Coil loader bound to the running core; null until the core is up. */
val LocalImageLoader = staticCompositionLocalOf<ImageLoader?> { null }

/** Turns a card's cover into the URL to load (through the core's image proxy). */
val LocalCoverUrl = staticCompositionLocalOf<(MediaCard) -> String> { { it.cover } }

@Composable
fun PhoneCover(
    url: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f,
) {
    val loader = LocalImageLoader.current
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(TvColors.surfaceHigh)) {
        // The core's loader carries the Bearer token for /api/v1/image; before the core is up
        // there is nothing to load yet, but fall back to Coil's singleton so the call stays valid.
        if (url.isNotEmpty()) {
            if (loader != null) {
                AsyncImage(
                    model = url,
                    imageLoader = loader,
                    contentDescription = null,
                    contentScale = contentScale,
                    alpha = alpha,
                    filterQuality = FilterQuality.Low,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = contentScale,
                    alpha = alpha,
                    filterQuality = FilterQuality.Low,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

/** Phone card widths: two landscape cards or three portrait cards across a 360–430 dp screen. */
fun phoneCardWidth(aspect: Aspect): Dp = when (aspect) {
    Aspect.LANDSCAPE -> 168.dp
    Aspect.POSTER -> 112.dp
    Aspect.PORTRAIT -> 120.dp
    Aspect.VERTICAL -> 132.dp
}

/**
 * One tappable poster. [onOpen] is the plain tap (play / detail, decided by the core's card kind),
 * [onLong] opens the detail sheet for any card.
 */
@Composable
fun PhoneCard(
    card: MediaCard,
    modifier: Modifier = Modifier,
    width: Dp = phoneCardWidth(card.aspect),
    onOpen: () -> Unit,
    onLong: (() -> Unit)? = null,
) {
    val cover = LocalCoverUrl.current(card)
    Column(
        modifier
            .width(width)
            .clickable(onClick = onOpen),
    ) {
        Box {
            PhoneCover(
                url = cover,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(card.aspect.ratio),
            )
            if (card.isLive) {
                Badge("直播", Color(0xFFFE2C55), Modifier.align(Alignment.TopStart).padding(6.dp))
            }
            if (card.badge.isNotEmpty()) {
                Badge(card.badge, Color(0xCC000000), Modifier.align(Alignment.BottomEnd).padding(6.dp))
            }
            if (card.progressSec > 0 && card.durationSec > 0) {
                val fraction = (card.progressSec.toFloat() / card.durationSec).coerceIn(0f, 1f)
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0x66000000)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fraction)
                            .height(3.dp)
                            .background(Color(0xFFFE2C55)),
                    )
                }
            }
        }
        Text(
            text = card.title,
            style = MaterialTheme.typography.bodyMedium,
            color = TvColors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        val meta = card.subtitle.ifEmpty { card.author }
        if (meta.isNotEmpty()) {
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = TvColors.textDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun Badge(text: String, background: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/** Mode switcher: the seven brands the desktop client integrates, tinted by their accent. */
@Composable
fun ModeChips(
    modes: List<ModeInfo>,
    current: Mode,
    onSelect: (Mode) -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.lazy.LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
    ) {
        items(modes.size) { i ->
            val info = modes[i]
            val accent = accentOf(info.id, info)
            val active = info.id == current
            Text(
                text = info.label,
                style = MaterialTheme.typography.labelLarge,
                fontSize = 14.sp,
                color = if (active) Color.White else TvColors.textDim,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (active) accent else TvColors.surfaceHigh)
                    .clickable { onSelect(info.id) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = TvColors.text,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

/** Full-bleed message for a page that has nothing to show yet. */
@Composable
fun PhoneMessage(title: String, detail: String = "", action: (@Composable () -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = TvColors.text)
        if (detail.isNotEmpty()) {
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = TvColors.textDim,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        if (action != null) Box(Modifier.padding(top = 16.dp)) { action() }
    }
}

/** The gradient the desktop client puts under a hero card. */
val HeroScrim = Brush.verticalGradient(
    colors = listOf(Color.Transparent, Color(0xE6000000)),
)
