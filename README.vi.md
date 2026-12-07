**Language:** [English](README.md) · [Bahasa Indonesia](README.id.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · **Tiếng Việt** · [Deutsch](README.de.md) · [한국어](README.ko.md) · [Español](README.es.md)

# mrowserX — Trình duyệt Android TV để xem video trực tuyến

> Một **trình duyệt Android TV** chỉ cài đặt qua sideload, dùng để **xem video từ những trang web mà TV của bạn không có ứng dụng riêng**. Trình duyệt tự động phát hiện luồng video của trang (**HLS**, **DASH** hoặc tệp video thông thường) và phát bằng trình phát gốc **Media3 / ExoPlayer** đúng nghĩa — **đồng bộ hình ảnh và âm thanh** chính xác, chọn được chất lượng và bản âm thanh, cùng **phụ đề có thể chỉnh lại thời gian ngay trong lúc xem** — kèm theo **con trỏ chuột ảo điều khiển bằng D-pad** để bạn thao tác bằng điều khiển từ xa. Không cần Google Play Services.

[![Build](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml/badge.svg)](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml)
[![Latest release](https://img.shields.io/github/v/release/abiqnurmagedov17/mrowserX?sort=semver)](https://github.com/abiqnurmagedov17/mrowserX/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform: Android TV](https://img.shields.io/badge/platform-Android%20TV-success.svg)](#yêu-cầu)

---

## Một bản fork của mrowser

**mrowserX** là một bản fork của [**mrowser**](https://github.com/m-salehi-v/mrowser) do
[m-salehi-v](https://github.com/m-salehi-v) phát triển. Dự án gốc cung cấp trình duyệt,
bộ dò luồng phát và trình phát gốc; bản fork này giữ lại tất cả những phần đó và bổ sung
công cụ tải xuống riêng, thêm giao thức mới, nhiều ngôn ngữ hơn cùng một vài thay đổi về
giao diện. Dự án gốc được ghi công ngay trong ứng dụng (Cài đặt → Giới thiệu) cũng như tại
đây, và dự án vẫn được phát hành theo cùng **Giấy phép MIT** — xem [Giấy phép](#giấy-phép).

Tên gói Android vẫn giữ là `net.mrowser`, vì vậy bản dựng mrowserX có thể cài đè lên bản
mrowser/mrowserX hiện có và giữ nguyên cài đặt, mục yêu thích cùng lịch sử của bạn.

> **mrowserX không lưu trữ nội dung và không phá vỡ DRM.** Ứng dụng không đi kèm trang web
> hay dấu trang cài sẵn nào, và chỉ phát lại những luồng tiêu chuẩn (HLS, DASH hoặc tệp video
> thông thường) mà trang bạn đang truy cập đã tải trong chính phiên trình duyệt của bạn —
> nội dung được bảo vệ bằng DRM/Widevine vẫn nằm trong WebView. Xem
> [Phạm vi sử dụng & tuyên bố miễn trừ trách nhiệm](#phạm-vi-sử-dụng--tuyên-bố-miễn-trừ-trách-nhiệm).

---

## Ứng dụng này làm được gì

Mở một trang web trên TV, bắt đầu phát video của trang đó, và mrowserX sẽ chuyển luồng phát
sang một trình phát thực thụ thay vì trình phát của WebView:

1. **Tự động tìm luồng phát thực.** Trong lúc bạn duyệt web, mrowserX **theo dõi lưu lượng
   mạng của trang để tìm luồng video** — bản kê khai HLS (`.m3u8`), bản kê khai DASH
   (`.mpd`) hoặc tệp video thông thường (`.mp4`, `.m4v`, `.webm`, `.mkv`) — và hiển thị
   nút phát ngay khi phát hiện được một luồng.
2. **Phát đúng cách.** Luồng phát được chuyển sang một activity **Media3 / ExoPlayer gốc**
   — kèm theo User-Agent, Referer và cookie của phiên để luồng vẫn hoạt động — nhằm đảm bảo
   **đồng bộ hình ảnh/âm thanh chính xác**, chọn được chất lượng / bản âm thanh, và **chỉnh
   thời gian phụ đề trực tiếp, từng nấc nhỏ** (±0.5s mỗi lần nhấn, không cần tải lại bộ đệm).
   Đây không phải trình phát của WebView.
3. **Di chuyển bằng D-pad.** Một **con trỏ chuột ảo**, được vẽ dưới dạng mũi tên kiểu PC
   (chuyển thành hình bàn tay khi nhấn giữ OK), được điều khiển hoàn toàn bằng phím điều
   hướng và nút OK trên điều khiển từ xa, giúp mọi trang web vốn cần chuột và con trỏ đều
   có thể thao tác thoải mái từ ghế sofa.

---

## Tính năng

Mọi tính năng của mrowser gốc, bao gồm:

- **Tự động phát hiện và chuyển giao luồng phát** — HLS, DASH và các tệp progressive được
  dò từ chính các yêu cầu của trang; bản kê khai được ưu tiên hơn tệp thông thường.
- **Phát bằng Media3 / ExoPlayer gốc** — đồng bộ hình ảnh/âm thanh chính xác, chọn được
  chất lượng / bản âm thanh và tốc độ phát.
- **Đồng bộ phụ đề trực tiếp** — phụ đề VTT/SRT tải thêm được ứng dụng hiển thị, thời gian
  có thể chỉnh **±0.5s mỗi lần nhấn** (giới hạn ở ±30s), ngay lập tức và không cần tải lại
  bộ đệm.
- **Chặn quảng cáo** — các yêu cầu tới những máy chủ quảng cáo và pop-under đã biết sẽ được
  trả về một nội dung thay thế trống; có thể cho phép theo từng trang từ thanh chrome, kèm
  bộ đếm số yêu cầu đã chặn.
- **Màn hình chính với mục yêu thích** (xuất/nhập, kể cả tệp `bookmarks.html` từ trình duyệt
  máy tính), **lịch sử duyệt web**, tùy chọn **trang dành cho máy tính** và **thu phóng**
  theo từng trang, cùng màn hình báo lỗi bằng ngôn ngữ dễ hiểu khi một trang không tải được.
- **Chỉ cài đặt qua sideload, không cần Google Play Services**, `minSdk 23`.

Những phần được bổ sung hoặc thay đổi trong bản fork này:

- **Công cụ tải xuống đa luồng riêng** — tệp được tải xuống theo các đoạn song song
  (1/2/4/8 luồng, chọn được trong Cài đặt) thay vì qua DownloadManager của Android, kèm
  đồng hồ đo tốc độ theo cửa sổ trượt chính xác và thời gian hoàn thành dự kiến (ETA).
  Từng đoạn sẽ tự thử lại khi kết nối bị ngắt, mà không phải tải lại những byte đã có trên
  ổ đĩa.
- **Tạm dừng & tiếp tục tải ngay cả sau khi khởi động lại** — trạng thái tải xuống (URL,
  tiến độ từng đoạn, ETag/Last-Modified) được lưu lại, vì vậy một lượt tải đang tạm dừng
  vẫn xuất hiện khi mở lại ứng dụng và tiếp tục từ byte cuối cùng mỗi khi máy chủ hỗ trợ
  yêu cầu HTTP Range; nếu máy chủ từ chối, lượt tải sẽ bắt đầu lại và dòng trạng thái sẽ
  thông báo rõ điều đó.
- **Tải xuống qua SFTP** — nhập một địa chỉ `sftp://user@host/path` và tệp sẽ được tải
  xuống qua SSH (thông qua [sshj](https://github.com/hierynomus/sshj)), có thể tạm dừng /
  tiếp tục theo vị trí byte. Khóa máy chủ của server được ghim lại trong lần sử dụng đầu
  tiên (trust-on-first-use) và khóa đã thay đổi sẽ bị từ chối; mật khẩu chỉ được giữ trong
  bộ nhớ, không bao giờ được lưu trữ.
- **Tải xuống HTTPS qua TLS hiện đại** (TLS 1.2/1.3) với cơ chế xác minh chứng chỉ đầy đủ
  của nền tảng, cookie của phiên WebView được chuyển tiếp cho những lượt tải cần đến chúng,
  và giải nén gzip cho các lượt truyền đơn luồng.
- **Thanh địa chỉ ở yên vị trí bạn đặt** — thanh địa chỉ nổi trong trang không còn tự ẩn
  nữa; bạn ẩn nó bằng nút riêng của nó và mở lại từ thẻ nhỏ còn lại trên màn hình. Lựa
  chọn của bạn sẽ được ghi nhớ.
- **8 ngôn ngữ giao diện** — tiếng Anh, Bahasa Indonesia, tiếng Trung giản thể, tiếng Nhật,
  tiếng Việt, tiếng Đức, tiếng Hàn và tiếng Tây Ban Nha, có thể chuyển đổi trong Cài đặt
  (hoặc theo ngôn ngữ hệ thống).
- **Cập nhật trong ứng dụng từ chính kho này** — tính năng kiểm tra cập nhật đọc mục GitHub
  Releases của bản fork này, và màn hình Giới thiệu có thể kiểm tra theo yêu cầu.

---

## Cài đặt (sideload trên Android TV)

mrowserX **chỉ cài đặt qua sideload** — ứng dụng không có trên Play Store và không cần
Google Play Services.

1. Tải `mrowserX-1.6.0-release.apk` (hoặc APK mới nhất) từ trang
   [**Releases**](https://github.com/abiqnurmagedov17/mrowserX/releases) của kho này.
2. Chuyển APK vào thiết bị Android TV của bạn bằng một trong các cách sau:
   - thẻ nhớ USB + ứng dụng quản lý tệp, hoặc
   - ứng dụng hỗ trợ sideload (ví dụ "Send files to TV" / "Downloader"), hoặc
   - lệnh `adb install mrowserX-1.6.0-release.apk` từ máy tính.
3. Khi được hỏi, hãy cho phép **cài đặt từ nguồn không xác định** đối với ứng dụng cài đặt.
4. Mở **mrowserX** từ trình khởi chạy Android TV (ứng dụng đăng ký dưới dạng ứng dụng
   Leanback launcher).

### Cập nhật

mrowserX kiểm tra mục GitHub Releases của **chính kho này** để tìm bản phát hành ổn định
mới và, khi có bản mới, sẽ đề xuất trên màn hình chính và trong Cài đặt → Giới thiệu →
**Kiểm tra cập nhật**. APK mới sẽ được tải về trang Tải xuống của ứng dụng; nút **Cài đặt**
tại đó sẽ chuyển APK cho trình cài đặt riêng của Android. Không có gì được cài đặt nếu
bạn không nhấn nút, và vì mọi bản phát hành đều được ký bằng cùng một khóa, các bản cập
nhật sẽ cài đè tại chỗ mà vẫn giữ nguyên cài đặt, mục yêu thích và lịch sử của bạn.

[Obtainium](https://github.com/ImranR98/Obtainium) cũng có thể theo dõi các bản phát hành
của kho này giúp bạn — hãy thêm `https://github.com/abiqnurmagedov17/mrowserX` làm nguồn
ứng dụng.

---

## Cách sử dụng / điều khiển từ xa

mrowserX được điều khiển hoàn toàn bằng **điều khiển từ xa D-pad** tiêu chuẩn (phím điều
hướng + OK + BACK, cùng với MENU nếu điều khiển có nút này).

| Điều khiển | Hành động |
| --- | --- |
| **Phím mũi tên D-pad** | Di chuyển con trỏ chuột ảo (có tăng tốc và phát hiện cạnh màn hình) |
| **OK / Nút giữa** | Nhấp chuột tại vị trí con trỏ (con trỏ hiển thị hình bàn tay khi đang nhấn) |
| **Nhấn giữ OK** | Chuyển đổi giữa chế độ **CURSOR** (con trỏ tự do) và chế độ **FOCUS** |
| **Giữ D-pad ở cạnh trên / cạnh dưới** | Cuộn trang — tại vị trí con trỏ, vì vậy lớp phủ hoặc hộp thoại cookie có thanh cuộn riêng cũng cuộn theo |
| **MENU** *hoặc* **nhấn giữ BACK** | Mở thanh chrome / thanh địa chỉ để nhập địa chỉ hoặc tìm kiếm |
| **BACK** (nhấn nhẹ) | Quay lại từng bước: thanh chrome → lịch sử WebView → "Đóng trang này?" → màn hình chính |
| **★ (nút yêu thích)** | Thêm/bỏ trang hiện tại khỏi mục yêu thích |
| **Nút khiên** | Cho phép/chặn quảng cáo trên trang hiện tại (hiển thị số yêu cầu đã chặn) |
| **Nút Tải xuống** | Mở trang Tải xuống |
| **⋯ (menu trang)** | Công tắc **Trang dành cho máy tính** và **Thu phóng** cho trang hiện tại |

Trong **trình phát gốc**: **BACK** quay lại trình duyệt, **biểu tượng bánh răng** mở phần
chất lượng / bản âm thanh / tốc độ phát, và **hộp đồng bộ phụ đề** (góc trên bên trái)
bật/tắt phụ đề và chỉnh thời gian của chúng ±0.5s ngay lập tức.

Trên **trang Tải xuống**, menu của mỗi dòng có các mục **Tạm dừng** / **Tiếp tục** đối với
những lượt tải do công cụ tích hợp xử lý, cùng với Phát, Cài đặt, Mở và Xóa đối với các
tệp đã tải xong.

---

## Build từ mã nguồn

**Bộ công cụ:** JDK 17 · AGP 9.1.1 (Kotlin tích hợp) · Gradle 9.3.1 · `compileSdk 36` /
`minSdk 23` / `targetSdk 34`. Các phiên bản phụ thuộc được ghim trong
`gradle/libs.versions.toml` (version catalog).

```bash
./gradlew test               # unit tests (JVM, no device needed)
./gradlew assembleDebug      # debug APK   -> app/build/outputs/apk/debug/
./gradlew assembleRelease    # signed APK  -> app/build/outputs/apk/release/  (needs keystore.properties; unsigned if absent)
```

**Ký bản phát hành.** Các bản dựng release đọc tệp `keystore.properties` đã được gitignore
trong thư mục gốc của dự án (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`); nếu
không có tệp này, APK release sẽ được tạo ra mà không có chữ ký. Bản thân keystore không
bao giờ được commit.

---

## Công nghệ sử dụng

- **Ngôn ngữ:** Kotlin (một module Gradle duy nhất `:app`)
- **Giao diện người dùng:** `Activity` của framework + bố cục XML trong `res/layout` — **không dùng AndroidX/Compose** ngoài Media3
- **Phát video:** AndroidX **Media3 / ExoPlayer** (HLS, DASH, progressive)
- **Tải xuống:** OkHttp với công cụ Range theo đoạn; **sshj** cho SFTP
- **Phát hiện luồng phát:** bộ theo dõi mạng trong ứng dụng trên `WebView`
- **Không dùng Google Play Services**, không có công cụ phân tích, không có nội dung đi kèm
- **Kiểm thử:** JUnit trên các module Kotlin thuần (`app/src/test/`)

---

## Yêu cầu

- **Android TV** (đăng ký dưới dạng ứng dụng Leanback launcher; cũng chạy trên điện thoại /
  máy tính bảng dưới dạng trình duyệt ngang)
- **Android 6.0+** (`minSdk 23`, `targetSdk 34`)
- **Không** yêu cầu Google Play Services
- Quyền: Internet, quyền truy cập bộ nhớ trên Android 9 trở xuống (để tải xuống), và quyền
  yêu cầu Android cài đặt các ứng dụng bạn tải về

---

## Phạm vi sử dụng & tuyên bố miễn trừ trách nhiệm

mrowserX là một **trình duyệt web đa năng**. Ứng dụng không lưu trữ, đóng gói, lập chỉ mục
hay liên kết tới **bất kỳ nội dung nào** — không đi kèm trang web cài sẵn và không có dấu
trang mặc định; mọi trang bạn truy cập đều do chính bạn nhập vào.

Về mặt kỹ thuật, ứng dụng hiển thị các trang trong một `WebView` Android tiêu chuẩn và —
giống như công cụ dành cho nhà phát triển tích hợp trong trình duyệt — quan sát chính các
yêu cầu mạng của trang để phát hiện một luồng tiêu chuẩn — bản kê khai **HLS** hoặc **DASH**,
hoặc một tệp video thông thường — để có thể phát luồng đó trong trình phát gốc với đồng bộ
hình ảnh/âm thanh chính xác. **Ứng dụng không phá vỡ DRM hay bất kỳ biện pháp bảo vệ công
nghệ nào** (nội dung DRM/Widevine vẫn nằm trong WebView), và không tải xuống hay ghi lại
các luồng phát.

Chỉ sử dụng mrowserX **để truy cập những nội dung bạn được phép truy cập**, đồng thời tuân
thủ pháp luật hiện hành và quyền của chủ sở hữu nội dung. Các tác giả không tán thành hay
dung túng hành vi vi phạm bản quyền hoặc truy cập trái phép vào nội dung được bảo vệ. Phần
mềm được cung cấp **"nguyên trạng", không kèm bất kỳ bảo đảm nào** — xem [LICENSE](LICENSE).

---

## Giấy phép

Được phát hành theo **Giấy phép MIT** — xem [LICENSE](LICENSE). Các danh sách chặn đi kèm
thuộc GPL-3.0; xem [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

## Ghi công

- **Dự án gốc:** [mrowser](https://github.com/m-salehi-v/mrowser) của m-salehi-v — trình
  duyệt gốc, bộ dò luồng phát và trình phát gốc mà bản fork này được xây dựng trên đó.
- Được xây dựng trên thư viện AndroidX **Media3 / ExoPlayer** để phát HLS, DASH và
  progressive, **OkHttp** để tải xuống, và **sshj** cho SFTP.
