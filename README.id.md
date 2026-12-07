**Language:** [English](README.md) · **Bahasa Indonesia** · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Tiếng Việt](README.vi.md) · [Deutsch](README.de.md) · [한국어](README.ko.md) · [Español](README.es.md)

# mrowserX — Browser Android TV untuk Streaming Video

> Browser **Android TV** yang hanya bisa dipasang lewat sideload, untuk **menonton video dari situs web yang tidak punya aplikasi di TV Anda**. Aplikasi ini mendeteksi stream video halaman secara otomatis (**HLS**, **DASH**, atau file video biasa) lalu memutarnya di pemutar native **Media3 / ExoPlayer** yang proper — **sinkronisasi A/V** yang tepat, pilihan kualitas dan trek audio, serta **subtitle yang waktunya bisa digeser sambil menonton** — dilengkapi **kursor mouse virtual berbasis D-pad** untuk menavigasi sampai ke sana dari remote. Tidak memerlukan Google Play Services.

[![Build](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml/badge.svg)](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml)
[![Latest release](https://img.shields.io/github/v/release/abiqnurmagedov17/mrowserX?sort=semver)](https://github.com/abiqnurmagedov17/mrowserX/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform: Android TV](https://img.shields.io/badge/platform-Android%20TV-success.svg)](#persyaratan)

---

## Fork dari mrowser

**mrowserX** adalah fork dari [**mrowser**](https://github.com/m-salehi-v/mrowser) karya
[m-salehi-v](https://github.com/m-salehi-v). Project upstream menyediakan browser,
sniffer stream, dan pemutar native-nya; fork ini mempertahankan semua itu dan menambahkan
mesin unduhan sendiri, protokol tambahan, lebih banyak bahasa, dan beberapa perubahan
antarmuka. Upstream disebut sebagai kredit di dalam aplikasi itu sendiri (Pengaturan → Tentang)
maupun di sini, dan project ini tetap berada di bawah **MIT License** yang sama
— lihat [Lisensi](#lisensi).

Nama package Android tetap `net.mrowser`, jadi build mrowserX bisa dipasang menimpa
instalasi mrowser/mrowserX yang sudah ada dan tetap mempertahankan pengaturan, favorit,
dan riwayatnya.

> **mrowserX tidak menghosting konten apa pun dan tidak membobol DRM.** Aplikasi ini tidak
> dilengkapi situs preset atau bookmark bawaan, dan hanya memutar ulang stream standar
> (HLS, DASH, atau file video biasa) yang sudah dimuat oleh halaman yang Anda kunjungi
> di sesi browser Anda sendiri — konten yang dilindungi DRM/Widevine tetap berada di WebView.
> Lihat [Ruang lingkup penggunaan & disclaimer](#ruang-lingkup-penggunaan--disclaimer).

---

## Apa yang dilakukan aplikasi ini

Buka sebuah situs di TV Anda, mulai videonya, dan mrowserX akan menyerahkan stream-nya ke
pemutar sungguhan, bukan pemutar WebView:

1. **Menemukan stream yang sebenarnya secara otomatis.** Saat Anda menjelajah, mrowserX
   **mengendus lalu lintas jaringan halaman untuk mencari stream video** — manifest HLS
   (`.m3u8`), manifest DASH (`.mpd`), atau file video biasa (`.mp4`, `.m4v`, `.webm`, `.mkv`)
   — lalu menampilkan chip putar begitu salah satunya muncul.
2. **Memutarnya dengan proper.** Stream diserahkan ke activity **Media3 / ExoPlayer native**
   — lengkap dengan User-Agent, Referer, dan cookie dari sesi tersebut agar tetap berfungsi
   — untuk **sinkronisasi A/V yang tepat**, pilihan kualitas / trek audio, dan **pengaturan
   waktu subtitle yang bisa digeser secara langsung** (±0,5 detik per tekanan, tanpa rebuffer).
   Bukan pemutar milik WebView.
3. **Menjangkaunya dengan D-pad.** **Kursor mouse virtual**, yang digambarkan sebagai penunjuk
   panah bergaya PC (berubah menjadi tangan saat OK ditekan), digerakkan sepenuhnya oleh
   tombol arah dan tombol OK pada remote, sehingga situs web apa pun yang berbasis mouse
   dan penunjuk bisa dinavigasi dari sofa.

---

## Fitur

Semua yang dilakukan mrowser upstream, termasuk:

- **Deteksi dan penyerahan stream otomatis** — HLS, DASH, dan file progresif diendus dari
  permintaan halaman itu sendiri; manifest lebih diutamakan daripada file biasa.
- **Pemutaran Media3 / ExoPlayer native** — sinkronisasi A/V yang tepat, pilihan
  kualitas / trek audio dan kecepatan pemutaran.
- **Sinkronisasi subtitle secara langsung** — subtitle VTT/SRT yang dimuat dari samping
  dirender oleh aplikasi, waktunya digeser **±0,5 detik per tekanan** (dibatasi hingga ±30 detik),
  seketika, tanpa rebuffer.
- **Pemblokiran iklan** — permintaan ke host iklan dan pop-under yang dikenal dijawab dengan
  pengganti kosong; pengecualian per situs bisa diatur dari bilah chrome, lengkap dengan
  penghitung jumlah yang diblokir.
- **Layar utama dengan favorit** (ekspor/impor, termasuk `bookmarks.html` dari browser
  desktop), **riwayat penjelajahan**, **situs desktop** dan **zoom** per situs, serta layar
  error dengan kata-kata yang mudah dipahami saat halaman gagal dimuat.
- **Hanya sideload, tanpa Google Play Services**, `minSdk 23`.

Yang ditambahkan atau diubah dalam fork ini:

- **Mesin unduhan multi-thread buatannya sendiri** — file diunduh dalam segmen paralel
  (1/2/4/8 thread, bisa dipilih di Pengaturan) alih-alih lewat DownloadManager Android,
  dilengkapi pengukur kecepatan sliding-window yang akurat dan ETA. Setiap segmen mencoba
  ulang secara terpisah saat koneksi terputus, tanpa mengunduh ulang byte yang sudah ada di disk.
- **Jeda & lanjutkan yang tetap bertahan setelah restart** — status unduhan (URL, progres
  per segmen, ETag/Last-Modified) disimpan secara persisten, jadi unduhan yang dijeda tetap
  tercantum saat aplikasi dibuka kembali dan dilanjutkan dari byte terakhir kapan pun server
  mendukung permintaan HTTP Range; jika server menolak, unduhan dimulai ulang dan barisnya
  akan menyatakan hal itu.
- **Unduhan SFTP** — masukkan alamat `sftp://user@host/path` dan file akan diunduh
  lewat SSH (melalui [sshj](https://github.com/hierynomus/sshj)), dengan jeda/lanjutkan
  berdasarkan offset byte. Host key server disimpan pada penggunaan pertama
  (trust-on-first-use) dan kunci yang berubah akan ditolak; kata sandi hanya disimpan
  di memori, tidak pernah disimpan secara permanen.
- **Unduhan HTTPS lewat TLS modern** (TLS 1.2/1.3) dengan verifikasi sertifikat platform
  secara penuh, cookie sesi WebView diteruskan ke unduhan yang membutuhkannya, dan
  dekompresi gzip untuk transfer single-stream.
- **Bilah alamat yang tetap di tempat Anda meletakkannya** — bilah alamat melayang di dalam
  halaman tidak lagi menyembunyikan dirinya sendiri; Anda menyembunyikannya dengan tombolnya
  sendiri dan memunculkannya kembali dari tab kecil yang tetap ada di layar. Pilihan Anda
  akan diingat.
- **8 bahasa antarmuka** — Inggris, Bahasa Indonesia, Mandarin Sederhana, Jepang,
  Vietnam, Jerman, Korea, dan Spanyol, bisa diganti di Pengaturan (atau mengikuti
  bahasa sistem).
- **Pembaruan dari dalam aplikasi dari repositori ini** — pemeriksaan pembaruan membaca
  GitHub Releases milik fork ini, dan layar Tentang bisa memeriksanya kapan pun diminta.

---

## Instalasi (sideload di Android TV)

mrowserX **hanya bisa dipasang lewat sideload** — aplikasi ini tidak ada di Play Store dan
tidak memerlukan Google Play Services.

1. Unduh `mrowserX-1.6.0-release.apk` (atau APK terbaru) dari halaman
   [**Releases**](https://github.com/abiqnurmagedov17/mrowserX/releases) di
   repositori ini.
2. Pindahkan APK ke perangkat Android TV Anda dengan salah satu cara berikut:
   - flashdisk USB + aplikasi pengelola file, atau
   - aplikasi pembantu sideload (mis. "Send files to TV" / "Downloader"), atau
   - `adb install mrowserX-1.6.0-release.apk` dari komputer.
3. Saat diminta, izinkan **instalasi dari sumber tidak dikenal** untuk aplikasi penginstalnya.
4. Jalankan **mrowserX** dari launcher Android TV (aplikasi ini terdaftar sebagai aplikasi launcher Leanback).

### Pembaruan

mrowserX memeriksa GitHub Releases **repositori ini** untuk rilis stabil baru dan, bila
ada, menawarkannya di layar utama serta di Pengaturan → Tentang → **Periksa pembaruan**.
APK baru diunduh ke halaman Unduhan aplikasi; tombol **Instal** di sana menyerahkannya ke
penginstal bawaan Android. Tidak ada apa pun yang pernah diinstal tanpa tekanan tombol dari
Anda, dan karena setiap rilis ditandatangani dengan kunci yang sama, pembaruan terpasang
menimpa instalasi yang ada tanpa menghapus pengaturan, favorit, dan riwayat Anda.

[Obtainium](https://github.com/ImranR98/Obtainium) juga bisa melacak rilis repositori ini
untuk Anda — tambahkan `https://github.com/abiqnurmagedov17/mrowserX` sebagai sumber aplikasi.

---

## Penggunaan / kontrol remote

mrowserX digerakkan sepenuhnya oleh **remote D-pad** standar (tombol arah + OK + BACK, plus
MENU bila remote memilikinya).

| Kontrol | Aksi |
| --- | --- |
| **Panah D-pad** | Menggerakkan kursor mouse virtual (dengan akselerasi dan deteksi tepi) |
| **OK / Tengah** | Klik di posisi kursor (kursor menampilkan tangan saat ditekan) |
| **Tekan lama OK** | Beralih antara mode **CURSOR** (penunjuk bebas) dan mode **FOCUS** |
| **D-pad ditahan di tepi atas / bawah** | Scroll — di posisi kursor, jadi overlay atau dialog cookie dengan scrollbar sendiri juga ikut ter-scroll |
| **MENU** *atau* **tekan lama BACK** | Membuka bilah chrome / alamat untuk mengetik alamat atau pencarian |
| **BACK** (ketuk) | Mundur selangkah: bilah chrome → riwayat WebView → "Tutup halaman ini?" → layar utama |
| **★ (tombol favorit)** | Menambah/menghapus halaman saat ini dari favorit |
| **Tombol perisai** | Mengizinkan/memblokir iklan di situs saat ini (menampilkan jumlah permintaan yang diblokir) |
| **Tombol Unduhan** | Membuka halaman Unduhan |
| **⋯ (menu halaman)** | Sakelar **Situs desktop** dan **Zoom** untuk situs saat ini |

Di **pemutar native**: **BACK** kembali ke browser, **roda gigi** membuka kualitas /
trek audio / kecepatan pemutaran, dan **kotak sinkronisasi subtitle** (kiri atas) mengaktifkan/
menonaktifkan subtitle serta menggeser waktunya sebesar ±0,5 detik secara langsung.

Di **halaman Unduhan**, menu pada setiap baris menawarkan **Jeda** / **Lanjutkan** untuk unduhan
yang ditangani mesin bawaan, di samping Putar, Instal, Buka, dan Hapus untuk file yang sudah selesai.

---

## Membangun dari kode sumber

**Toolchain:** JDK 17 · AGP 9.1.1 (Kotlin bawaan) · Gradle 9.3.1 · `compileSdk 36` /
`minSdk 23` / `targetSdk 34`. Versi dependensi dikunci di `gradle/libs.versions.toml`
(version catalog).

```bash
./gradlew test               # unit tests (JVM, no device needed)
./gradlew assembleDebug      # debug APK   -> app/build/outputs/apk/debug/
./gradlew assembleRelease    # signed APK  -> app/build/outputs/apk/release/  (needs keystore.properties; unsigned if absent)
```

**Penandatanganan rilis.** Build rilis membaca file `keystore.properties` yang terdaftar di
gitignore di root project (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`); bila
file itu tidak ada, APK rilis dihasilkan tanpa tanda tangan. Keystore itu sendiri tidak pernah
di-commit.

---

## Tech stack

- **Bahasa:** Kotlin (satu modul Gradle `:app`)
- **UI:** `Activity` dari framework + layout XML di `res/layout` — **tanpa AndroidX/Compose** selain Media3
- **Pemutaran:** AndroidX **Media3 / ExoPlayer** (HLS, DASH, progresif)
- **Unduhan:** OkHttp dengan mesin Range bersegmen; **sshj** untuk SFTP
- **Deteksi streaming:** sniffer jaringan di dalam aplikasi di atas `WebView`
- **Tanpa Google Play Services**, tanpa analitik, tanpa konten bawaan
- **Pengujian:** JUnit pada modul Kotlin murni (`app/src/test/`)

---

## Persyaratan

- **Android TV** (terdaftar sebagai aplikasi launcher Leanback; juga berjalan di ponsel/tablet sebagai
  browser lanskap)
- **Android 6.0+** (`minSdk 23`, `targetSdk 34`)
- **Tidak memerlukan Google Play Services**
- Izin: Internet, penyimpanan pada Android 9 dan yang lebih lama (untuk unduhan), dan izin untuk
  meminta Android menginstal aplikasi yang Anda unduh

---

## Ruang lingkup penggunaan & disclaimer

mrowserX adalah **browser web serbaguna**. Aplikasi ini tidak menghosting, membundel,
mengindeks, maupun menautkan ke **konten apa pun** — aplikasi ini tidak dilengkapi situs preset
dan tidak punya bookmark bawaan; setiap situs yang Anda kunjungi adalah situs yang Anda
ketik sendiri.

Secara teknis, aplikasi ini merender halaman di `WebView` Android standar dan — seperti
developer tools bawaan browser — mengamati permintaan jaringan halaman itu sendiri untuk
mendeteksi stream standar — manifest **HLS** atau **DASH**, atau file video biasa — agar
bisa memutarnya di pemutar native dengan sinkronisasi A/V yang tepat. **Aplikasi ini tidak
mengelabui DRM atau tindakan perlindungan teknologi apa pun** (konten DRM/Widevine tetap
berada di WebView), dan tidak mengunduh atau merekam stream.

Gunakan mrowserX **hanya untuk mengakses konten yang memang berhak Anda akses**, dan sesuai
dengan hukum yang berlaku serta hak para pemilik konten. Para penulis tidak mendukung atau
membenarkan pelanggaran hak cipta atau akses tanpa izin ke konten yang dilindungi. Perangkat
lunak ini disediakan **"as is", without warranty of any kind** — lihat [LICENSE](LICENSE).

---

## Lisensi

Dirilis di bawah **MIT License** — lihat [LICENSE](LICENSE). Daftar blokir yang dibundel
berlisensi GPL-3.0; lihat [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

## Kredit

- **Upstream:** [mrowser](https://github.com/m-salehi-v/mrowser) karya m-salehi-v —
  browser, sniffer stream, dan pemutar native asli yang menjadi dasar fork ini.
- Dibangun di atas library AndroidX **Media3 / ExoPlayer** untuk pemutaran HLS, DASH, dan
  progresif, **OkHttp** untuk unduhan, dan **sshj** untuk SFTP.
