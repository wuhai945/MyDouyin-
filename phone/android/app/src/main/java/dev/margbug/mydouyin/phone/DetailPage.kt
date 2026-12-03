package dev.margbug.mydouyin.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.margbug.mydouyin.tv.core.Detail
import dev.margbug.mydouyin.tv.core.InteractAction
import dev.margbug.mydouyin.tv.ui.AppViewModel
import dev.margbug.mydouyin.tv.ui.DetailUi
import dev.margbug.mydouyin.tv.ui.Load
import dev.margbug.mydouyin.tv.ui.theme.TvColors

/**
 * Phone detail page: poster header, play / resume, routes, episode grid, related shelf.
 * The desktop client shows this as a right-hand sheet; on a phone it is a full page.
 */
@Composable
fun DetailPage(vm: AppViewModel, ui: DetailUi) {
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        Header(vm, ui)
        when (val load = ui.load) {
            Load.Loading -> Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TvColors.text)
            }
            is Load.Failed -> PhoneMessage("详情加载失败", load.error.message) {
                Button(onClick = { vm.openDetail(ui.card) }) { Text("重试") }
            }
            is Load.Ready -> Body(vm, ui, load.value)
        }
    }
}

@Composable
private fun Header(vm: AppViewModel, ui: DetailUi) {
    val card = ui.card
    Row(Modifier.fillMaxWidth().padding(16.dp)) {
        PhoneCover(
            url = LocalCoverUrl.current(card),
            modifier = Modifier.size(width = 108.dp, height = 152.dp),
            contentScale = ContentScale.Crop,
        )
        Column(Modifier.padding(start = 14.dp)) {
            Text(card.title, style = MaterialTheme.typography.titleLarge, color = TvColors.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
            val meta = listOf(card.author, card.badge).filter { it.isNotEmpty() }.joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(meta, style = MaterialTheme.typography.labelMedium, color = TvColors.textDim, modifier = Modifier.padding(top = 6.dp))
            }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val detail = (ui.load as? Load.Ready<Detail>)?.value
                val resumeAt = detail?.resumeEpisodeIndex ?: 0
                Button(onClick = { vm.playFromDetail(if (resumeAt > 0) resumeAt else 0, resumeAt > 0) }) {
                    Text(if ((detail?.resumePositionSec ?: 0) > 0) "继续播放" else "播放")
                }
                TextButton(onClick = vm::closeDetail) { Text("返回", color = TvColors.textDim) }
            }
        }
    }
}

@Composable
private fun Body(vm: AppViewModel, ui: DetailUi, detail: Detail) {
    val card = ui.card
    val route = detail.routes.firstOrNull { it.id == ui.routeId } ?: detail.routes.firstOrNull()
    val actions = listOfNotNull(
        if (detail.canFollow) Triple("关注", if (detail.followed) "已关注" else "关注", InteractAction.FOLLOW) else null,
        if (detail.canCollect) Triple("收藏", if (detail.collected) "已收藏" else "收藏", InteractAction.COLLECT) else null,
    )
    if (actions.isNotEmpty()) {
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            actions.forEach { (label, _, action) ->
                val on = when (action) {
                    InteractAction.FOLLOW -> detail.followed
                    InteractAction.COLLECT -> detail.collected
                    else -> false
                }
                Text(
                    text = label + if (on) " ✓" else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (on) Color.White else TvColors.textDim,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (on) Color(0xFFFE2C55) else TvColors.surfaceHigh)
                        .clickable { vm.toggleDetailAction(action) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }

    if (detail.tags.isNotEmpty() || detail.year.isNotEmpty() || detail.area.isNotEmpty()) {
        Text(
            text = (listOf(detail.year, detail.area) + detail.tags).filter { it.isNotEmpty() }.joinToString(" · "),
            style = MaterialTheme.typography.labelMedium,
            color = TvColors.textDim,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
    if (detail.description.isNotEmpty()) {
        Text(
            text = detail.description,
            style = MaterialTheme.typography.bodySmall,
            color = TvColors.textDim,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    if (detail.routes.size > 1) {
        LazyRow(
            modifier = Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            items(detail.routes.size) { i ->
                val r = detail.routes[i]
                val active = r.id == route?.id
                Text(
                    text = r.name.ifEmpty { "线路 ${i + 1}" },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) Color.White else TvColors.textDim,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) TvColors.surfaceHigh else Color.Transparent)
                        .clickable { vm.selectRoute(r.id) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }

    val episodes = route?.episodes.orEmpty()
    if (episodes.isNotEmpty()) {
        SectionTitle("选集")
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().height(((episodes.size + 4) / 5 * 46).dp.coerceAtMost(360.dp)),
        ) {
            itemsIndexed(episodes) { _, ep ->
                val current = ep.index == detail.resumeEpisodeIndex
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (current) Color(0xFFFE2C55) else TvColors.surfaceHigh)
                        .clickable { vm.playFromDetail(ep.index, resume = true) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(ep.title.ifEmpty { ep.index.toString() }, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }

    if (detail.related.isNotEmpty()) {
        SectionTitle("相关推荐")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
            items(detail.related.size) { i ->
                val rel = detail.related[i]
                PhoneCard(
                    card = rel,
                    width = phoneCardWidth(rel.aspect),
                    onOpen = { vm.openDetail(rel) },
                )
            }
        }
    }
    Box(Modifier.height(24.dp))
}
