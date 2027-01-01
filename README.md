# Yozora 夜空

A calm, dark-first anime tracking and discovery app for Android, built with Jetpack Compose on top of
[AniList](https://anilist.co).

## Features

- **Home, Search and genres:** browse what is airing, popular and upcoming, with filters.
- **Show pages:** synopsis, trailer, cast and voice actors, related titles, and links to licensed places to watch.
- **Library:** your AniList lists, with status, episode progress and score.
- **Schedule:** the week's episodes in your time zone, with a countdown and reminders.
- **Notifications:** new episodes of shows you are watching, first episodes of shows you plan to watch, and your
  reminders.
- **Appearance:** five dark themes, a choice of fonts and two navigation bar styles.

## Stack

- Kotlin, Jetpack Compose, Material 3 (mapped onto Yozora's own colour roles)
- Navigation Compose, Hilt, DataStore
- OkHttp, kotlinx.serialization, Coil
- WorkManager for notifications
- minSdk 26, targetSdk 37

## Structure

```
app/src/main/java/com/king_grey/yozora/
├── data/
│   ├── models/         Plain types: titles, library entries, settings, notifications
│   ├── remote/         AniList client, queries, DTOs and mappings
│   ├── local/          Saved account and offline snapshots
│   └── repositories/   What the screens read from and write to
├── di/                 Hilt modules
├── navigation/         Routes, tabs, NavHost and transitions
├── notifications/      Background checks, reminders and the system notifications
├── ui/                 One folder per feature, plus components/ and theme/
└── utils/              Small helpers
```

Screens read colours through `Yozora.colors` and text through `MaterialTheme.typography`
or `YozoraText`. They never use raw hex values.

## Build and test

```sh
./gradlew assembleDebug
./gradlew test
```

## Sign-in

Sign-in uses AniList's implicit grant, so no client secret ships in the app. To use your own AniList API client,
set its redirect URL to `yozora://auth` and change `ClientId` in `data/remote/anilist/AniListAuth.kt`.

## Title logos and skip times

Title logos come from [TMDB](https://www.themoviedb.org). Add your API Read Access Token to `local.properties` as
`tmdbToken=...`, or set `YOZORA_TMDB_TOKEN` (the release workflow reads a secret of that name). Without it the app
builds and runs with no logos. The token ends up inside the APK, so use one you can revoke.

[arm.haglund.dev](https://arm.haglund.dev/docs) matches AniList shows to TMDB entries. Opening and ending times
come from [AniSkip](https://aniskip.com).

This product uses the TMDB API but is not endorsed or certified by TMDB.

## Notifications

The app checks AniList about once an hour when there is a connection. Android may delay checks and reminders to
save battery. Air times are the broadcast times AniList lists, which can be earlier than a streaming service
publishes the episode.

## Release signing

Release builds are signed only when a key is configured. The key is never committed.

Create one once, and keep a backup: an update signed with a different key cannot be installed over the old app.

```
keytool -genkeypair -v -keystore release.jks -alias yozora -keyalg RSA -keysize 2048 -validity 10000
```

**On your machine,** put `release.jks` in the project root with a `keystore.properties` beside it:

```
storeFile=release.jks
storePassword=...
keyAlias=yozora
keyPassword=...
```

Then run `./gradlew assembleRelease`.

**For the "Build Release APK" workflow,** add these repository secrets under Settings, Secrets and variables, Actions:

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Output of `base64 -w0 release.jks` (macOS: `base64 -i release.jks`) |
| `KEYSTORE_PASSWORD` | The store password |
| `KEY_ALIAS` | `yozora` |
| `KEY_PASSWORD` | The key password (`keytool` uses the store password by default) |

## Themes

`AppTheme`: Black (default), Midnight, Dusk, Forest and Ember. All five palettes are checked for WCAG AA text
contrast in `PaletteContrastTest`.

## Fonts and icons

| Font | Use |
| --- | --- |
| System (default), Geist | Text, picked in Settings |
| Geist Mono | Numbers, timers, episode counters |
| Shippori Mincho | Wordmark and quiet moments |
| Anton | Outlined rank numerals |

Font files are in `res/font`, with their SIL OFL licences in `licenses/fonts/`.

Icons are the design's own stroke vector drawables in `res/drawable/ic_*.xml` (24 grid, 1.75 stroke, round caps).
Tint them with `Icon(tint = ...)`; don't use Material icons.
