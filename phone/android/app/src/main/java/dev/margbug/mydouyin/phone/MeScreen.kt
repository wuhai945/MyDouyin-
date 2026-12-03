package dev.margbug.mydouyin.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.margbug.mydouyin.tv.core.Mode
import dev.margbug.mydouyin.tv.ui.AppViewModel
import dev.margbug.mydouyin.tv.ui.Load
import dev.margbug.mydouyin.tv.ui.theme.TvColors

/** 我的: per-platform accounts (QR login), playback settings and the core's remote-control URL. */
@Composable
fun MeScreen(vm: AppViewModel) {
    val settings = vm.settings
    var proxy by remember { mutableStateOf(settings.proxyUrl) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {

        SectionTitle("账号")
        Mode.entries.forEach { mode ->
            val status = vm.auth.modes[mode.id]
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(vm.modeInfo(mode).label, style = MaterialTheme.typography.bodyMedium, color = TvColors.text)
                    Text(
                        when {
                            status == null -> "免登录可看公开内容"
                            status.signedIn -> "已登录：${status.account}"
                            status.needsLogin -> "需要登录"
                            else -> "未登录"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TvColors.textDim,
                    )
                }
                if (status?.signedIn == true) {
                    TextButton(onClick = { vm.logout(mode) }) { Text("退出", color = Color(0xFFFF453A)) }
                } else {
                    TextButton(onClick = { vm.startLogin(mode) }) { Text("扫码登录") }
                }
            }
        }

        SectionTitle("播放")
        ToggleRow("自动连播下一集", settings.autoplayNext) { on -> vm.updateSettings { it.copy(autoplayNext = on) } }
        ToggleRow("跳过直播（视频流中的直播间）", settings.skipLive) { on -> vm.updateSettings { it.copy(skipLive = on) } }
        ToggleRow("弹幕", settings.danmakuEnabled) { on -> vm.updateSettings { it.copy(danmakuEnabled = on) } }
        ToggleRow("字幕", settings.subtitlesEnabled) { on -> vm.updateSettings { it.copy(subtitlesEnabled = on) } }
        ToggleRow("中英双语字幕", settings.subtitlesBilingual) { on -> vm.updateSettings { it.copy(subtitlesBilingual = on) } }
        ToggleRow("跳过片头片尾", settings.skipIntroOutro) { on -> vm.updateSettings { it.copy(skipIntroOutro = on) } }

        SectionTitle("TikTok 地区")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 6.dp)) {
            listOf("US", "JP", "KR", "TW", "SG", "HK").forEach { region ->
                val active = settings.tiktokRegion == region
                Text(
                    text = region,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) Color.White else TvColors.textDim,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) Color(0xFF25F4EE) else TvColors.surfaceHigh)
                        .clickable { vm.updateSettings { it.copy(tiktokRegion = region) } }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        SectionTitle("网络")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = proxy,
                onValueChange = { proxy = it },
                label = { Text("海外代理 http:// / socks5://") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { vm.updateSettings { it.copy(proxyUrl = proxy.trim()) } }) { Text("保存") }
        }
        Text(
            "抖音 / 红果 / B 站 / 人人视频始终直连；TikTok、YouTube 与影视走这里填的代理。",
            style = MaterialTheme.typography.labelSmall,
            color = TvColors.textFaint,
            modifier = Modifier.padding(top = 6.dp),
        )

        SectionTitle("内核")
        Text("版本 ${dev.margbug.mydouyin.phone.BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall, color = TvColors.textDim)
        if (vm.remoteWebUrl.isNotEmpty()) {
            Text(
                "手机遥控页：${vm.remoteWebUrl}",
                style = MaterialTheme.typography.labelSmall,
                color = TvColors.textDim,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Text(
            "数据全部留在本机：会话、历史与设置存在应用的私有目录，不上传任何遥测。",
            style = MaterialTheme.typography.labelSmall,
            color = TvColors.textFaint,
            modifier = Modifier.padding(top = 8.dp),
        )
        Box(Modifier.padding(bottom = 24.dp))
    }

    vm.login?.let { LoginDialog(vm, it.mode, it) }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TvColors.text)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun LoginDialog(vm: AppViewModel, mode: Mode, ui: dev.margbug.mydouyin.tv.ui.LoginUi) {
    AlertDialog(
        onDismissRequest = vm::closeLogin,
        title = { Text("${vm.modeInfo(mode).label} 扫码登录") },
        text = {
            when (val start = ui.start) {
                Load.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.padding(end = 12.dp))
                    Text("正在申请二维码…")
                }
                is Load.Failed -> Text(start.error.message)
                is Load.Ready -> Column {
                    Text(start.value.hint.ifEmpty { "用对应平台的手机客户端扫码确认" })
                    if (start.value.userCode.isNotEmpty()) {
                        Text(
                            "口令：${start.value.userCode}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    if (start.value.verificationUrl.isNotEmpty()) {
                        Text(start.value.verificationUrl, style = MaterialTheme.typography.labelSmall, color = TvColors.textDim)
                    }
                    Text(
                        ui.message.ifEmpty { "确认后这里会自动关闭" },
                        style = MaterialTheme.typography.labelSmall,
                        color = TvColors.textFaint,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = vm::closeLogin) { Text("关闭") } },
    )
}

/** Toast host shared by every phone screen. */
@Composable
fun PhoneToast(vm: AppViewModel) {
    val toast = vm.toast ?: return
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Text(
            text = toast.message,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            modifier = Modifier
                .padding(bottom = 96.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xE61C1C21))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}
