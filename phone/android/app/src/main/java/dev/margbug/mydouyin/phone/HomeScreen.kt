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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.margbug.mydouyin.tv.core.Aspect
import dev.margbug.mydouyin.tv.core.ChannelKind
import dev.margbug.mydouyin.tv.core.ChannelTab
import dev.margbug.mydouyin.tv.core.FeedPage
import dev.margbug.mydouyin.tv.core.MediaCard
import dev.margbug.mydouyin.tv.ui.AppViewModel
import dev.margbug.mydouyin.tv.ui.FeedState
import dev.margbug.mydouyin.tv.ui.Load
import dev.margbug.mydouyin.tv.ui.valueOrNull
import dev.margbug.mydouyin.tv.ui.theme.TvColors

/**
 * Phone home: mode chips, channel chips and the feed the core renders for that channel —
 * shelves, a grid, a vertical short feed or a live list, all as one scrolling column.
 */
@Composable
fun HomeScreen(vm: AppViewModel) {
    Column(Modifier.fillMaxSize()) {
        ModeChips(
            modes = vm.modes,
            current = vm.mode,
            onSelect = vm::selectMode,
            modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
        )
        ChannelChips(vm)
        val channel = vm.channelId
        val feed = channel?.let { vm.feeds[vm.feedKey(vm.mode, it)] }
        when (val load = feed?.load) {
            null, Load.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TvColors.text)
            }
            is Load.Failed -> PhoneMessage("加载失败", load.error.message) {
                androidx.compose.material3.Button(onClick = vm::reloadFeed) { Text("重试") }
            }
            is Load.Ready -> FeedBody(vm, load.value, feed)
        }
    }
}

@Composable
private fun ChannelChips(vm: AppViewModel) {
    val channels = vm.channels.valueOrNull ?: return
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        items(channels.size) { i ->
            val tab: ChannelTab = channels[i]
            val active = tab.id == vm.channelId
            Text(
                text = tab.title,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) Color.White else TvColors.textDim,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (active) TvColors.surfaceHigh else Color.Transparent)
                    .clickable { vm.selectChannel(tab) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun FeedBody(vm: AppViewModel, page: FeedPage, state: FeedState) {
    val channel = vm.channelId ?: return
    val feedKey = vm.feedKey(vm.mode, channel)
    val grid = rememberLazyGridState()
    val endReached by remember {
        derivedStateOf {
            val last = grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= grid.layoutInfo.totalItemsCount - 6
        }
    }
    LaunchedEffect(endReached) {
        if (endReached && page.hasMore && !state.loadingMore) vm.loadMore(vm.mode, channel)
    }

    LazyVerticalGrid(
        state = grid,
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        page.hero?.let { hero ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                HeroCard(hero) { vm.openCard(hero, page.items, feedKey) }
            }
        }
        if (page.filters.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                FilterRow(vm, page, state)
            }
        }
        page.shelves.forEach { shelf ->
            item(span = { GridItemSpan(maxLineSpan) }) { SectionTitle(shelf.title) }
            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(shelf.items.size) { i ->
                        val card = shelf.items[i]
                        PhoneCard(
                            card = card,
                            width = phoneCardWidth(if (shelf.aspect == Aspect.LANDSCAPE) card.aspect else shelf.aspect),
                            onOpen = { vm.openCard(card, shelf.items, feedKey) },
                            onLong = { vm.openDetail(card) },
                        )
                    }
                }
            }
        }
        itemsIndexed(page.items) { _, card ->
            PhoneCard(
                card = card,
                width = phoneCardWidth(card.aspect),
                onOpen = { vm.openCard(card, page.items, feedKey) },
                onLong = { vm.openDetail(card) },
            )
        }
        if (state.loadingMore) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = TvColors.text)
                }
            }
        }
    }
}

@Composable
private fun HeroCard(card: MediaCard, onClick: () -> Unit) {
    val cover = LocalCoverUrl.current(card)
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        PhoneCover(cover, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(HeroScrim))
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            Text(
                card.title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOf(card.badge, card.subtitle, card.author).filter { it.isNotEmpty() }.joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(meta, style = MaterialTheme.typography.labelSmall, color = Color(0xFFD4D4D8), maxLines = 1)
            }
        }
    }
}

@Composable
private fun FilterRow(vm: AppViewModel, page: FeedPage, state: FeedState) {
    // Flattened so one LazyRow can hold every group's options: chips scroll sideways on a phone.
    val chips = page.filters.flatMap { group ->
        group.options.map { option -> Triple(group.key, option.label, option.value) }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(chips.size) { i ->
            val (key, label, value) = chips[i]
            val active = state.filter[key] == value
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) Color.White else TvColors.textDim,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (active) TvColors.surfaceHigh else Color.Transparent)
                    .clickable { vm.setFilter(key, value) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

