package dev.margbug.mydouyin.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.margbug.mydouyin.tv.core.MediaCard
import dev.margbug.mydouyin.tv.ui.AppViewModel
import dev.margbug.mydouyin.tv.ui.Load
import dev.margbug.mydouyin.tv.ui.theme.TvColors

/** Search across every source: the core returns one section per platform. */
@Composable
fun SearchScreen(vm: AppViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    val search = vm.search
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("搜索抖音 / 红果 / B 站 / YouTube…", color = TvColors.textFaint) },
            trailingIcon = {
                TextButton(onClick = { vm.submitSearch(query) }) { Text("搜索") }
            },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { vm.submitSearch(query) }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        val recent = (search.suggest.recent + search.suggest.hot).distinct().take(12)
        if (recent.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                items(recent.size) { i ->
                    val word = recent[i]
                    Text(
                        text = word,
                        style = MaterialTheme.typography.labelMedium,
                        color = TvColors.textDim,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(TvColors.surfaceHigh)
                            .clickable {
                                query = word
                                vm.submitSearch(word)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
        when (val results = search.results) {
            null -> PhoneMessage("搜索七个平台", "输入关键词，回车或点「搜索」")
            Load.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = TvColors.text)
            }
            is Load.Failed -> PhoneMessage("搜索失败", results.error.message)
            is Load.Ready -> ResultGrid(vm, results.value.sections.flatMap { section -> section.items.map { section.label to it } })
        }
    }
}

@Composable
private fun ResultGrid(vm: AppViewModel, rows: List<Pair<String, MediaCard>>) {
    if (rows.isEmpty()) {
        PhoneMessage("没有结果", "换个关键词试试")
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("${rows.size} 个结果", style = MaterialTheme.typography.labelMedium, color = TvColors.textDim)
        }
        itemsIndexed(rows) { _, row ->
            val (_, card) = row
            PhoneCard(
                card = card,
                width = phoneCardWidth(card.aspect),
                onOpen = { vm.openCard(card, rows.map { it.second }) },
                onLong = { vm.openDetail(card) },
            )
        }
    }
}

/** Watch history across all seven modes, with swipe-free per-row delete. */
@Composable
fun HistoryScreen(vm: AppViewModel) {
    LaunchedEffect(Unit) { vm.refreshHistory() }
    when (val load = vm.history) {
        Load.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = TvColors.text)
        }
        is Load.Failed -> PhoneMessage("历史加载失败", load.error.message) {
            TextButton(onClick = vm::refreshHistory) { Text("重试") }
        }
        is Load.Ready -> {
            if (load.value.isEmpty()) {
                PhoneMessage("还没有观看记录", "看过的视频会出现在这里，可跨七个平台续播")
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(load.value) { _, card ->
                        Column {
                            PhoneCard(
                                card = card,
                                width = phoneCardWidth(card.aspect),
                                onOpen = { vm.openCard(card, load.value) },
                                onLong = { vm.deleteHistory(card) },
                            )
                            Text(
                                "删除",
                                style = MaterialTheme.typography.labelSmall,
                                color = TvColors.textFaint,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .clickable { vm.deleteHistory(card) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Long-press menu stand-in: a small inline action row under a card. */
@Composable
fun CardActions(onDetail: () -> Unit, onDelete: (() -> Unit)? = null) {
    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("详情", style = MaterialTheme.typography.labelSmall, color = TvColors.textDim, modifier = Modifier.clickable(onClick = onDetail))
        if (onDelete != null) {
            Text("删除", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF453A), modifier = Modifier.clickable(onClick = onDelete))
        }
    }
}
