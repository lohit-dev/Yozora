# Yozora 夜空

A calm, dark-first anime streaming app for Android, built with Jetpack Compose.

## Stack

- Kotlin, Jetpack Compose, Material 3 (mapped onto Yozora's own colour roles)
- Navigation Compose, AndroidX SplashScreen
- minSdk 26, targetSdk 37

## Structure

```
app/src/main/java/com/king_grey/yozora/
├── MainActivity.kt          Edge-to-edge, splash, theme state
└── ui/
    ├── theme/               Colour roles, the AppTheme options, fonts, type scale, motion
    ├── components/          Shared pieces (PillButton, fadeBottom)
    ├── navigation/          Routes, tabs, NavHost and the bottom bar
    ├── onboarding/          First screen and its poster wall
    ├── screens/             Placeholders for tabs that are not built yet
    └── debug/               ThemeShowcase, a temporary screen for checking themes and fonts
```

Screens read colours through `Yozora.colors` and text through `MaterialTheme.typography`
or `YozoraText`. They never use raw hex values.

## Themes

`AppTheme`: Black (default), Midnight, Dusk, Forest and Ember. Switching fades every colour role.
All five palettes are checked for WCAG AA text contrast in `PaletteContrastTest`.

Icons are vector drawables in `res/drawable` (`ic_*.xml`), tinted at the call site.

## Fonts

| Font | Use | File |
| --- | --- | --- |
| Geist (variable) | All UI text | `geist.ttf` |
| Geist Mono (variable) | Numbers, timers, episode counters | `geist_mono.ttf` |
| Shippori Mincho | Wordmark and quiet moments | `shippori_mincho_{medium,bold}.ttf` |
| Anton | Outlined rank numerals | `anton.ttf` |

Shippori Mincho is subset to Latin, kana and 夜空. Any other kanji falls back to the system font.
`scripts/fetch-fonts.sh` re-downloads and re-subsets everything (needs `pip install fonttools`).

## Build and test

```
./gradlew assembleDebug
./gradlew test
```
