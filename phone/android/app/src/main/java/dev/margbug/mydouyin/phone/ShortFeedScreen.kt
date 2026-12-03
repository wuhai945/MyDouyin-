package dev.margbug.mydouyin.phone

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import dev.margbug.mydouyin.tv.core.InteractAction
import dev.margbug.mydouyin.tv.core.MediaCard
import dev.margbug.mydouyin.tv.ui.AppViewModel
import dev.margbug.mydouyin.tv.ui.theme.TvColors

/**
 * Vertical short-video stage (抖音 / 红果 / TikTok): one page per card, the ExoPlayer lives on the
 * current page only, and a settled swipe tells the view model to play the next one.
 */
@OptIn(UnstableApi::class)
@Composable
fun ShortFeedScreen(vm: AppViewModel) {
    val queue = vm.shortQueue ?: return
    val pager = rememberPagerState(initialPage = queue.index) { queue.cards.size }
    LaunchedEffect(pager.settledPage) { vm.phoneShortTo(pager.settledPage) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        VerticalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            val card = queue.cards.getOrNull(page) ?: return@VerticalPager
            Box(Modifier.fillMaxSize()) {
                PhoneCover(
                    url = LocalCoverUrl.current(card),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    alpha = 0.35f,
                )
                if (page == queue.index) {
                    AndroidView(
                        factory = { ctx -> PlayerView(ctx).apply { useController = false } },
                        update = { view -> if (view.player !== vm.playback.player) view.player = vm.playback.player },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Caption(vm, card, Modifier.align(Alignment.BottomStart))
            }
        }
        Icon(
            Icons.Filled.ArrowBack,
            contentDescription = "返回",
            tint = Color.White,
            modifier = Modifier
                .padding(12.dp)
                .size(32.dp)
                .clip(CircleShape)
                .background(Color(0x66000000))
                .clickable { vm.closePlayer() }
                .padding(6.dp),
        )
        if (vm.playback.buffering) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White)
            }
        }
        ActionRail(vm, Modifier.align(Alignment.CenterEnd).padding(end = 10.dp))
    }
}

@Composable
private fun Caption(vm: AppViewModel, card: MediaCard, modifier: Modifier = Modifier) {
    Column(modifier.padding(16.dp).fillMaxWidth(0.78f)) {
        Text("@${card.author}", style = MaterialTheme.typography.titleSmall, color = Color.White)
        if (card.title.isNotEmpty()) {
            Text(
                card.title,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFE4E4E7),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        val session = vm.playback.session
        if (session != null && session.episodes.size > 1) {
            Text(
                "第 ${session.currentEpisodeIndex + 1} / ${session.episodes.size} 集 · 上滑下一集",
                style = MaterialTheme.typography.labelSmall,
                color = TvColors.textDim,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun ActionRail(vm: AppViewModel, modifier: Modifier = Modifier) {
    val actions = vm.playback.session?.actions
    Column(modifier, verticalArrangement = Arrangement.spacedBy(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        RailButton(
            icon = Icons.Filled.Favorite,
            label = actions?.likeCount?.toString().orEmpty(),
            active = actions?.liked == true,
        ) { vm.interact(InteractAction.LIKE) }
        RailButton(
            icon = Icons.Filled.Comment,
            label = actions?.commentCount?.toString().orEmpty(),
            active = false,
        ) { vm.loadComments() }
        RailButton(
            icon = Icons.Filled.Star,
            label = "",
            active = actions?.collected == true,
        ) { vm.interact(InteractAction.COLLECT) }
    }
}

@Composable
private fun RailButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (active) Color(0xFFFE2C55) else Color.White,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(0x55000000))
                .clickable(onClick = onClick)
                .padding(6.dp),
        )
        if (label.isNotEmpty()) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.width(40.dp))
        }
    }
}
