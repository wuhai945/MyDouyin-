# 把 MyDouyin 移植成手机 App：可行性与落地方案

> 结论先说：**能移植，而且这个仓库已经把最难的一半做完了。**
> `tv/android` 里已经有一套「Go 内核编成 `.so` + JNI + Kotlin/Compose 客户端 + Media3 播放」的完整 Android 实现，
> 手机版不是从零写 Android 客户端，而是**同一套内核 + 换一层手机 UI**。
> 本目录（`phone/android`）就是按这个思路落出来的手机端骨架。

---

## 1. 为什么能移植：桌面版的结构天生适合拆成「内核 + 客户端」

| 层 | 桌面版（现状） | Android TV 版（仓库已有） | 手机版（本目录） |
|---|---|---|---|
| 业务 / 网络 / 签名 / 解析 | `internal/**`（Go） | 同一份 Go，编成 `libmydouyin_core.so`（`cmd/tvcore`） | **完全复用，一行不改** |
| 进程内接口 | 直接调用 | JNI 三个函数：`startCore / stopCore / trimMemory` | **完全复用**（包名仍是 `dev.margbug.mydouyin.tv.core`，JNI 符号不用改） |
| 传输 | 进程内 | 本机 HTTP + WebSocket + Bearer token（`docs/tv-core-contract.md`） | 同一份契约 |
| 渲染 | MyGo（Gio）自绘 | Jetpack Compose（TV 版，D-pad 焦点） | Compose（手机版，触摸/竖屏/底部导航） |
| 播放 | AVFoundation / Media Foundation / GStreamer | Android Media3（ExoPlayer） | 同一份 Media3 代码 |

关键点：**桌面版的 UI 只依赖内核暴露的 JSON 契约**，所以「换壳」不涉及任何平台逻辑重写。
抖音 `a_bogus`、红果 `x-medusa`/CENC 解密、B 站 WBI、YouTube SABR、TVBox 解码器这些真正的脏活全在 Go 里，
编译成 `.so` 后手机和电视跑的是同一份。

## 2. 复用 / 重写清单（本目录实际怎么做的）

### 2.1 原样复用（复制进 `phone/android`，包名不改）

| 文件 | 作用 |
|---|---|
| `tv/core/CoreBridge.kt` | JNI 入口，类名/包名必须一字不动，否则 `Java_dev_margbug_mydouyin_tv_core_CoreBridge_*` 找不到 |
| `tv/core/CoreRuntime.kt` | 起停内核、解析 `startCore` 返回的 `apiBaseUrl/token` |
| `tv/core/CoreClient.kt` | 全部 `/api/v1/*` 调用（feed / detail / play / search / history / settings / auth…） |
| `tv/core/Models.kt` | 契约模型（`MediaCard` / `PlaySession` / `TvSettings`…） |
| `tv/core/Events.kt`、`NativeReverseBridge.kt` | 事件流与系统代理回传 |
| `tv/player/PlaybackController.kt` | ExoPlayer 会话、进度上报、弹幕/字幕加载、清晰度切换 |
| `tv/player/Danmaku.kt`、`Subtitles.kt` | 弹幕调度与字幕轨 |
| `tv/image/CoverImages.kt` | Coil + HEIC 解码 + 走内核图片代理（防盗链/加密封面） |
| `tv/remote/RemoteMachine.kt` | 遥控状态机（手机版只借它的 `UiIntent`/`RemoteState` 表达「当前在哪一层」） |
| `tv/ui/AppViewModel.kt` | **整套界面状态与业务编排**（1000+ 行）：起内核、模式切换、频道、分页、播放、搜索、历史、设置、扫码登录 |

> `AppViewModel` 是 TV 版和手机版共享的大脑。手机版只在它末尾加了 5 个薄封装
> （`phoneShortTo / phoneShortNext / phoneShortPrev / phoneEpisodeStep / closeDetail / closePlayer`），
> 因为原来的 `shortStep`、`episodeStep` 是 private，触摸 UI 需要能直接调。

### 2.2 手机版重写（`dev.margbug.mydouyin.phone`）

| 文件 | 内容 |
|---|---|
| `MainActivity.kt` | 唯一 Activity；`FLAG_KEEP_SCREEN_ON`、`onStart/onStop` 收放播放器、`onTrimMemory` 释放缓存 |
| `PhoneApp.kt` | 主题、底部导航（首页/搜索/历史/我的）、层叠导航（详情 → 竖滑 → 播放器）、`BackHandler` 逐层返回 |
| `PhoneComponents.kt` | 海报卡、模式胶囊、封面加载、空态 |
| `HomeScreen.kt` | 模式胶囊 + 频道胶囊 + 信息流（hero / 货架 / 网格 / 筛选 / 触底翻页） |
| `DetailPage.kt` | 竖版详情：海报头、播放/续播、线路切换、选集网格、相关推荐 |
| `PlayerScreen.kt` | 全屏 Media3：单击显隐控制条、双击左右 ±10s、进度条、倍速、清晰度、选集 |
| `ShortFeedScreen.kt` | 竖滑短剧/短视频（`VerticalPager`），当前页挂播放器，右侧点赞/评论/收藏 |
| `BrowseScreens.kt` | 跨源搜索、观看历史 |
| `MeScreen.kt` | 七个平台的扫码登录、播放/网络设置、内核信息、Toast |

