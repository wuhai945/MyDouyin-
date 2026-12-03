# MyDouyin 手机版（phone/android）

同一个 Go 内核，换一层手机 UI。设计说明见 [`docs/phone-port.md`](../../docs/phone-port.md)。

## 目录

```
phone/android/
  app/src/main/java/dev/margbug/mydouyin/
    tv/                     ← 从 tv/android 原样复用（包名不能改：JNI 符号靠它）
      core/                 JNI 入口、本机 HTTP 客户端、契约模型、反向桥
      player/               Media3 播放会话、弹幕、字幕
      image/                Coil + HEIC + 图片代理
      remote/               遥控状态机（手机版只借它的 UiIntent/RemoteState）
      ui/AppViewModel.kt    界面状态与业务编排（末尾加了 5 个手机用薄封装）
      ui/theme/             配色与尺寸
    phone/                  ← 手机 UI（新写）
      MainActivity.kt  PhoneApp.kt  PhoneComponents.kt
      HomeScreen.kt  DetailPage.kt  PlayerScreen.kt  ShortFeedScreen.kt
      BrowseScreens.kt  MeScreen.kt
```

`tv/` 这一层是从 `tv/android` 复制的。上游改了这些文件时，重新复制一次即可（手机版没有改动它们的逻辑，
只有 `CoreRuntime.kt` 的 `BuildConfig` 导入指向了本模块的 namespace，以及 `AppViewModel.kt` 末尾的新增函数）。

## 构建

需要 Go 1.27.3、Android NDK r30、SDK platform 37 / build-tools 37、JDK 21、Gradle 9.9.2。

```bash
# 仓库根目录
./scripts/build-android-phone-core.sh      # → app/src/main/jniLibs/<abi>/libmydouyin_core.so
./scripts/build-android-phone.sh           # → app/build/outputs/apk/debug/app-universal-debug.apk
```

`phone/android` 只带了 `gradle-wrapper.properties`，没带 `gradle-wrapper.jar`。
在 x86_64 机器上先跑一次 `gradle wrapper`（或用系统 `gradle`，构建脚本已自动回退）。

不想配环境就用仓库根的 `.github/workflows/android-phone.yml`：push 之后在 Actions 里下 APK。

## 现在能跑什么

内核、网络、签名、解析、播放全部走桌面版同一套 Go 代码；手机上已经接好的是：
模式切换、频道、信息流翻页、详情与选集、长视频播放（倍速/清晰度/进度）、竖滑短视频、
跨源搜索、观看历史、七个平台的扫码登录、播放与代理设置。

还没接的：弹幕覆盖层、评论区抽屉、投屏/遥控页入口、画中画与后台播放、播放器亮度/音量手势。
