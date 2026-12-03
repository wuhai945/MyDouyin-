package dev.margbug.mydouyin.phone

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import dev.margbug.mydouyin.tv.ui.AppViewModel
import dev.margbug.mydouyin.tv.ui.theme.TvColors
import kotlinx.coroutines.delay

/**
 * Phone player: the same Media3 session the TV shell uses, drawn edge to edge with a tap-to-toggle
 * chrome. Double tap seeks ±10 s, the bottom drawer holds quality, speed and episodes.
 */
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(vm: AppViewModel) {
    val playback = vm.playback
    val session = playback.session ?: return
    var chrome by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(playback.session?.sessionId) {
        while (true) {
            if (!dragging) positionMs = playback.positionMs()
            delay(500)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { chrome = !chrome },
                    onDoubleTap = { offset ->
                        val back = offset.x < size.width / 2f
                        playback.seekBy(if (back) -10 else 10)
                    },
                )
            },
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                }
            },
            update = { view -> if (view.player !== playback.player) view.player = playback.player },
            modifier = Modifier.fillMaxSize(),
        )

        if (playback.buffering || playback.error != null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (playback.error != null) {
                    Text(playback.error!!, color = TvColors.text, style = MaterialTheme.typography.bodyMedium)
                } else {
                    CircularProgressIndicator(color = Color.White)
                }
            }
        }

        AnimatedVisibility(visible = chrome, enter = fadeIn(), exit = fadeOut()) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0x99000000))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = vm::closePlayer) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                    }
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                    Text(session.author, style = MaterialTheme.typography.labelSmall, color = TvColors.textDim, maxLines = 1)
                }
                Box(Modifier.weight(1f))
                Column(Modifier.background(Color(0xB3000000)).padding(12.dp)) {
                    if (!session.isLive) {
                        val duration = playback.durationMs().coerceAtLeast(1L)
                        Slider(
                            value = if (dragging) dragValue else (positionMs.toFloat() / duration).coerceIn(0f, 1f),
                            onValueChange = {
                                dragging = true
                                dragValue = it
                            },
                            onValueChangeFinished = {
                                dragging = false
                                playback.player?.seekTo((dragValue * duration).toLong())
                            },
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatTime(if (dragging) (dragValue * duration).toLong() else positionMs), color = TvColors.textDim, style = MaterialTheme.typography.labelSmall)
                            Text(formatTime(duration), color = TvColors.textDim, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { playback.seekBy(-10) }) {
                            Icon(Icons.Filled.Replay10, contentDescription = "后退 10 秒", tint = Color.White)
                        }
                        IconButton(onClick = playback::togglePlayPause, modifier = Modifier.size(56.dp)) {
                            Icon(
                                if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "播放/暂停",
                                tint = Color.White,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                        IconButton(onClick = { playback.seekBy(10) }) {
                            Icon(Icons.Filled.Forward10, contentDescription = "前进 10 秒", tint = Color.White)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                        session.qualities.take(4).forEach { q ->
                            Chip(q.label, q.id == session.qualities.firstOrNull { it.active }?.id) { vm.switchQuality(q.id) }
                        }
                        Chip("${playback.speed}x", false) {
                            val next = when (playback.speed) {
                                1f -> 1.25f
                                1.25f -> 1.5f
                                1.5f -> 2f
                                else -> 1f
                            }
                            playback.setPlaybackSpeed(next)
                        }
                    }
                    if (session.episodes.size > 1) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            items(session.episodes.size) { i ->
                                val ep = session.episodes[i]
                                Chip(ep.title.ifEmpty { ep.index.toString() }, ep.index == session.currentEpisodeIndex) {
                                    vm.playEpisode(ep.index)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Chip(text: String, active: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = if (active) Color.White else TvColors.textDim,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) Color(0xFFFE2C55) else Color(0x33FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
