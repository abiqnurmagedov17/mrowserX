**Language:** [English](README.md) · [Bahasa Indonesia](README.id.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Tiếng Việt](README.vi.md) · **Deutsch** · [한국어](README.ko.md) · [Español](README.es.md)

# mrowserX — Android-TV-Browser für Streaming-Videos

> Ein **Android-TV-Browser** nur fürs Sideloading, **um Videos von Websites anzusehen, für die es auf deinem Fernseher keine App gibt**. Er erkennt den Videostream der Seite automatisch (**HLS**, **DASH** oder eine einfache Videodatei) und spielt ihn in einem vollwertigen nativen **Media3-/ExoPlayer**-Player ab — mit korrekter **A/V-Synchronisation**, Auswahl von Qualität und Tonspur sowie **Untertiteln, deren Timing du während der Wiedergabe nachjustieren kannst** — und mit einem **per D-pad gesteuerten virtuellen Mauszeiger**, der dich mit der Fernbedienung dorthin bringt. Keine Google Play Services erforderlich.

[![Build](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml/badge.svg)](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml)
[![Latest release](https://img.shields.io/github/v/release/abiqnurmagedov17/mrowserX?sort=semver)](https://github.com/abiqnurmagedov17/mrowserX/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform: Android TV](https://img.shields.io/badge/platform-Android%20TV-success.svg)](#anforderungen)

---

## Ein Fork von mrowser

**mrowserX** ist ein Fork von [**mrowser**](https://github.com/m-salehi-v/mrowser) von
[m-salehi-v](https://github.com/m-salehi-v). Das Upstream-Projekt stellt den Browser, den
Stream-Sniffer und den nativen Player bereit; dieser Fork behält all das bei und ergänzt eine eigene Download-
Engine, zusätzliche Protokolle, weitere Sprachen und einige Änderungen an der Oberfläche. Upstream wird sowohl in
der App selbst (Einstellungen → Info) als auch hier genannt, und das Projekt steht weiterhin unter derselben
**MIT License** — siehe [Lizenz](#lizenz).

Der Android-Paketname bleibt `net.mrowser`, sodass sich ein mrowserX-Build über eine vorhandene
mrowser-/mrowserX-Installation installieren lässt und deren Einstellungen, Favoriten und Verlauf behält.

> **mrowserX hostet keine Inhalte und umgeht kein DRM.** Die App enthält keine voreingestellten Websites oder Lesezeichen,
> und sie spielt nur die Standard-Streams (HLS, DASH oder eine einfache Videodatei) ab, die die von dir
> besuchte Seite bereits in deiner eigenen Browser-Sitzung geladen hat — durch DRM/Widevine geschützte Inhalte
> bleiben in der WebView. Siehe [Nutzungsbereich & Haftungsausschluss](#nutzungsbereich--haftungsausschluss).

---

## Was die App macht

Öffne eine Website auf deinem Fernseher, starte ihr Video, und mrowserX übergibt den Stream an einen echten Player, statt
an die WebView:

1. **Den echten Stream automatisch finden.** Während du surfst, **durchsucht mrowserX den Netzwerkverkehr
   der Seite nach einem Videostream** — einem HLS-Manifest (`.m3u8`), einem DASH-Manifest (`.mpd`) oder einer
   einfachen Videodatei (`.mp4`, `.m4v`, `.webm`, `.mkv`) — und zeigt eine Wiedergabe-Schaltfläche an, sobald einer
   auftaucht.
2. **Ihn ordentlich abspielen.** Der Stream wird an eine **native Media3-/ExoPlayer**-Activity übergeben — mit
   User-Agent, Referer und Cookies der Sitzung im Anhang, damit er weiterhin funktioniert — für **korrekte
   A/V-Synchronisation**, Auswahl von Qualität und Tonspur sowie **live nachjustierbares Untertitel-Timing**
   (±0,5 s pro Tastendruck, ohne erneutes Puffern). Nicht der Player der WebView.
3. **Mit einem D-pad dorthin gelangen.** Ein **virtueller Mauszeiger**, dargestellt als Pfeilzeiger im PC-Stil
   (er wird zu einer Hand, solange OK gedrückt ist), wird vollständig über das Steuerkreuz
   und die OK-Taste der Fernbedienung gesteuert, sodass jede Website für Maus und Zeiger vom Sofa aus bedienbar wird.

---

## Funktionen

Alles, was das Upstream-mrowser kann, unter anderem:

- **Automatische Stream-Erkennung und -Übergabe** — HLS, DASH und progressive Dateien werden aus
  den eigenen Anfragen der Seite erschnüffelt; ein Manifest hat Vorrang vor einer einfachen Datei.
- **Native Media3-/ExoPlayer-Wiedergabe** — korrekte A/V-Synchronisation, Auswahl von Qualität, Tonspur und
  Wiedergabegeschwindigkeit.
- **Live-Untertitel-Synchronisation** — von der App gerenderte, seitlich geladene VTT-/SRT-Untertitel, deren Timing
  **±0,5 s pro Tastendruck** (begrenzt auf ±30 s) nachjustiert wird, sofort und ohne erneutes Puffern.
- **Werbeblocker** — Anfragen an bekannte Werbe- und Pop-under-Hosts werden mit einem leeren
  Platzhalter beantwortet; pro Website über die Chrome-Leiste freigebbar, mit Zähler für blockierte Anfragen.
- **Startbildschirm mit Favoriten** (Export/Import, einschließlich `bookmarks.html` aus Desktop-
  Browsern), **Browserverlauf**, pro Website **Desktop-Website** und **Zoom** sowie ein in einfacher Sprache gehaltener
  Fehlerbildschirm, wenn eine Seite nicht geladen werden kann.
- **Nur Sideloading, keine Google Play Services**, `minSdk 23`.

In diesem Fork hinzugefügt oder geändert:

- **Eine eigene Multi-Thread-Download-Engine** — Dateien werden in parallelen Segmenten heruntergeladen
  (1/2/4/8 Threads, in den Einstellungen wählbar), statt über Androids DownloadManager, mit
  einem genauen Geschwindigkeitsmesser mit gleitendem Fenster und ETA. Segmente werden einzeln erneut versucht, wenn eine
  Verbindung abbricht, ohne bereits auf dem Datenträger vorhandene Bytes erneut herunterzuladen.
- **Pausieren & Fortsetzen, das einen Neustart übersteht** — der Download-Zustand (URL, Fortschritt pro Segment,
  ETag/Last-Modified) wird dauerhaft gespeichert, sodass ein pausierter Download beim erneuten Öffnen der App weiterhin aufgeführt ist
  und ab dem letzten Byte fortgesetzt wird, wann immer der Server HTTP-Range-Anfragen unterstützt;
  verweigert der Server dies, startet der Download neu, und die Zeile weist darauf hin.
- **SFTP-Downloads** — gib eine Adresse der Form `sftp://user@host/path` ein, und die Datei wird
  über SSH heruntergeladen (via [sshj](https://github.com/hierynomus/sshj)), mit Pausieren/Fortsetzen per Byte-Offset.
  Der Host-Key des Servers wird bei der ersten Verwendung fest hinterlegt (Trust-on-First-Use), und ein geänderter Key wird
  abgelehnt; Passwörter werden nur im Arbeitsspeicher gehalten, niemals gespeichert.
- **HTTPS-Downloads über modernes TLS** (TLS 1.2/1.3) mit vollständiger Zertifikatsprüfung der Plattform,
  an Downloads weitergeleiteten WebView-Sitzungs-Cookies, wenn diese sie benötigen, und gzip-
  Dekomprimierung für Übertragungen in einem einzelnen Stream.
- **Eine Adressleiste, die bleibt, wo du sie hingestellt hast** — die schwebende Adressleiste auf der Seite
  blendet sich nicht mehr von selbst aus; du blendest sie mit ihrer eigenen Schaltfläche aus und holst sie über die kleine
  Registerkarte zurück, die auf dem Bildschirm bleibt. Deine Wahl wird gespeichert.
- **8 Oberflächensprachen** — Englisch, Bahasa Indonesia, Vereinfachtes Chinesisch, Japanisch,
  Vietnamesisch, Deutsch, Koreanisch und Spanisch, umschaltbar in den Einstellungen (oder der Systemsprache
  folgend).
- **In-App-Updates aus diesem Repository** — die Update-Prüfung liest die GitHub-
  Releases dieses Forks, und der Info-Bildschirm kann auf Wunsch eine Prüfung auslösen.

---

## Installation (Sideloading auf Android TV)

mrowserX ist **nur per Sideloading verfügbar** — die App ist nicht im Play Store und benötigt keine Google Play Services.

1. Lade `mrowserX-1.6.0-release.apk` (oder die neueste APK) von der Seite
   [**Releases**](https://github.com/abiqnurmagedov17/mrowserX/releases) dieses
   Repositorys herunter.
2. Bringe die APK auf dein Android-TV-Gerät, auf einem der folgenden Wege:
   - per USB-Stick + Dateimanager-App oder
   - per Sideloading-Hilfs-App (z. B. „Send files to TV“ / „Downloader“) oder
   - per `adb install mrowserX-1.6.0-release.apk` von einem Computer aus.
3. Erlaube bei Aufforderung die **Installation aus unbekannten Quellen** für die Installer-App.
4. Starte **mrowserX** über den Android-TV-Launcher (die App registriert sich als Leanback-Launcher-App).

### Updates

mrowserX prüft die GitHub Releases **dieses Repositorys** auf eine neue stabile Version und bietet sie,
falls vorhanden, auf dem Startbildschirm und unter Einstellungen → Info → **Nach Updates suchen** an.
Die neue APK wird auf die Downloads-Seite der App heruntergeladen; **Installieren** übergibt sie dort an Androids
eigenen Installer. Nichts wird je ohne deinen Tastendruck installiert, und da jede Version
mit demselben Schlüssel signiert ist, lassen sich Updates direkt über deine Einstellungen, Favoriten und deinen Verlauf installieren.

[Obtainium](https://github.com/ImranR98/Obtainium) kann die Releases dieses Repositorys ebenfalls für dich
verfolgen — füge `https://github.com/abiqnurmagedov17/mrowserX` als App-Quelle hinzu.

---

## Bedienung / Fernbedienung

mrowserX wird vollständig über eine Standard-**D-pad-Fernbedienung** gesteuert (Steuerkreuz + OK + BACK, plus
MENU, wo die Fernbedienung eine solche Taste hat).

| Steuerung | Aktion |
| --- | --- |
| **D-pad-Pfeile** | Den virtuellen Mauszeiger bewegen (mit Beschleunigung und Kantenerkennung) |
| **OK / Mitte** | An der Zeigerposition klicken (der Zeiger zeigt während des Drückens eine Hand) |
| **OK lang drücken** | Zwischen Modus **CURSOR** (freier Zeiger) und Modus **FOCUS** umschalten |
| **D-pad am oberen / unteren Rand gehalten** | Scrollen — am Zeiger, sodass auch ein Overlay oder Cookie-Dialog mit eigener Scrollleiste mitscrollt |
| **MENU** *oder* **BACK lang drücken** | Die Chrome-/Adressleiste öffnen, um eine Adresse oder eine Suche einzugeben |
| **BACK** (tippen) | Schrittweise zurück: Chrome-Leiste → WebView-Verlauf → „Diese Seite schließen?“ → Start |
| **★ (Favoriten-Taste)** | Die aktuelle Seite zu den Favoriten hinzufügen / daraus entfernen |
| **Schild-Taste** | Werbung auf der aktuellen Website erlauben/blockieren (zeigt die Anzahl blockierter Anfragen) |
| **Downloads-Taste** | Die Downloads-Seite öffnen |
| **⋯ (Seitenmenü)** | Schalter für **Desktop-Website** und **Zoom** für die aktuelle Website |

Im **nativen Player**: **BACK** kehrt zum Browser zurück, das **Zahnrad** öffnet Qualität /
Tonspur / Wiedergabegeschwindigkeit, und die **Untertitel-Sync-Box** (oben links) schaltet Untertitel um und
justiert ihr Timing live um ±0,5 s nach.

Auf der **Downloads-Seite** bietet das Menü einer Zeile **Pause** / **Fortsetzen** für Downloads an, die
von der integrierten Engine verwaltet werden, daneben Wiedergabe, Installieren, Öffnen und Löschen für fertige Dateien.

---

## Aus dem Quellcode bauen

**Toolchain:** JDK 17 · AGP 9.1.1 (integriertes Kotlin) · Gradle 9.3.1 · `compileSdk 36` /
`minSdk 23` / `targetSdk 34`. Die Versionsnummern der Abhängigkeiten sind in `gradle/libs.versions.toml`
fest hinterlegt (Version Catalog).

```bash
./gradlew test               # unit tests (JVM, no device needed)
./gradlew assembleDebug      # debug APK   -> app/build/outputs/apk/debug/
./gradlew assembleRelease    # signed APK  -> app/build/outputs/apk/release/  (needs keystore.properties; unsigned if absent)
```

**Release-Signierung.** Release-Builds lesen eine per `.gitignore` ausgeschlossene `keystore.properties` im Projekt-
Stammverzeichnis (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`); fehlt sie, wird die Release-
APK unsigniert erzeugt. Der Keystore selbst wird niemals committet.

---

## Tech-Stack

- **Sprache:** Kotlin (einzelnes Gradle-Modul `:app`)
- **UI:** Framework-`Activity` + XML-Layouts in `res/layout` — **kein AndroidX/Compose** über Media3 hinaus
- **Wiedergabe:** AndroidX **Media3 / ExoPlayer** (HLS, DASH, progressiv)
- **Downloads:** OkHttp mit einer segmentierten Range-Engine; **sshj** für SFTP
- **Streaming-Erkennung:** In-App-Netzwerk-Sniffer über der `WebView`
- **Keine Google Play Services**, keine Analysen, keine mitgelieferten Inhalte
- **Tests:** JUnit auf reinen Kotlin-Modulen (`app/src/test/`)

---

## Anforderungen

- **Android TV** (registriert sich als Leanback-Launcher-App; läuft auch auf Smartphones/Tablets als
  Browser im Querformat)
- **Android 6.0+** (`minSdk 23`, `targetSdk 34`)
- **Keine Google Play Services** erforderlich
- Berechtigungen: Internet, Speicher unter Android 9 und älter (für Downloads) sowie die Berechtigung,
  Android zur Installation von Apps aufzufordern, die du herunterlädst

---

## Nutzungsbereich & Haftungsausschluss

mrowserX ist ein **Webbrowser für allgemeine Zwecke**. Die App hostet, bündelt, indexiert und verlinkt **keine
Inhalte** — sie enthält keine voreingestellten Websites und keine Standard-Lesezeichen; jede Website, die du besuchst, ist
eine, die du selbst eingibst.

Technisch gesehen rendert sie Seiten in einer Standard-Android-`WebView` und beobachtet — wie die integrierten
Entwicklertools eines Browsers — die eigenen Netzwerkanfragen der Seite, um einen Standard-Stream zu erkennen — ein
**HLS**- oder **DASH**-Manifest oder eine einfache Videodatei —, damit sie ihn in einem nativen Player
mit korrekter A/V-Synchronisation abspielen kann. **Sie umgeht weder DRM noch irgendeine technische Schutzmaßnahme**
(DRM-/Widevine-Inhalte bleiben in der WebView), und sie lädt keine Streams herunter und zeichnet keine auf.

Nutze mrowserX **nur, um auf Inhalte zuzugreifen, zu deren Zugriff du berechtigt bist**, und in Übereinstimmung mit
geltendem Recht und den Rechten der Inhalteinhaber. Die Autoren unterstützen oder dulden weder
Urheberrechtsverletzungen noch den unbefugten Zugriff auf geschützte Inhalte. Die Software wird
**„wie besehen“, ohne jegliche Gewährleistung** bereitgestellt — siehe [LICENSE](LICENSE).

---

## Lizenz

Veröffentlicht unter der **MIT License** — siehe [LICENSE](LICENSE). Mitgelieferte Blocklisten stehen unter
GPL-3.0; siehe [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

## Credits

- **Upstream:** [mrowser](https://github.com/m-salehi-v/mrowser) von m-salehi-v — der
  ursprüngliche Browser, Stream-Sniffer und native Player, auf dem dieser Fork aufbaut.
- Gebaut auf der AndroidX-Bibliothek **Media3 / ExoPlayer** für HLS-, DASH- und progressive
  Wiedergabe, **OkHttp** für Downloads und **sshj** für SFTP.
