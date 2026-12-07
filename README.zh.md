**Language:** [English](README.md) · [Bahasa Indonesia](README.id.md) · **简体中文** · [日本語](README.ja.md) · [Tiếng Việt](README.vi.md) · [Deutsch](README.de.md) · [한국어](README.ko.md) · [Español](README.es.md)

# mrowserX — 用于流媒体视频的 Android TV 浏览器

> 一款仅供旁加载的 **Android TV 浏览器**，专为**在电视上观看那些没有电视应用的网站视频**而设计。它会自动检测网页的视频流（**HLS**、**DASH** 或普通视频文件），并在真正的原生 **Media3 / ExoPlayer** 播放器中播放——音画同步准确，可选择画质和音轨，还能**在观看时实时调整字幕时间轴**——并配有由 **D-pad 驱动的虚拟鼠标光标**，让你用遥控器就能操作。它不依赖 Google Play Services。

[![Build](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml/badge.svg)](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml)
[![Latest release](https://img.shields.io/github/v/release/abiqnurmagedov17/mrowserX?sort=semver)](https://github.com/abiqnurmagedov17/mrowserX/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform: Android TV](https://img.shields.io/badge/platform-Android%20TV-success.svg)](#要求)

---

## mrowser 的一个分支

**mrowserX** 是 [m-salehi-v](https://github.com/m-salehi-v) 开发的 [**mrowser**](https://github.com/m-salehi-v/mrowser) 的一个分支。上游项目提供了浏览器、流嗅探器和原生播放器；本分支保留了所有这些功能，并加入了自己的下载引擎、更多协议、更多语言以及一些界面改动。上游作者在应用本身（设置 → 关于）以及此处均有署名，本项目继续采用相同的 **MIT License**——详见[许可证](#许可证)。

Android 包名保持为 `net.mrowser`，因此 mrowserX 构建版本可以覆盖安装在现有的 mrowser/mrowserX 之上，并保留其设置、收藏和历史记录。

> **mrowserX 不托管任何内容，也不破解任何 DRM。** 它不预置任何网站或书签，
> 只会重播你正在访问的网页在你自己的浏览器会话中已经加载的标准流（HLS、DASH
> 或普通视频文件）——受 DRM/Widevine 保护的内容仍留在 WebView 中。详见
> [使用范围与免责声明](#使用范围与免责声明)。

---

## 它能做什么

在电视上打开一个网站，开始播放它的视频，mrowserX 就会把视频流交给真正的播放器，而不是 WebView：

1. **自动找到真正的视频流。** 在你浏览时，mrowserX 会**嗅探网页的网络流量以寻找视频流**——HLS 清单（`.m3u8`）、DASH 清单（`.mpd`）或普通视频文件（`.mp4`、`.m4v`、`.webm`、`.mkv`）——一旦出现，就会显示一个播放标记。
2. **以正确的方式播放。** 视频流会被交给**原生 Media3 / ExoPlayer** 界面播放——并附带该会话的 User-Agent、Referer 和 cookies 以确保它能继续工作——从而实现**准确的音画同步**、画质/音轨选择，以及**可实时微调的字幕时间轴**（每次按键 ±0.5 秒，无需重新缓冲）。而不是 WebView 的播放器。
3. **用 D-pad 到达那里。** 一个**虚拟鼠标光标**，绘制成 PC 风格的箭头指针（按下 OK 时会变成手形），完全由遥控器的方向键和 OK 键驱动，让任何需要鼠标和指针的网站都能在沙发上操作。

---

## 功能

包括上游 mrowser 的全部功能：

- **自动检测并交接视频流**——从网页自身的请求中嗅探 HLS、DASH 和渐进式文件；清单文件的优先级高于普通文件。
- **原生 Media3 / ExoPlayer 播放**——准确的音画同步，可选择画质/音轨和播放速度。
- **实时字幕同步**——由应用渲染外挂的 VTT/SRT 字幕，时间轴可**按每次按键 ±0.5 秒**微调（限制在 ±30 秒以内），即时生效，无需重新缓冲。
- **广告拦截**——对已知广告和弹窗宿主的请求会以空的替代内容响应；可从浏览器栏按网站允许，并带有已拦截计数器。
- **带收藏的主屏幕**（导出/导入，包括桌面浏览器的 `bookmarks.html`）、**浏览历史**、按网站设置的**桌面版网站**和**缩放**，以及页面加载失败时用通俗语言说明的错误界面。
- **仅供旁加载，不依赖 Google Play Services**，`minSdk 23`。

本分支新增或改动的功能：

- **自带的多线程下载引擎**——文件以并行分段方式下载（1/2/4/8 线程，可在设置中选择），而不是通过 Android 的 DownloadManager，并配有准确的滑动窗口测速和预计剩余时间。当连接中断时，各个分段会单独重试，无需重新下载磁盘上已有的字节。
- **重启后仍可暂停和续传**——下载状态（URL、各分段进度、ETag/Last-Modified）会被持久保存，因此暂停的下载在重新打开应用时仍会列出，只要服务器支持 HTTP Range 请求，就能从最后一个字节处续传；如果服务器拒绝，下载会重新开始，该行也会如此提示。
- **SFTP 下载**——输入 `sftp://user@host/path` 地址，文件就会通过 SSH 下载（通过 [sshj](https://github.com/hierynomus/sshj)），并可按字节偏移暂停/续传。服务器的主机密钥会在首次使用时固定（trust-on-first-use，首次使用即信任），密钥变更时会被拒绝；密码只保存在内存中，绝不存储。
- **通过现代 TLS 的 HTTPS 下载**（TLS 1.2/1.3），带完整的平台证书验证，WebView 会话 cookies 会转发给需要它们的下载，并为单流传输提供 gzip 解压。
- **地址栏会停留在你放置的位置**——悬浮的页面内地址栏不再自行隐藏；你可以用它自己的按钮隐藏它，并从屏幕上留下的小标签把它唤回。你的选择会被记住。
- **8 种界面语言**——英语、Bahasa Indonesia、简体中文、日语、越南语、德语、韩语和西班牙语，可在设置中切换（或跟随系统语言）。
- **从本仓库进行应用内更新**——更新检查会读取本分支的 GitHub Releases，“关于”界面也可以按需检查。

---

## 安装（在 Android TV 上旁加载）

mrowserX **仅供旁加载**——它不在 Play Store 上，也不需要 Google Play Services。

1. 从本仓库的 [**Releases**](https://github.com/abiqnurmagedov17/mrowserX/releases) 页面下载 `mrowserX-1.6.0-release.apk`（或最新的 APK）。
2. 使用以下任意方式将 APK 传到你的 Android TV 设备上：
   - U 盘 + 文件管理器应用，或
   - 旁加载辅助应用（例如 "Send files to TV" / "Downloader"），或
   - 在电脑上执行 `adb install mrowserX-1.6.0-release.apk`。
3. 出现提示时，允许安装应用**从未知来源安装**。
4. 从 Android TV 启动器启动 **mrowserX**（它注册为 Leanback 启动器应用）。

### 更新

mrowserX 会检查**本仓库**的 GitHub Releases 是否有新的稳定版本，如果有，就会在主屏幕以及设置 → 关于 → **检查更新**中提供。新的 APK 会下载到应用的下载页面；在那里点**安装**，就会把它交给 Android 自带的安装程序。未经你按下，绝不会安装任何东西，而且由于每个版本都用同一密钥签名，更新会就地覆盖安装，并保留你的设置、收藏和历史记录。

[Obtainium](https://github.com/ImranR98/Obtainium) 也可以为你跟踪本仓库的发布——将 `https://github.com/abiqnurmagedov17/mrowserX` 添加为应用来源即可。

---

## 使用方法 / 遥控器控制

mrowserX 完全由标准 **D-pad 遥控器**驱动（方向键 + OK + BACK，如果遥控器上有，还包括 MENU）。

| 控件 | 操作 |
| --- | --- |
| **D-pad 方向键** | 移动虚拟鼠标光标（带加速和边缘检测） |
| **OK / 中间键** | 在光标位置点击（按下时光标显示为手形） |
| **OK 长按** | 在 **CURSOR** 模式（自由指针）和 **FOCUS** 模式之间切换 |
| **D-pad 按住停在顶部 / 底部边缘** | 滚动——在光标处滚动，因此带有自己滚动条的浮层或 cookie 对话框也能滚动 |
| **MENU** *或* **BACK 长按** | 打开浏览器栏 / 地址栏，输入地址或进行搜索 |
| **BACK**（点按） | 逐步返回：浏览器栏 → WebView 历史 → “关闭此页面？” → 主页 |
| **★（收藏按钮）** | 将当前页面添加/移除收藏 |
| **盾牌按钮** | 允许/拦截当前网站的广告（显示已拦截请求的数量） |
| **下载按钮** | 打开下载页面 |
| **⋯（页面菜单）** | 当前网站的**桌面版网站**开关和**缩放** |

在**原生播放器**中：**BACK** 返回浏览器，**齿轮**打开画质 / 音轨 / 播放速度设置，**字幕同步框**（左上角）可开关字幕并实时以 ±0.5 秒微调其时间轴。

在**下载页面**上，一行的菜单为内置引擎处理的下载提供**暂停** / **续传**，以及对已完成文件的播放、安装、打开和删除。

---

## 从源码构建

**工具链：** JDK 17 · AGP 9.1.1（内置 Kotlin） · Gradle 9.3.1 · `compileSdk 36` /
`minSdk 23` / `targetSdk 34`。依赖版本固定在 `gradle/libs.versions.toml`（版本目录）中。

```bash
./gradlew test               # unit tests (JVM, no device needed)
./gradlew assembleDebug      # debug APK   -> app/build/outputs/apk/debug/
./gradlew assembleRelease    # signed APK  -> app/build/outputs/apk/release/  (needs keystore.properties; unsigned if absent)
```

**发布签名。** 发布构建会读取项目根目录中被 gitignore 的 `keystore.properties`（`storeFile`、`storePassword`、`keyAlias`、`keyPassword`）；如果它不存在，发布 APK 将不带签名生成。密钥库本身绝不会被提交。

---

## 技术栈

- **语言：** Kotlin（单个 Gradle 模块 `:app`）
- **UI：** 框架 `Activity` + `res/layout` 中的 XML 布局——除 Media3 外**没有 AndroidX/Compose**
- **播放：** AndroidX **Media3 / ExoPlayer**（HLS、DASH、渐进式）
- **下载：** OkHttp 配合分段 Range 引擎；**sshj** 用于 SFTP
- **流检测：** 基于 `WebView` 的应用内网络嗅探器
- **没有 Google Play Services**，没有分析，没有捆绑内容
- **测试：** 纯 Kotlin 模块上的 JUnit（`app/src/test/`）

---

## 要求

- **Android TV**（注册为 Leanback 启动器应用；也可以作为横屏浏览器在手机/平板上运行）
- **Android 6.0+**（`minSdk 23`，`targetSdk 34`）
- **不需要 Google Play Services**
- 权限：互联网、Android 9 及更早版本上的存储（用于下载），以及请求 Android 安装你下载的应用的权限

---

## 使用范围与免责声明

mrowserX 是一款**通用网页浏览器**。它不托管、不捆绑、不索引、也不链接到**任何内容**——它不预置任何网站，也没有默认书签；你访问的每个网站都是你自己输入的。

从技术上讲，它在标准的 Android `WebView` 中渲染页面，并——像浏览器内置的开发者工具一样——观察页面自身的网络请求，以检测标准流——**HLS** 或 **DASH** 清单，或普通视频文件——从而能在原生播放器中以准确的音画同步播放它。**它不会绕过 DRM 或任何技术保护措施**（DRM/Widevine 内容仍留在 WebView 中），也不会下载或录制流。

请**仅使用 mrowserX 访问你有权访问的内容**，并遵守适用法律和内容所有者的权利。作者不认可也不纵容侵犯版权或未经授权访问受保护内容的行为。本软件按**“原样”提供，不提供任何形式的保证**——详见 [LICENSE](LICENSE)。

---

## 许可证

根据 **MIT License** 发布——详见 [LICENSE](LICENSE)。捆绑的拦截列表为 GPL-3.0；详见 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)。

## 致谢

- **上游：** 由 m-salehi-v 开发的 [mrowser](https://github.com/m-salehi-v/mrowser)——本分支所基于的原始浏览器、流嗅探器和原生播放器。
- 基于 AndroidX **Media3 / ExoPlayer** 库实现 HLS、DASH 和渐进式播放，**OkHttp** 用于下载，**sshj** 用于 SFTP。
