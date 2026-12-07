**Language:** [English](README.md) · [Bahasa Indonesia](README.id.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · [Tiếng Việt](README.vi.md) · [Deutsch](README.de.md) · [한국어](README.ko.md) · **Español**

# mrowserX — Navegador para Android TV para ver vídeo en streaming

> Un **navegador para Android TV** que solo se instala por sideload y sirve para **ver vídeo de sitios web para los que tu televisor no tiene aplicación**. Detecta automáticamente el flujo de vídeo de la página (**HLS**, **DASH** o un archivo de vídeo normal) y lo reproduce en un reproductor nativo **Media3 / ExoPlayer** como es debido — con **sincronización correcta de audio y vídeo**, selección de calidad y de pista de audio, y **subtítulos que puedes reajustar mientras ves el vídeo** — con un **cursor de ratón virtual controlado con el D-pad** para llegar hasta allí con el mando a distancia. No requiere Google Play Services.

[![Build](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml/badge.svg)](https://github.com/abiqnurmagedov17/mrowserX/actions/workflows/build.yml)
[![Latest release](https://img.shields.io/github/v/release/abiqnurmagedov17/mrowserX?sort=semver)](https://github.com/abiqnurmagedov17/mrowserX/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform: Android TV](https://img.shields.io/badge/platform-Android%20TV-success.svg)](#requisitos)

---

## Un fork de mrowser

**mrowserX** es un fork de [**mrowser**](https://github.com/m-salehi-v/mrowser), creado por
[m-salehi-v](https://github.com/m-salehi-v). El proyecto original aporta el navegador, el
detector de flujos y el reproductor nativo; este fork conserva todo eso y añade su propio motor
de descargas, protocolos adicionales, más idiomas y algunos cambios en la interfaz. El proyecto
original recibe su reconocimiento en la propia aplicación (Ajustes → Acerca de) y también aquí,
y el proyecto sigue bajo la misma
**licencia MIT** — consulta [Licencia](#licencia).

El nombre del paquete de Android sigue siendo `net.mrowser`, así que una compilación de mrowserX se instala sobre una
instalación existente de mrowser/mrowserX y conserva sus ajustes, favoritos e historial.

> **mrowserX no aloja ningún contenido ni rompe ningún DRM.** No incluye sitios ni marcadores predefinidos,
> y solo reproduce los flujos estándar (HLS, DASH o un archivo de vídeo normal) que la página que
> estás visitando ya ha cargado en tu propia sesión del navegador — el contenido protegido con DRM/Widevine
> permanece en el WebView. Consulta [Alcance de uso y descargo de responsabilidad](#alcance-de-uso-y-descargo-de-responsabilidad).

---

## Qué hace

Abre un sitio en tu televisor, reproduce su vídeo y mrowserX entregará el flujo a un reproductor de verdad en lugar
de al WebView:

1. **Encuentra el flujo real automáticamente.** Mientras navegas, mrowserX **inspecciona el tráfico de red
   de la página en busca de un flujo de vídeo** — un manifiesto HLS (`.m3u8`), un manifiesto DASH (`.mpd`) o un
   archivo de vídeo normal (`.mp4`, `.m4v`, `.webm`, `.mkv`) — y muestra un botón de reproducción en cuanto
   aparece uno.
2. **Lo reproduce como es debido.** El flujo se entrega a una actividad nativa de **Media3 / ExoPlayer** — con
   el User-Agent, el Referer y las cookies de la sesión adjuntos para que siga funcionando — para lograr una **sincronización
   correcta de audio y vídeo**, selección de calidad y pista de audio, y **ajuste del tiempo de los subtítulos en directo**
   (±0.5s por pulsación, sin recargar el búfer). No es el reproductor del WebView.
3. **Llega hasta allí con un D-pad.** Un **cursor de ratón virtual**, dibujado como una flecha al estilo de PC
   (se convierte en una mano mientras se mantiene pulsado OK), se controla por completo con el pad direccional
   del mando y el botón OK, así que cualquier sitio web pensado para ratón y puntero se puede navegar desde el sofá.

---

## Características

Todo lo que hace mrowser en su versión original, incluido:

- **Detección automática de flujos y traspaso al reproductor** — HLS, DASH y archivos progresivos detectados a partir de
  las propias solicitudes de la página; un manifiesto tiene prioridad sobre un archivo normal.
- **Reproducción nativa con Media3 / ExoPlayer** — sincronización correcta de audio y vídeo, selección de calidad, pista de audio y
  velocidad de reproducción.
- **Sincronización de subtítulos en directo** — subtítulos VTT/SRT cargados aparte y renderizados por la aplicación, con el tiempo ajustable
  **±0.5s por pulsación** (limitado a ±30s), al instante y sin recargar el búfer.
- **Bloqueo de anuncios** — las solicitudes a hosts conocidos de anuncios y pop-unders se responden con un sustituto
  vacío; se puede permitir un sitio concreto desde la barra del navegador, con un contador de bloqueos.
- **Pantalla de inicio con favoritos** (exportación/importación, incluido `bookmarks.html` de los navegadores
  de escritorio), **historial de navegación**, **sitio de escritorio** y **zoom** por sitio, y una pantalla de error
  en lenguaje claro cuando una página no se carga.
- **Solo por sideload, sin Google Play Services**, `minSdk 23`.

Añadido o cambiado en este fork:

- **Su propio motor de descargas multihilo** — los archivos se descargan en segmentos paralelos
  (1/2/4/8 hilos, a elegir en Ajustes) en lugar de pasar por el DownloadManager de Android, con
  un medidor de velocidad preciso de ventana deslizante y tiempo estimado de llegada. Los segmentos se reintentan por separado cuando se
  corta una conexión, sin volver a descargar los bytes que ya están en el disco.
- **Pausa y reanudación que sobreviven a un reinicio** — el estado de la descarga (URL, progreso por segmento,
  ETag/Last-Modified) se guarda, así que una descarga en pausa sigue apareciendo en la lista cuando se vuelve a abrir la aplicación
  y se reanuda desde el último byte siempre que el servidor admita solicitudes HTTP Range;
  si el servidor lo rechaza, la descarga empieza de nuevo y la fila lo indica.
- **Descargas SFTP** — introduce una dirección `sftp://user@host/path` y el archivo se descargará
  por SSH (mediante [sshj](https://github.com/hierynomus/sshj)), con pausa/reanudación por desplazamiento de bytes.
  La clave de host del servidor se fija en el primer uso (trust-on-first-use) y una clave cambiada se
  rechaza; las contraseñas se conservan solo en memoria, nunca se guardan.
- **Descargas HTTPS con TLS moderno** (TLS 1.2/1.3) con verificación completa de certificados de la plataforma,
  cookies de la sesión del WebView reenviadas a las descargas que las necesitan, y descompresión
  gzip para transferencias de un solo flujo.
- **Una barra de direcciones que se queda donde la dejas** — la barra de direcciones flotante dentro de la página ya
  no se oculta sola; la ocultas con su propio botón y la recuperas desde la pequeña
  pestaña que permanece en pantalla. Tu elección se recuerda.
- **8 idiomas de interfaz** — inglés, bahasa indonesio, chino simplificado, japonés,
  vietnamita, alemán, coreano y español, que se pueden cambiar en Ajustes (o seguir el idioma del
  sistema).
- **Actualizaciones desde este repositorio dentro de la aplicación** — la comprobación de actualizaciones lee las GitHub
  Releases de este fork, y la pantalla Acerca de puede comprobarlas cuando se lo pides.

---

## Instalación (sideload en Android TV)

mrowserX **solo se instala por sideload** — no está en la Play Store y no necesita Google Play Services.

1. Descarga `mrowserX-1.6.0-release.apk` (o el APK más reciente) desde la
   página de [**Releases**](https://github.com/abiqnurmagedov17/mrowserX/releases) de este
   repositorio.
2. Pasa el APK a tu dispositivo Android TV de cualquiera de estas formas:
   - una memoria USB + una aplicación de gestión de archivos, o
   - una aplicación auxiliar de sideload (p. ej., "Send files to TV" / "Downloader"), o
   - `adb install mrowserX-1.6.0-release.apk` desde un ordenador.
3. Cuando se te pida, permite **instalar desde orígenes desconocidos** para la aplicación instaladora.
4. Inicia **mrowserX** desde el lanzador de Android TV (se registra como aplicación de lanzador Leanback).

### Actualizaciones

mrowserX comprueba las GitHub Releases de **este repositorio** en busca de una nueva versión estable y, cuando
la hay, la ofrece en la pantalla de inicio y en Ajustes → Acerca de → **Buscar actualizaciones**.
El nuevo APK se descarga en la página de Descargas de la aplicación; **Instalar** desde allí lo entrega al
instalador propio de Android. Nunca se instala nada sin que pulses, y como cada versión está
firmada con la misma clave, las actualizaciones se instalan en el mismo lugar conservando tus ajustes, favoritos e historial.

[Obtainium](https://github.com/ImranR98/Obtainium) también puede seguir las versiones de este repositorio
por ti — añade `https://github.com/abiqnurmagedov17/mrowserX` como fuente de aplicaciones.

---

## Uso / controles del mando a distancia

mrowserX se controla por completo con un **mando con D-pad** estándar (pad direccional + OK + BACK, además de
MENU cuando el mando lo tiene).

| Control | Acción |
| --- | --- |
| **Flechas del D-pad** | Mover el cursor de ratón virtual (con aceleración y detección de bordes) |
| **OK / Centro** | Hacer clic en la posición del cursor (el cursor muestra una mano mientras está pulsado) |
| **Pulsación larga de OK** | Alternar entre el modo **CURSOR** (puntero libre) y el modo **FOCUS** |
| **D-pad mantenido en el borde superior / inferior** | Desplazar — en el cursor, así que una superposición o un cuadro de diálogo de cookies con su propia barra de desplazamiento también se desplaza |
| **MENU** *o* **pulsación larga de BACK** | Abrir la barra del navegador / de direcciones para escribir una dirección o una búsqueda |
| **BACK** (toque) | Retroceder un paso: barra del navegador → historial del WebView → "¿Cerrar esta página?" → inicio |
| **★ (botón de favorito)** | Añadir/quitar la página actual de favoritos |
| **Botón del escudo** | Permitir/bloquear anuncios en el sitio actual (muestra un recuento de solicitudes bloqueadas) |
| **Botón de Descargas** | Abrir la página de Descargas |
| **⋯ (menú de la página)** | Interruptor de **Sitio de escritorio** y **Zoom** para el sitio actual |

En el **reproductor nativo**: **BACK** vuelve al navegador, el **engranaje** abre la calidad /
pista de audio / velocidad de reproducción, y el **cuadro de sincronización de subtítulos** (arriba a la izquierda) activa o desactiva los subtítulos y
ajusta su tiempo ±0.5s en directo.

En la **página de Descargas**, el menú de una fila ofrece **Pausar** / **Reanudar** para las descargas gestionadas
por el motor integrado, junto a Reproducir, Instalar, Abrir y Eliminar para los archivos terminados.

---

## Compilación desde el código fuente

**Cadena de herramientas:** JDK 17 · AGP 9.1.1 (Kotlin integrado) · Gradle 9.3.1 · `compileSdk 36` /
`minSdk 23` / `targetSdk 34`. Las versiones de las dependencias están fijadas en `gradle/libs.versions.toml`
(catálogo de versiones).

```bash
./gradlew test               # unit tests (JVM, no device needed)
./gradlew assembleDebug      # debug APK   -> app/build/outputs/apk/debug/
./gradlew assembleRelease    # signed APK  -> app/build/outputs/apk/release/  (needs keystore.properties; unsigned if absent)
```

**Firma de la versión de lanzamiento.** Las compilaciones de lanzamiento leen un `keystore.properties` ignorado por git en la raíz del
proyecto (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`); si no está, el APK
de lanzamiento se genera sin firmar. El keystore en sí nunca se incluye en un commit.

---

## Pila tecnológica

- **Lenguaje:** Kotlin (un único módulo de Gradle `:app`)
- **IU:** `Activity` del framework + diseños XML en `res/layout` — **sin AndroidX/Compose** más allá de Media3
- **Reproducción:** **Media3 / ExoPlayer** de AndroidX (HLS, DASH, progresivo)
- **Descargas:** OkHttp con un motor segmentado por Range; **sshj** para SFTP
- **Detección de streaming:** sniffer de red dentro de la aplicación sobre el `WebView`
- **Sin Google Play Services**, sin analíticas, sin contenido incluido
- **Pruebas:** JUnit en módulos de Kotlin puro (`app/src/test/`)

---

## Requisitos

- **Android TV** (se registra como aplicación de lanzador Leanback; también funciona en teléfonos/tabletas como un
  navegador en horizontal)
- **Android 6.0+** (`minSdk 23`, `targetSdk 34`)
- **No se requiere** Google Play Services
- Permisos: Internet, almacenamiento en Android 9 y versiones anteriores (para las descargas), y permiso para
  pedir a Android que instale las aplicaciones que descargas

---

## Alcance de uso y descargo de responsabilidad

mrowserX es un **navegador web de uso general**. No aloja, incluye, indexa ni enlaza **ningún
contenido** — no incluye sitios predefinidos ni marcadores por defecto; cada sitio que visitas es
uno que escribes tú mismo.

Técnicamente, renderiza las páginas en un `WebView` estándar de Android y — como las herramientas para desarrolladores
integradas en un navegador — observa las propias solicitudes de red de la página para detectar un flujo estándar — un
manifiesto **HLS** o **DASH**, o un archivo de vídeo normal — y así poder reproducirlo en un reproductor nativo
con una sincronización correcta de audio y vídeo. **No elude el DRM ni ninguna medida de protección tecnológica**
(el contenido con DRM/Widevine permanece en el WebView), y no descarga ni graba flujos.

Usa mrowserX **solo para acceder a contenido que estás autorizado a ver**, y en cumplimiento de la
legislación aplicable y los derechos de los propietarios del contenido. Los autores no respaldan ni aprueban
la infracción de derechos de autor ni el acceso no autorizado a contenido protegido. El software se proporciona
**"tal cual", sin garantía de ningún tipo** — consulta [LICENSE](LICENSE).

---

## Licencia

Publicado bajo la **licencia MIT** — consulta [LICENSE](LICENSE). Las listas de bloqueo incluidas son
GPL-3.0; consulta [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).

## Créditos

- **Proyecto original:** [mrowser](https://github.com/m-salehi-v/mrowser) de m-salehi-v — el
  navegador, el detector de flujos y el reproductor nativo originales sobre los que se construye este fork.
- Construido sobre la biblioteca **Media3 / ExoPlayer** de AndroidX para la reproducción HLS, DASH y progresiva,
  **OkHttp** para las descargas y **sshj** para SFTP.
