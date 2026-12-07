**Language:** **English** · [Bahasa Indonesia](README.id.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Tiếng Việt](README.vi.md) · [Deutsch](README.de.md) · [한국어](README.ko.md) · [Español](README.es.md)

# mrowserX — Android TV Browser for Streaming Video

> A sideload-only **Android TV browser** for **watching video from websites your TV has no app for**. It detects the page's video stream automatically (**HLS**, **DASH**, or a plain video file) and plays it in a proper native **Media3 / ExoPlayer** player — correct **A/V sync**, quality and audio-track selection, and **subtitles you can retime while watching** — with a **D-pad-driven virtual mouse cursor** to get you there from the remote. No Google Play Services required.

[![Build](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml/badge.svg)](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml)
[![Latest release](https://img.shields.io/github/v/release/abiqnurmagedov17/mrowserX?sort=semver)](https://github.com/abiqnurmagedov17/mrowserX/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform: Android TV](https://img.shields.io/badge/platform-Android%20TV-success.svg)](#requirements)

---

## A fork of mrowser

**mrowserX** is a fork of [**mrowser**](https://github.com/m-salehi-v/mrowser) by
[m-salehi-v](https://github.com/m-salehi-v). The upstream project provides the browser, the
stream sniffer and the native player; this fork keeps all of that and adds its own download
engine, extra protocols, more languages and a few interface changes. Upstream is credited in
the app itself (Settings → About) as well as here, and the project remains under the same
**MIT License** — see [License](#license).

The Android package name stays `net.mrowser`, so a mrowserX build installs over an existing
mrowser/mrowserX install and keeps its settings, favorites and history.

> **mrowserX hosts no content and breaks no DRM.** It ships with no preset sites or bookmarks,
> and it only replays the standard streams (HLS, DASH, or a plain video file) that the page you
> are visiting has already loaded in your own browser session — DRM/Widevine-protected content
> stays in the WebView. See [Scope of use & disclaimer](#scope-of-use--disclaimer).

---

## What it does

Open a site on your TV, start its video, and mrowserX hands the stream to a real player instead
of the WebView:

1. **Find the real stream automatically.** As you browse, mrowserX **sniffs the page's network
   traffic for a video stream** — an HLS manifest (`.m3u8`), a DASH manifest (`.mpd`), or a
   plain video file (`.mp4`, `.m4v`, `.webm`, `.mkv`) — and surfaces a play chip the moment one
   appears.
2. **Play it properly.** The stream is handed to a **native Media3 / ExoPlayer** activity — with
   the session's User-Agent, Referer and cookies attached so it keeps working — for **correct
   A/V sync**, quality / audio-track selection, and **live, nudgeable subtitle timing**
   (±0.5s per press, no rebuffer). Not the WebView's player.
3. **Get there with a D-pad.** A **virtual mouse cursor**, drawn as a PC-style arrow pointer
   (it turns into a hand while OK is pressed), is driven entirely by the remote's directional
   pad and OK button, so any mouse-and-pointer website becomes navigable from the couch.

---

## Features

Everything upstream mrowser does, including:

- **Automatic stream detection and handoff** — HLS, DASH and progressive files sniffed from
  the page's own requests; a manifest outranks a plain file.
- **Native Media3 / ExoPlayer playback** — correct A/V sync, quality / audio-track and
  playback-speed selection.
- **Live subtitle sync** — side-loaded VTT/SRT subtitles rendered by the app, timing nudged
  **±0.5s per press** (clamped to ±30s), instantly, with no rebuffer.
- **Ad blocking** — requests to known ad and pop-under hosts are answered with an empty
  stand-in; per-site allow from the chrome bar, with a blocked counter.
- **Home screen with favorites** (export/import, including `bookmarks.html` from desktop
  browsers), **browsing history**, per-site **desktop site** and **zoom**, and a plain-words
  error screen when a page fails to load.
- **Sideload-only, no Google Play Services**, `minSdk 23`.

Added or changed in this fork:

- **Its own multi-threaded download engine** — files are downloaded in parallel segments
  (1/2/4/8 threads, selectable in Settings) instead of through Android's DownloadManager, with
  an accurate sliding-window speed meter and ETA. Segments retry individually when a
  connection drops, without re-downloading bytes already on disk.
- **Pause & resume that survives a restart** — download state (URL, per-segment progress,
  ETag/Last-Modified) is persisted, so a paused download is still listed when the app is
  reopened and resumes from the last byte whenever the server supports HTTP Range requests;
  if the server refuses, the download restarts and the row says so.
- **SFTP downloads** — enter an `sftp://user@host/path` address and the file is downloaded
  over SSH (via [sshj](https://github.com/hierynomus/sshj)), with pause/resume by byte offset.
  The server's host key is pinned on first use (trust-on-first-use) and a changed key is
  refused; passwords are kept in memory only, never stored.
- **HTTPS downloads over modern TLS** (TLS 1.2/1.3) with full platform certificate
  verification, WebView session cookies forwarded to downloads that need them, and gzip
  decompression for single-stream transfers.
- **An address bar that stays where you put it** — the floating in-page address bar no
  longer hides itself; you hide it with its own button and bring it back from the small
  tab that remains on screen. Your choice is remembered.
- **8 interface languages** — English, Bahasa Indonesia, Simplified Chinese, Japanese,
  Vietnamese, German, Korean and Spanish, switchable in Settings (or follow the system
  language).
- **In-app updates from this repository** — the update check reads this fork's GitHub
  Releases, and the About screen can check on demand.

---

## Installation (sideload on Android TV)

mrowserX is **sideload-only** — it is not on the Play Store and needs no Google Play Services.

1. Download `mrowserX-1.6.0-release.apk` (or the newest APK) from the
   [**Releases**](https://github.com/abiqnurmagedov17/mrowserX/releases) page of this
   repository.
2. Get the APK onto your Android TV device using any of:
   - a USB stick + a file manager app, or
   - a sideloading helper app (e.g. "Send files to TV" / "Downloader"), or
   - `adb install mrowserX-1.6.0-release.apk` from a computer.
3. When prompted, allow **install from unknown sources** for the installer app.
4. Launch **mrowserX** from the Android TV launcher (it registers as a Leanback launcher app).

### Updates

mrowserX checks **this repository's** GitHub Releases for a new stable release and, when
there is one, offers it on the home screen and in Settings → About → **Check for updates**.
The new APK downloads to the app's Downloads page; **Install** there hands it to Android's
own installer. Nothing is ever installed without your press, and because every release is
signed with the same key, updates install in place over your settings, favorites and history.

[Obtainium](https://github.com/ImranR98/Obtainium) can also track this repository's releases
for you — add `https://github.com/abiqnurmagedov17/mrowserX` as an app source.

---

## Usage / remote controls

mrowserX is driven entirely by a standard **D-pad remote** (directional pad + OK + BACK, plus
MENU where the remote has one).

| Control | Action |
| --- | --- |
| **D-pad arrows** | Move the virtual mouse cursor (with acceleration and edge detection) |
| **OK / Center** | Click at the cursor position (cursor shows a hand while pressed) |
| **OK long-press** | Toggle between **CURSOR** mode (free pointer) and **FOCUS** mode |
| **D-pad held at the top / bottom edge** | Scroll — at the cursor, so an overlay or cookie dialog with its own scrollbar scrolls too |
| **MENU** *or* **BACK long-press** | Open the chrome / address bar to type an address or a search |
| **BACK** (tap) | Step back: chrome bar → WebView history → "Close this page?" → home |
| **★ (favorite button)** | Add/remove the current page to favorites |
| **Shield button** | Allow/block ads on the current site (shows a blocked-request count) |
| **Downloads button** | Open the Downloads page |
| **⋯ (page menu)** | **Desktop site** switch and **Zoom** for the current site |

In the **native player**: **BACK** returns to the browser, the **gear** opens quality /
audio track / playback speed, and the **sub-sync box** (top-left) toggles subtitles and
nudges their timing by ±0.5s live.

On the **Downloads page**, a row's menu offers **Pause** / **Resume** for downloads handled
by the built-in engine, alongside Play, Install, Open and Delete for finished files.

---

## Building from source

**Toolchain:** JDK 17 · AGP 9.1.1 (built-in Kotlin) · Gradle 9.3.1 · `compileSdk 36` /
`minSdk 23` / `targetSdk 34`. Dependency versions are pinned in `gradle/libs.versions.toml`
(version catalog).

```bash
./gradlew test               # unit tests (JVM, no device needed)
./gradlew assembleDebug      # debug APK   -> app/build/outputs/apk/debug/
./gradlew assembleRelease    # signed APK  -> app/build/outputs/apk/release/  (needs keystore.properties; unsigned if absent)
```

**Release signing.** Release builds read a gitignored `keystore.properties` in the project
root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`); if it is absent, the release
APK is produced unsigned. The keystore itself is never committed.

---

## Tech stack

- **Language:** Kotlin (single Gradle module `:app`)
- **UI:** framework `Activity` + XML layouts in `res/layout` — **no AndroidX/Compose** beyond Media3
- **Playback:** AndroidX **Media3 / ExoPlayer** (HLS, DASH, progressive)
- **Downloads:** OkHttp with a segmented Range engine; **sshj** for SFTP
- **Streaming detection:** in-app network sniffer over the `WebView`
- **No Google Play Services**, no analytics, no bundled content
- **Tests:** JUnit on pure Kotlin modules (`app/src/test/`)

---

## Requirements

- **Android TV** (registers as a Leanback launcher app; also runs on phones/tablets as a
  landscape browser)
- **Android 6.0+** (`minSdk 23`, `targetSdk 34`)
- **No Google Play Services** required
- Permissions: Internet, storage on Android 9 and older (for downloads), and permission to
  ask Android to install apps you download

---

## Scope of use & disclaimer

mrowserX is a **general-purpose web browser**. It hosts, bundles, indexes, and links to **no
content** — it ships with no preset sites and no default bookmarks; every site you visit is
one you type in yourself.

Technically, it renders pages in a standard Android `WebView` and — like a browser's built-in
developer tools — observes the page's own network requests to detect a standard stream — an
**HLS** or **DASH** manifest, or a plain video file — so it can play it in a native player
with correct A/V sync. **It does not circumvent DRM or any technological protection measure**
(DRM/Widevine content remains in the WebView), and it does not download or record streams.

Use mrowserX **only to access content you are authorized to access**, and in compliance with
applicable law and the rights of content owners. The authors do not endorse or condone
copyright infringement or unauthorized access to protected content. The software is provided
**"as is", without warranty of any kind** — see [LICENSE](LICENSE).

---

## License

Released under the **MIT License** — see [LICENSE](LICENSE). Bundled block lists are
GPL-3.0; see [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

## Credits

- **Upstream:** [mrowser](https://github.com/m-salehi-v/mrowser) by m-salehi-v — the
  original browser, stream sniffer and native player this fork is built on.
- Built on the AndroidX **Media3 / ExoPlayer** library for HLS, DASH and progressive
  playback, **OkHttp** for downloads, and **sshj** for SFTP.
