# Origin AtomicLyric — Community Fork (CSGv)

> This is the downstream fork maintained by bilibilicsg.
>
> - Fork: https://github.com/bilibilicsg/Origin-AtomicLyric
> - Upstream (original author ENDDREAM-ZM): https://github.com/ENDDREAM-ZM/Origin-AtomicLyric
> - Based on upstream 1.0.2. Fixes tracks showing the previous song's lyrics, lyrics stuck on the first line, and the island process being killed repeatedly. Adds title/artist/progress support for Kugou, Kugou Lite, NetEase Cloud Music and QQ Music.
> - Upstream is no longer maintained. Downloads, issues and updates live in this fork.

## Latest: 1.0.2-CSGv7

Download: [Release v1.0.2-CSGv7](https://github.com/bilibilicsg/Origin-AtomicLyric/releases/tag/v1.0.2-CSGv7)

### Changes since upstream 1.0.2

**Stability**

- CSGv7: fixes "the island appears then disappears". Hooking `MediaController.getMetadata()/getPlaybackState()` and calling those same methods inside the callback caused infinite recursion and a `StackOverflowError` that killed the island process. A thread-local re-entry guard fixes it.
- CSGv7: fixes missing lyrics in some music apps (QQ Music, Kugou and others). These apps write the current lyric line into the SuperLyric document title, which the module used to compare with the song name and then blank the lyrics on mismatch. A lyric-looking document title is no longer treated as proof of a stale track; the line is left blank for at most 3 seconds after a track change and then rendered normally, with a re-fetch when needed.
- CSGv7: fixes the known QQ Music bug where a track change kept the previous song's lyrics and turned the title into a lyric line. The lyric document is now checked against the media metadata; on mismatch the old lyrics are cleared and re-fetched.

**Lyrics correctness**

- CSGv3: clears the lyric slot on track change so the previous song never keeps scrolling.
- CSGv4: polls playback state every 500 ms to restore progress after a track change.
- CSGv5: reads playback position in-process and broadcasts it, instead of trusting frozen system callbacks.
- CSGv6/CSGv9: supports Kugou, Kugou Lite, NetEase Cloud Music, QQ Music and more, adopting whichever app is actually playing.

**Display**

- The right lyric slot keeps a fixed width; text no longer expands in stutter-steps from the right edge.
- Title and artist prefer media-session metadata and the persistent notification, reducing "title turns into a lyric line".
- On track change the line is briefly blanked until SuperLyric delivers the new lyrics.

### Known issues

- QQ Music lyrics need the upstream SuperLyric QQ adaptation (CSGv2 or newer). With the stock SuperLyric, QQ Music may show no lyrics.
- A few music apps put lyric lines into their notification title. The module filters most of them but may miss some; logs are welcome.
- LSPosed must have both this module and SuperLyric enabled, and the phone must be rebooted.

### Install

1. Install `OriginAtomicLyric-1.0.2-CSGv7.apk`.
2. Enable the module in LSPosed. Its scope is fixed to `com.vivo.systemuiplugin`.
3. Enable [SuperLyric](https://github.com/HChenX/SuperLyric) too (use a CSGv2 build for Kugou/QQ title fixes).
4. **Reboot the phone** so the island process loads the new module.

---

<p align="center">
  <a href="README.md">简体中文</a> · <strong>English</strong>
</p>

<h1 align="center">Origin AtomicLyric</h1>

<p align="center">
  <strong>Bring lyrics into the vivo OriginOS atom island.</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-15%2B-3DDC84?style=flat-square" alt="Android 15+" />
  <img src="https://img.shields.io/badge/ABI-arm64--v8a-64748B?style=flat-square" alt="arm64-v8a" />
  <img src="https://img.shields.io/badge/LSPosed-API%20102-6D28D9?style=flat-square" alt="LSPosed API 102" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-2563EB?style=flat-square" alt="GPL-3.0 license" /></a>
</p>

<p align="center">
  <a href="https://github.com/bilibilicsg/Origin-AtomicLyric/releases"><strong>Download</strong></a> ·
  <a href="#preview">Screenshots</a> ·
  <a href="https://github.com/bilibilicsg/Origin-AtomicLyric/issues">Issues</a>
</p>

---

Origin AtomicLyric is an LSPosed module for the **vivo OriginOS atom island**. It works as a receiver for **SuperLyric**, obtains the full track and lyric data over Binder, and injects it into the system UI plugin's island templates.

The module only targets `com.vivo.systemuiplugin`, does not modify music apps, and uploads no data.

> [!IMPORTANT]
> Enable [SuperLyric](https://github.com/HChenX/SuperLyric) in LSPosed as well. Origin AtomicLyric only receives and renders lyrics.

<a id="preview"></a>
## Screenshots

<p align="center">
  <a href="assets/screenshots/island.jpg"><img src="assets/screenshots/island.jpg" alt="Atom island lyrics" width="100%" /></a>
</p>
<p align="center">
  <sub><strong>Atom island</strong> · left/right lyrics · title and vocals · camera clearance</sub>
</p>

<p align="center">
  <a href="assets/screenshots/app-pages.jpg"><img src="assets/screenshots/app-pages.jpg" alt="App screens" width="100%" /></a>
</p>
<p align="center">
  <sub><strong>App screens</strong> · Home · Island · Settings · About</sub>
</p>

Click an image to view the original. Screenshots come from different devices and configurations.

## Features

| Area | Description |
| :--- | :--- |
| **Lyric source** | Receives title, artist and lyrics over the SuperLyric Binder API, updating on track changes |
| **Island layout** | Left and right slots can show title, artist, album, current lyric or next line independently |
| **Typography** | Font size, multi-line scale, weight, italic, narrow Latin font, karaoke colouring |
| **Scrolling & animation** | Speed, delay, loop and multiple lyric transition animations |
| **Camera clearance** | Calculates inner margins from the system cutout and vendor `mCenterCutout` |
| **Configuration** | One-tap backup and restore of every setting |
| **Diagnostics** | Log level, log viewer and full log export |

## Quick start

1. Install `OriginAtomicLyric-1.0.2-CSGv7.apk`.
2. Enable the module in LSPosed. Its scope is fixed to `com.vivo.systemuiplugin`.
3. Enable [SuperLyric](https://github.com/HChenX/SuperLyric) in LSPosed.
4. **Reboot the phone** (or tap the restart button on the home page to restart the island component).
5. Play music and adjust the island layout and typography as needed.

## Compatibility

- System: OriginOS 5/6/7 (tested on OriginOS 7)
- ABI: arm64-v8a
- Support: Android 15 and above
- Framework: LSPosed / libxposed API 102
- Music apps: Kugou Music, Kugou Lite, NetEase Cloud Music, QQ Music, Ximalaya and more (lyrics come from SuperLyric)

Injection is limited to the `:island` process of `com.vivo.systemuiplugin`. Other ROMs and non-OriginOS devices are not supported.

## Development and building

Requires JDK 21 and Android SDK (compileSdk 37, buildTools 37.0.0).

```bash
gradle assembleRelease
```

The APK is written to `app/build/outputs/apk/release/app-release.apk`.

Release builds are signed (v3 only) with the keystore described in `keystore.properties` at the repository root:

```properties
storeFile=/path/to/keystore.jks
storePassword=…
keyAlias=…
keyPassword=…
```

Without that file the release build falls back to the debug signature.

## Credits and license

- [libxposed](https://github.com/libxposed/api) — module API and framework service
- [SuperLyric](https://github.com/HChenX/SuperLyric) / [SuperLyricApi](https://github.com/HChenX/SuperLyricApi) — lyric publishing and Binder API
- [Miuix](https://github.com/miuix-kotlin-multiplatform/miuix) — UI components
- [Jetpack Compose](https://developer.android.com/jetpack/compose) — UI toolkit
- [HyperIsland](https://github.com/1812z/HyperIsland) — colour palettes and implementation reference for the about page gradient

Released under the **GNU General Public License v3.0**. See [LICENSE](LICENSE).