### 2.3 TV 版与手机版的差异（这层差异就是全部移植成本）

| 维度 | TV 版 | 手机版 |
|---|---|---|
| 输入 | D-pad 焦点、遥控器数字键 | 触摸、滑动、长按 |
| 布局 | 横屏 10-foot，左侧导航栏 + 右侧内容 | 竖屏，底部导航 + 顶部分类胶囊 |
| 详情页 | 右侧抽屉 | 整页 |
| 短视频 | 上下键切 | `VerticalPager` 竖滑 |
| 播放器控制 | 方向键 + 抽屉 | 手势 + 底部控制条 |
| 文字尺度 | 24–28sp 标题 | 15–17sp 标题 |

## 3. 怎么编译

### 3.1 需要什么（x86_64 的 Mac 或 Linux 上）

- Go 1.27.3（`go.mod` 要求）+ Android NDK r30（`30.0.16248370`）
- Android SDK：platform 37、build-tools 37、JDK 21、Gradle 9.9.2（或 `gradle wrapper` 一次生成 wrapper jar）

```bash
# 1) 编内核 .so（arm64-v8a / armeabi-v7a），会写进 phone/android/app/src/main/jniLibs/
./scripts/build-android-phone-core.sh

# 2) 编 APK（debug 直接用；release 需要 phone/android/keystore.properties）
./scripts/build-android-phone.sh            # = assembleDebug
./scripts/build-android-phone.sh release --release-dir build.noindex/release-phone
```

产物：`phone/android/app/build/outputs/apk/debug/app-universal-debug.apk`（含两种 ABI，一个包通吃）。

### 3.2 云端构建（推荐，不用本地配环境）

仓库根目录的 `.github/workflows/android-phone.yml` 会在 `ubuntu-latest` 上装 NDK/SDK、编内核、出 APK，
并把 `app-universal-debug.apk` 作为 artifact 上传。手机上直接下载安装即可。

## 4. 这台手机（当前会话环境）为什么没能直接出 APK

本会话跑在 **aarch64 的 Android + proot Ubuntu** 里，实测结论：

| 依赖 | 状态 | 影响 |
|---|---|---|
| Go 1.27.3 arm64 | ✅ 已装（`/usr/local/go`） | Go 代码可编译 |
| JDK 21 | ✅ 已有 | Gradle 可跑 |
| Android NDK | ❌ Google 只发 `linux-x86_64` 的 NDK，Ubuntu `noble` 也没有 arm64 的 `android-ndk` 包 | **编不出 `libmydouyin_core.so`** → 没有内核的 APK 装上也只会显示「内核缺失」 |
| aapt2 / build-tools | ⚠️ 只有 29.0.3（arm64）可用，AGP 9.5.3 期望 37 | 资源编译会挂 |
| 内存 | 11 GB 总，可用约 3 GB | Kotlin + Compose 编译容易 OOM |

所以本机走不通的不是「代码能不能移植」，而是**交叉编译工具链没有 arm64 Linux 版本**。
三条替代路线，按推荐度排：

1. **GitHub Actions**（`.github/workflows/android-phone.yml`）——零环境，5–10 分钟出 APK。
2. **任意 x86_64 的 Mac / Linux 电脑**——按 3.1 的两条命令。
3. **Termux 里编**——理论上可行（Termux 有 aarch64 的 aapt2 和 clang），但 AGP 对 Termux 支持很差，不建议。

## 5. 还没做完的部分（按优先级）

1. **弹幕渲染**：`PlaybackController.danmaku`（`DanmakuScheduler`）已经在跑，手机版还没画弹幕层，
   把 `tv/player/Danmaku.kt` 的 `DanmakuScheduler` 接到一个 `Canvas` 覆盖层即可。
2. **评论区**：`vm.loadComments() / vm.comments` 已就绪，缺一个底部抽屉 UI。
3. **投屏 / 遥控页**：`vm.remoteWebUrl` 已能取到，手机版没做入口。
4. **画中画 / 后台播放**：需要 `MediaSessionService` + `enterPictureInPictureMode`，TV 版没有。
5. **手势亮度/音量**：播放器里只做了双击 seek，纵向滑动调亮度/音量还没接。
6. **省电**：内核 `debug.SetMemoryLimit(96<<20)` 是照电视 1.5–2 GB 内存调的，手机上可以放宽到 160 MiB。
7. **平板 / 折叠屏**：`HomeScreen` 现在固定 3 列，可以按宽度切 4–5 列。

## 6. 验收清单（装机后按这个走）

- [ ] 首屏进入后不再弹「内核缺失」，模式胶囊能切 7 个模式
- [ ] 抖音：首页信息流能翻页 → 点开竖滑 → 点赞/收藏生效 → 返回后历史里有记录
- [ ] 红果：详情页选集 → 播放（CENC 解密正常，画面不是黑屏）
- [ ] B 站：扫码登录 → 1080P 播放 → 弹幕接口有数据
- [ ] YouTube：走代理能出画面（设置里填 `http://` 或 `socks5://`）
- [ ] 影视：加一条订阅 → 点播 + 直播都能播
- [ ] 切后台再回来，播放器能恢复，不残留声音
- [ ] 连续刷 10 分钟，内存不持续上涨（`adb shell dumpsys meminfo dev.margbug.mydouyin.phone`）
