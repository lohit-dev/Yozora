# Yozora 夜空

A calm, dark-first anime streaming app for Android, built with Jetpack Compose.

## Stack

- Kotlin, Jetpack Compose, Material 3 (mapped onto Yozora's own colour roles)
- Navigation Compose, AndroidX SplashScreen, DataStore (saved settings)
- minSdk 26, targetSdk 37

## Structure

```
app/src/main/java/com/king_grey/yozora/
├── MainActivity.kt          Edge-to-edge, splash (held until settings load), theme host
├── YozoraApplication.kt     Creates the AppContainer
├── data/
│   ├── models/              UserSettings, NavStyle
│   └── repositories/        SettingsRepository (DataStore)
├── di/                      AppContainer: app-wide objects handed to ViewModel factories
├── navigation/              AppDestination (routes, tabs), AppNavigation (NavHost), NavTransitions
├── ui/
│   ├── components/          Shared pieces: PillButton, Enter, fadeBottom, the two bottom bars
│   ├── debug/               ThemeShowcase, a temporary screen for checking themes and fonts
│   ├── onboarding/          OnboardingScreen, OnboardingSampleData, components/ (PosterWall)
│   ├── placeholder/         Stand-in screen for tabs that are not built yet
│   ├── settings/            AppearanceScreen, SettingsViewModel, components/ (cards, previews)
│   └── theme/               Colour roles, the AppTheme options, fonts, type scale, motion
└── utils/                   Refresh rate request, enum parsing
```

Each feature folder under `ui/` holds its screen, its ViewModel and sample data, and a `components/`
folder for the pieces that have their own file and preview.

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
`scripts/prepare-fonts.sh <folder>` rebuilds `res/font` from a Google Fonts download of the four families
(needs `pip install fonttools`). The SIL OFL licences are kept in `licenses/fonts/`.

## Build and test

```
./gradlew assembleDebug
./gradlew test
```

## Navigation style

Appearance lets you pick the bottom bar: `NavStyle.Flat` (the design's bar) or `NavStyle.Material3`
(stock NavigationBar with the indicator pill, coloured from the active theme). Theme and style are
saved with DataStore and restored on launch.

## Icons

All icons are the design's own set, stored as stroke vector drawables in `res/drawable/ic_*.xml`
(24 grid, 1.75 stroke, round caps). Tint them with `Icon(tint = ...)`; never use Material icons.
