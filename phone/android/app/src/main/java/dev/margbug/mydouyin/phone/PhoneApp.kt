package dev.margbug.mydouyin.phone

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.margbug.mydouyin.tv.remote.RemoteState
import dev.margbug.mydouyin.tv.ui.AppViewModel
import dev.margbug.mydouyin.tv.ui.CoreUi
import dev.margbug.mydouyin.tv.ui.theme.TvColors
import dev.margbug.mydouyin.tv.ui.theme.accentOf

private enum class PhoneTab(val label: String, val icon: ImageVector) {
    HOME("首页", Icons.Filled.Home),
    SEARCH("搜索", Icons.Filled.Search),
    HISTORY("历史", Icons.Filled.History),
    ME("我的", Icons.Filled.Person),
}

/**
 * Phone shell: bottom navigation for the four panes, the mode chips inside 首页, and the detail /
 * player / short-feed layers stacked above it. Everything talks to the same [AppViewModel] the
 * Android TV shell uses — only the rendering and the input model change.
 */
@Composable
fun PhoneApp(vm: AppViewModel) {
    val accent = accentOf(vm.mode, vm.modeInfo())
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            background = TvColors.ground,
            onBackground = TvColors.text,
            surface = TvColors.surface,
            onSurface = TvColors.text,
        ),
    ) {
        CompositionLocalProvider(
            LocalImageLoader provides vm.imageLoader,
            LocalCoverUrl provides vm::coverUrl,
        ) {
            Box(Modifier.fillMaxSize().background(TvColors.ground)) {
                when (val core = vm.core) {
                    CoreUi.Starting -> PhoneMessage("正在启动内核…", "第一次启动会初始化本地服务")
                    is CoreUi.Missing -> PhoneMessage(
                        "这个安装包没有带内核",
                        "缺少 libmydouyin_core.so。用 scripts/build-android-phone.sh 重新打包后再装。\n${core.reason}",
                    ) { androidx.compose.material3.TextButton(onClick = vm::startCore) { Text("重试") } }
                    is CoreUi.Failed -> PhoneMessage("内核启动失败", core.message) {
                        androidx.compose.material3.TextButton(onClick = vm::startCore) { Text("重试") }
                    }
                    CoreUi.Ready -> ReadyShell(vm)
                }
                PhoneToast(vm)
            }
        }
    }
}

@Composable
private fun ReadyShell(vm: AppViewModel) {
    var tab by rememberSaveable { mutableStateOf(PhoneTab.HOME) }
    val playerUp = vm.playback.session != null && vm.remote is RemoteState.LongPlayer
    val shortUp = vm.shortQueue != null && vm.remote is RemoteState.ShortFeed
    val detail = vm.detail

    // Back unwinds one layer at a time: player → short feed → detail → non-home tab → system.
    BackHandler(enabled = playerUp || shortUp || detail != null || tab != PhoneTab.HOME) {
        when {
            playerUp -> vm.closePlayer()
            shortUp -> vm.closePlayer()
            detail != null -> vm.closeDetail()
            else -> tab = PhoneTab.HOME
        }
    }

    Scaffold(
        containerColor = TvColors.ground,
        bottomBar = {
            NavigationBar(containerColor = TvColors.surface, tonalElevation = 0.dp) {
                PhoneTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                PhoneTab.HOME -> HomeScreen(vm)
                PhoneTab.SEARCH -> SearchScreen(vm)
                PhoneTab.HISTORY -> HistoryScreen(vm)
                PhoneTab.ME -> MeScreen(vm)
            }
        }
    }

    if (detail != null) DetailPage(vm, detail)
    if (shortUp) ShortFeedScreen(vm)
    if (playerUp) PlayerScreen(vm)
}

/** Small status row used while the core boots. */
@Composable
fun StatusRow(text: String) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, color = TvColors.textDim, style = MaterialTheme.typography.bodyMedium)
    }
}
