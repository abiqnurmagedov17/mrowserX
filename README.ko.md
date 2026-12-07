**Language:** [English](README.md) · [Bahasa Indonesia](README.id.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Tiếng Việt](README.vi.md) · [Deutsch](README.de.md) · **한국어** · [Español](README.es.md)

# mrowserX — 스트리밍 비디오를 위한 Android TV 브라우저

> 사이드로딩 전용 **Android TV 브라우저**로, **TV에 전용 앱이 없는 웹사이트의 동영상을 시청하기 위해** 만들어졌습니다. 페이지의 비디오 스트림(**HLS**, **DASH** 또는 일반 동영상 파일)을 자동으로 감지해 제대로 된 네이티브 **Media3 / ExoPlayer** 플레이어로 재생합니다. 정확한 **A/V 동기화**, 화질 및 오디오 트랙 선택, **시청 중 실시간으로 조정할 수 있는 자막**을 제공하며, 리모컨으로 조작할 수 있는 **D-pad 기반 가상 마우스 커서**도 갖추고 있습니다. Google Play 서비스가 필요 없습니다.

[![Build](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml/badge.svg)](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml)
[![Latest release](https://img.shields.io/github/v/release/abiqnurmagedov17/mrowserX?sort=semver)](https://github.com/abiqnurmagedov17/mrowserX/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform: Android TV](https://img.shields.io/badge/platform-Android%20TV-success.svg)](#요구-사항)

---

## mrowser의 포크

**mrowserX**는 [m-salehi-v](https://github.com/m-salehi-v)가 만든 [**mrowser**](https://github.com/m-salehi-v/mrowser)의 포크입니다. 업스트림 프로젝트는 브라우저, 스트림 스니퍼, 네이티브 플레이어를 제공하며, 이 포크는 그 모든 것을 그대로 유지하면서 자체 다운로드 엔진, 추가 프로토콜, 더 많은 언어, 그리고 몇 가지 인터페이스 변경 사항을 더했습니다. 업스트림에 대한 크레딧은 앱 자체(설정 → 정보)뿐만 아니라 이곳에도 표기되어 있으며, 프로젝트는 동일한 **MIT License**를 따릅니다. 자세한 내용은 [라이선스](#라이선스)를 참고하세요.

Android 패키지 이름은 `net.mrowser` 그대로 유지되므로, mrowserX 빌드를 기존 mrowser/mrowserX 설치 위에 설치할 수 있으며 설정, 즐겨찾기, 방문 기록이 그대로 유지됩니다.

> **mrowserX는 어떤 콘텐츠도 호스팅하지 않으며 DRM을 우회하지 않습니다.** 사전 설정된 사이트나 북마크는 포함되어 있지 않으며, 현재 방문 중인 페이지가 사용자의 브라우저 세션에서 이미 불러온 표준 스트림(HLS, DASH 또는 일반 동영상 파일)만을 재생합니다. DRM/Widevine으로 보호된 콘텐츠는 WebView 안에 그대로 남습니다. 자세한 내용은 [사용 범위 및 면책 조항](#사용-범위-및-면책-조항)을 참고하세요.

---

## 주요 기능 소개

TV에서 사이트를 열고 동영상을 재생하면, mrowserX가 WebView 대신 실제 플레이어에 스트림을 넘겨줍니다.

1. **실제 스트림 자동 탐지.** 탐색하는 동안 mrowserX는 **페이지의 네트워크 트래픽에서 비디오 스트림을 감지**합니다. HLS 매니페스트(`.m3u8`), DASH 매니페스트(`.mpd`) 또는 일반 동영상 파일(`.mp4`, `.m4v`, `.webm`, `.mkv`) 중 하나가 나타나면 즉시 재생 칩을 표시합니다.
2. **제대로 된 재생.** 스트림은 세션의 User-Agent, Referer, 쿠키를 함께 전달받아 **네이티브 Media3 / ExoPlayer** 액티비티로 넘어가므로 계속 정상적으로 동작합니다. 덕분에 **정확한 A/V 동기화**, 화질/오디오 트랙 선택, **실시간으로 미세 조정할 수 있는 자막 타이밍**(한 번 누를 때마다 ±0.5초, 재버퍼링 없음)을 이용할 수 있습니다. WebView 플레이어가 아닙니다.
3. **D-pad로 이동.** PC 스타일의 화살표 포인터로 그려지는 **가상 마우스 커서**(OK를 누르고 있는 동안에는 손 모양으로 바뀝니다)는 리모컨의 방향 패드와 OK 버튼만으로 완전히 조작할 수 있어, 마우스와 포인터가 필요한 웹사이트도 소파에 앉아서 탐색할 수 있습니다.

---

## 기능

업스트림 mrowser가 제공하는 모든 기능을 포함합니다.

- **스트림 자동 감지 및 전달** — 페이지 자체의 요청에서 HLS, DASH, 프로그레시브 파일을 감지합니다. 매니페스트가 일반 파일보다 우선합니다.
- **네이티브 Media3 / ExoPlayer 재생** — 정확한 A/V 동기화, 화질/오디오 트랙 및 재생 속도 선택을 지원합니다.
- **실시간 자막 동기화** — 앱이 렌더링하는 외부 VTT/SRT 자막의 타이밍을 **한 번 누를 때마다 ±0.5초**씩(최대 ±30초로 제한) 재버퍼링 없이 즉시 조정할 수 있습니다.
- **광고 차단** — 알려진 광고 및 팝언더 호스트에 대한 요청은 빈 대체 응답으로 처리됩니다. 크롬 바에서 사이트별로 허용할 수 있으며, 차단된 요청 수를 표시합니다.
- **즐겨찾기가 있는 홈 화면**(데스크톱 브라우저의 `bookmarks.html`을 포함해 내보내기/가져오기 지원), **방문 기록**, 사이트별 **데스크톱 사이트** 및 **확대/축소**, 페이지 로딩에 실패했을 때 표시되는 쉬운 설명의 오류 화면을 제공합니다.
- **사이로드딩 전용, Google Play 서비스 불필요**, `minSdk 23`.

이 포크에서 추가되거나 변경된 사항:

- **자체 멀티스레드 다운로드 엔진** — Android의 DownloadManager를 통하지 않고 파일을 병렬 세그먼트로 다운로드합니다(스레드 1/2/4/8개, 설정에서 선택 가능). 정확한 슬라이딩 윈도우 방식의 속도 측정과 남은 시간(ETA)도 제공합니다. 연결이 끊기면 이미 디스크에 있는 바이트를 다시 다운로드하지 않고 해당 세그먼트만 개별적으로 재시도합니다.
- **재시작 후에도 이어지는 일시 정지 및 재개** — 다운로드 상태(URL, 세그먼트별 진행 상황, ETag/Last-Modified)가 저장되므로, 앱을 다시 열어도 일시 정지된 다운로드가 목록에 그대로 남아 있고, 서버가 HTTP Range 요청을 지원하는 경우 마지막 바이트부터 이어받습니다. 서버가 이를 거부하면 다운로드가 처음부터 다시 시작되며, 해당 항목에 그 사실이 표시됩니다.
- **SFTP 다운로드** — `sftp://user@host/path` 주소를 입력하면 SSH를 통해 파일을 다운로드합니다([sshj](https://github.com/hierynomus/sshj) 사용). 바이트 오프셋을 이용한 일시 정지/재개도 지원합니다. 서버의 호스트 키는 처음 사용할 때 고정되며(신뢰 우선 사용, trust-on-first-use), 키가 변경되면 연결을 거부합니다. 비밀번호는 메모리에만 보관되며 저장되지 않습니다.
- **최신 TLS를 이용한 HTTPS 다운로드**(TLS 1.2/1.3)와 완전한 플랫폼 인증서 검증, 필요한 다운로드에 전달되는 WebView 세션 쿠키, 단일 스트림 전송을 위한 gzip 압축 해제를 지원합니다.
- **제자리에 머무는 주소 표시줄** — 페이지 안에 떠 있는 주소 표시줄이 더 이상 저절로 숨겨지지 않습니다. 전용 버튼으로 숨길 수 있으며, 화면에 남아 있는 작은 탭으로 다시 불러올 수 있습니다. 선택한 상태는 기억됩니다.
- **8가지 인터페이스 언어** — 영어, Bahasa Indonesia, 중국어 간체, 일본어, 베트남어, 독일어, 한국어, 스페인어를 지원하며 설정에서 전환하거나 시스템 언어를 따를 수 있습니다.
- **이 저장소에서 제공하는 인앱 업데이트** — 업데이트 확인은 이 포크의 GitHub Releases를 읽으며, 정보 화면에서 필요할 때 직접 확인할 수도 있습니다.

---

## 설치 (Android TV에 사이드로딩)

mrowserX는 **사이로드 전용**입니다. Play 스토어에 등록되어 있지 않으며 Google Play 서비스도 필요 없습니다.

1. 이 저장소의 [**Releases**](https://github.com/abiqnurmagedov17/mrowserX/releases) 페이지에서 `mrowserX-1.6.0-release.apk`(또는 가장 최신 APK)를 다운로드하세요.
2. 다음 중 한 가지 방법으로 APK를 Android TV 기기에 옮기세요.
   - USB 메모리 + 파일 관리자 앱, 또는
   - 사이드로딩 도우미 앱(예: "Send files to TV" / "Downloader"), 또는
   - 컴퓨터에서 `adb install mrowserX-1.6.0-release.apk` 실행.
3. 메시지가 표시되면 설치 프로그램 앱에 대해 **알 수 없는 출처의 앱 설치 허용**을 허용하세요.
4. Android TV 런처에서 **mrowserX**를 실행하세요(Leanback 런처 앱으로 등록됩니다).

### 업데이트

mrowserX는 **이 저장소**의 GitHub Releases에서 새로운 안정 릴리스를 확인하고, 새 릴리스가 있으면 홈 화면과 설정 → 정보 → **업데이트 확인**에서 알려줍니다. 새 APK는 앱의 다운로드 페이지로 다운로드되며, 그곳의 **설치**를 누르면 Android 자체 설치 프로그램으로 전달됩니다. 사용자의 버튼 입력 없이는 어떤 것도 설치되지 않으며, 모든 릴리스가 동일한 키로 서명되므로 업데이트를 설치해도 설정, 즐겨찾기, 방문 기록이 그대로 유지됩니다.

[Obtainium](https://github.com/ImranR98/Obtainium)으로도 이 저장소의 릴리스를 추적할 수 있습니다. 앱 소스로 `https://github.com/abiqnurmagedov17/mrowserX`를 추가하세요.

---

## 사용법 / 리모컨 조작

mrowserX는 표준 **D-pad 리모컨**(방향 패드 + OK + BACK, 리모컨에 있는 경우 MENU 포함)만으로 완전히 조작할 수 있습니다.

| 조작 | 동작 |
| --- | --- |
| **D-pad 방향키** | 가상 마우스 커서 이동(가속 및 가장자리 감지 지원) |
| **OK / 가운데 버튼** | 커서 위치에서 클릭(누르고 있는 동안 커서가 손 모양으로 표시됨) |
| **OK 길게 누르기** | **CURSOR** 모드(자유 포인터)와 **FOCUS** 모드 전환 |
| **상단/하단 가장자리에서 D-pad를 누른 채 유지** | 커서 위치에서 스크롤 — 자체 스크롤바가 있는 오버레이나 쿠키 대화 상자도 함께 스크롤됨 |
| **MENU** *또는* **BACK 길게 누르기** | 주소나 검색어를 입력할 수 있는 크롬/주소 표시줄 열기 |
| **BACK**(짧게 누르기) | 한 단계 뒤로 이동: 크롬 바 → WebView 방문 기록 → "이 페이지를 닫을까요?" → 홈 |
| **★(즐겨찾기 버튼)** | 현재 페이지를 즐겨찾기에 추가/제거 |
| **방패 버튼** | 현재 사이트의 광고 허용/차단(차단된 요청 수 표시) |
| **다운로드 버튼** | 다운로드 페이지 열기 |
| **⋯(페이지 메뉴)** | 현재 사이트의 **데스크톱 사이트** 전환 및 **확대/축소** |

**네이티브 플레이어**에서는 **BACK**을 누르면 브라우저로 돌아가고, **톱니바퀴** 아이콘에서 화질/오디오 트랙/재생 속도를 열 수 있으며, **자막 동기화 상자**(왼쪽 위)에서는 자막을 켜거나 끄고 타이밍을 실시간으로 ±0.5초씩 조정할 수 있습니다.

**다운로드 페이지**에서는 각 항목의 메뉴에서 내장 엔진이 처리하는 다운로드에 대해 **일시 정지** / **재개**를 선택할 수 있으며, 완료된 파일에 대해서는 재생, 설치, 열기, 삭제를 이용할 수 있습니다.

---

## 소스에서 빌드하기

**툴체인:** JDK 17 · AGP 9.1.1(내장 Kotlin) · Gradle 9.3.1 · `compileSdk 36` /
`minSdk 23` / `targetSdk 34`. 의존성 버전은 `gradle/libs.versions.toml`(버전 카탈로그)에 고정되어 있습니다.

```bash
./gradlew test               # unit tests (JVM, no device needed)
./gradlew assembleDebug      # debug APK   -> app/build/outputs/apk/debug/
./gradlew assembleRelease    # signed APK  -> app/build/outputs/apk/release/  (needs keystore.properties; unsigned if absent)
```

**릴리스 서명.** 릴리스 빌드는 프로젝트 루트에 있는 gitignore 처리된 `keystore.properties`(`storeFile`, `storePassword`, `keyAlias`, `keyPassword`)를 읽습니다. 이 파일이 없으면 릴리스 APK는 서명되지 않은 상태로 생성됩니다. 키스토어 자체는 절대 커밋되지 않습니다.

---

## 기술 스택

- **언어:** Kotlin(단일 Gradle 모듈 `:app`)
- **UI:** 프레임워크 `Activity` + `res/layout`의 XML 레이아웃 — Media3를 제외하고 **AndroidX/Compose 없음**
- **재생:** AndroidX **Media3 / ExoPlayer**(HLS, DASH, 프로그레시브)
- **다운로드:** 세그먼트 Range 엔진을 갖춘 OkHttp, SFTP용 **sshj**
- **스트리밍 감지:** `WebView`를 대상으로 하는 인앱 네트워크 스니퍼
- **Google Play 서비스 없음**, 분석 기능 없음, 번들 콘텐츠 없음
- **테스트:** 순수 Kotlin 모듈에 대한 JUnit(`app/src/test/`)

---

## 요구 사항

- **Android TV**(Leanback 런처 앱으로 등록되며, 휴대전화/태블릿에서는 가로 모드 브라우저로도 실행됨)
- **Android 6.0 이상**(`minSdk 23`, `targetSdk 34`)
- **Google Play 서비스 불필요**
- 권한: 인터넷, Android 9 이하에서의 저장 공간(다운로드용), 다운로드한 앱 설치를 Android에 요청할 수 있는 권한

---

## 사용 범위 및 면책 조항

mrowserX는 **범용 웹 브라우저**입니다. 어떤 **콘텐츠**도 호스팅, 번들, 색인, 링크하지 않습니다. 사전 설정된 사이트도, 기본 북마크도 포함되어 있지 않으며, 방문하는 모든 사이트는 사용자가 직접 입력한 사이트입니다.

기술적으로 이 앱은 표준 Android `WebView`로 페이지를 렌더링하고 — 브라우저 내장 개발자 도구처럼 — 페이지 자체의 네트워크 요청을 관찰해 표준 스트림, 즉 **HLS** 또는 **DASH** 매니페스트나 일반 동영상 파일을 감지함으로써, 정확한 A/V 동기화를 제공하는 네이티브 플레이어로 재생할 수 있게 합니다. **DRM이나 어떠한 기술적 보호 조치도 우회하지 않으며**(DRM/Widevine 콘텐츠는 WebView 안에 그대로 남습니다), 스트림을 다운로드하거나 녹화하지도 않습니다.

mrowserX는 **접근 권한이 있는 콘텐츠에 접근할 때만** 사용하고, 관련 법률과 콘텐츠 소유자의 권리를 준수하세요. 작성자는 저작권 침해나 보호된 콘텐츠에 대한 무단 접근을 지지하거나 묵인하지 않습니다. 소프트웨어는 **"있는 그대로(as is)" 제공되며, 어떠한 종류의 보증도 하지 않습니다**. 자세한 내용은 [LICENSE](LICENSE)를 참고하세요.

---

## 라이선스

**MIT License**로 배포됩니다. 자세한 내용은 [LICENSE](LICENSE)를 참고하세요. 번들로 포함된 차단 목록은 GPL-3.0입니다. 자세한 내용은 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)를 참고하세요.

## 크레딧

- **업스트림:** m-salehi-v의 [mrowser](https://github.com/m-salehi-v/mrowser) — 이 포크의 기반이 된 원본 브라우저, 스트림 스니퍼, 네이티브 플레이어입니다.
- HLS, DASH, 프로그레시브 재생을 위한 AndroidX **Media3 / ExoPlayer** 라이브러리, 다운로드를 위한 **OkHttp**, SFTP를 위한 **sshj**를 기반으로 구축되었습니다.
