# PressQuote Studio 360 vertical slice verification

Date: 2026-12-19  
Branch: `cursor/studio360-vertical-slice-e0d4`  
Package: `com.printcostpro.app`  
Build: debug  
Command: `./gradlew testDebugUnitTest :core:common:test :app:assembleDebug`

## Code / unit / build checks

| Check | Result |
| --- | --- |
| Unit tests | 86 tests, 0 failures, 0 errors |
| Debug assemble | Passed |
| Acceptance math (including 141.75 and 333 loss) | Passed in `AcceptanceMathTest` |
| Customer PDF layout (A4 + Letter footer, shop name, quote number, dates, unit price, no private leaks) | Passed in `CustomerPdfLayoutTest` |
| Calculator method working copies | Passed in `MethodSwitchingTest` |
| Quote number / customer / recipe uniqueness | Passed |
| Forbidden brand strings (`terafort`, `Pressmark`) | None found in source |

APK: `/opt/cursor/artifacts/PressQuote-studio360-slice-debug.apk`  
Size: 25,389,052 bytes

## Visual / device checks

No emulator or physical device was attached (`adb devices` listed none). No 360 × 800 Android captures, overlays, or pixel diffs were produced.

Allowed verdicts used below: `Exact match`, `Approved variation`, `Needs correction`, `Unverified`.

| ID | State | Light visual | Dark visual | Interaction |
| --- | --- | --- | --- | --- |
| 01 | Splash | Unverified | Unverified | Unverified |
| 02 | Language | Unverified | Unverified | Unverified |
| 03 | Costing introduction | Unverified | Unverified | Unverified |
| 04 | Sheet introduction | Unverified | Unverified | Unverified |
| 05 | Quote introduction | Unverified | Unverified | Unverified |
| 06 | Job home | Unverified | Unverified | Unverified |
| 08 | DTF and DTG | Unverified | Unverified | Unverified |
| 31 | Quote builder | Unverified | Unverified | Unverified |
| 35 | Free preview | Unverified | Unverified | Unverified |
| 75 | Yearly plan | Unverified | Unverified | Unverified |
| 93 | Compare order sizes | Unverified | Unverified | Unverified |
| 94 | Review sample rates | Unverified | Unverified | Unverified |
| 95 | Below cost warning | Unverified | Unverified | Unverified |

Counts for the 190-row full catalog: Exact match 0, Approved variation 0, Needs correction 0, Unverified 190.

States 07, 09–30, 32–34, 36–74, and 76–92 remain outside this vertical slice. The debug launcher can open 01–95; unimplemented IDs show a review placeholder.

## Remaining blockers

- Install the debug APK on a 360 × 800 mdpi emulator or device and capture Light/Dark pairs for the slice IDs.
- Compare those captures with the supplied HTML PNGs before assigning any visual verdict other than `Unverified`.
