# PrintCost Pro

Native Android MVP for print-shop cost estimating, branded PDF quotes, saved recipes, and a value-timed Pro paywall.

**Package / applicationId:** `com.printcostpro.app`

## Modules

| Module | Role |
| --- | --- |
| `:app` | Hilt application, splash, type-safe navigation, settings |
| `:core:common` | Domain models, dispatchers, five cost calculators |
| `:core:designsystem` | Material 3 theme, safe click, numeric inputs, empty/error states |
| `:core:database` | Room, DataStore, repositories, starter presets |
| `:core:pdf` | Branded `PdfDocument` quotes and FileProvider sharing |
| `:core:billing` | Play Billing wrapper and Free vs Pro entitlement |
| `:core:analytics` | Firebase Analytics + Crashlytics with safe no-op startup |
| `:feature:calculator` | Zero-login calculator with five print modes |
| `:feature:quotes` | Quote builder, photo picker, job history |
| `:feature:recipes` | Saved recipes and material presets |
| `:feature:paywall` | Organic Pro paywall, never shown on launch |

## Requirements

- JDK 17+
- Android SDK 35
- minSdk 26, targetSdk 35, compileSdk 35

## Build and test

```bash
./gradlew testDebugUnitTest
./gradlew :core:common:test
./gradlew :app:assembleDebug
```

## Firebase (`google-services.json`)

Debug builds and unit tests run without Firebase. To enable Analytics and Crashlytics:

1. Create an Android app in the Firebase console with package `com.printcostpro.app`.
2. Download `google-services.json`.
3. Place it at `app/google-services.json`.
4. Rebuild. The Google Services and Crashlytics Gradle plugins apply only when that file is present.

Until then, analytics and crash reporting stay disabled and the app continues to work.

## Play Billing SKUs

Create these subscription products in Play Console:

- `printcost_pro_yearly` — $49.99/year anchor
- `printcost_pro_monthly` — monthly option

The paywall is shown only for Pro outputs: custom PDF branding, a 6th saved job, or gang-sheet batch export.

## Architecture notes

- Clean MVVM with `*Route` (stateful) and `*Screen` (stateless) composables
- Single `StateFlow<UiState>` collected with `collectAsStateWithLifecycle()`
- One-shot events use a buffered `Channel`
- Room and PDF work run on injected IO dispatchers
- No ads and no login wall
