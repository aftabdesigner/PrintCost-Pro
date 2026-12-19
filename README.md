# PressQuote

Native Android app for print-shop cost estimating, client quotes, saved recipes, and a value-timed Pro paywall.

**Play Store title:** PressQuote: DTF & Print Cost  
**Visible name:** PressQuote  
**Package / applicationId:** `com.printcostpro.app`

## Modules

| Module | Role |
| --- | --- |
| `:app` | Hilt application, first-run splash/onboarding/shop setup, type-safe navigation, settings |
| `:core:common` | Domain models, dispatchers, five cost calculators |
| `:core:designsystem` | PressQuote color tokens, fonts, theme, safe click, inputs |
| `:core:database` | Room, DataStore, repositories, starter presets |
| `:core:pdf` | Client PDF quotes and FileProvider sharing |
| `:core:billing` | Play Billing wrapper and Free vs Pro entitlement |
| `:core:analytics` | Firebase Analytics + Crashlytics with safe no-op startup |
| `:feature:calculator` | Zero-login calculator with five print modes |
| `:feature:quotes` | Quote preview, photo picker, job history |
| `:feature:recipes` | Saved recipes and material presets |
| `:feature:paywall` | Dark Pro paywall, never shown on launch |

## Requirements

- JDK 17+
- Android SDK 35
- minSdk 26, targetSdk 35, compileSdk 35

## Build and test

```bash
./gradlew testDebugUnitTest :core:common:test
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

- `printcost_pro_yearly` — $49.99/year
- `printcost_pro_monthly` — $5.99/month

The paywall is shown only for Pro outputs: custom PDF branding, a 6th saved job, or gang-sheet batch export.

## Architecture notes

- Clean MVVM with `*Route` (stateful) and `*Screen` (stateless) composables
- Single `StateFlow<UiState>` collected with `collectAsStateWithLifecycle()`
- One-shot events use a buffered `Channel`
- Room and PDF work run on injected IO dispatchers
- No ads and no login wall
