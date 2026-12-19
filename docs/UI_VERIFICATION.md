# PressQuote UI Implementation & Verification

This document records the 8-step verification standard used for the PressQuote v3 UI pass.

## 1. Reference establishment
Use the official PressQuote v3 package as the source of truth:
- Adaptive icon: `pressquote_foreground.xml` + `pressquote_blue` (`#193FEB`)
- Color tokens: `Design/colors.json`
- Brand lockup: PQ mark, `PRESSQUOTE` wordmark, tagline `Cost it. Quote it. Print it.`

## 2. Measurement recording
Record the intended dp/sp values before changing layout:
- Splash mark `120.dp`, wordmark `58.sp`, tagline `18.sp`
- Header mark `35.dp`, wordmark `29.sp`
- Touch targets `>= 48.dp`
- Cards `13.dp`, fields `9.dp`, primary buttons `10.dp`, sheets `28.dp`

## 3. Layout / dp / sp fidelity
Compare implemented Compose measurements against the recorded values. Fix clipping, wrapping, and token mismatches before claiming fidelity.

## 4. Capture matching
Capture emulator or device screenshots of Splash, Onboarding, Language Picker, Calculator, Job Costs, Gang Sheet, Quote Builder, Saved Quotes, Recipes, Settings, and Paywall.

## 5. Side-by-side, overlay, and pixel-diff checks
Place the capture next to the design reference, overlay at 50% opacity, and run a pixel diff. Do not mark a pixel match unless those captures exist.

## 6. Stress testing
Repeat captures on compact `360.dp` width, large phones, `1.3x`/`2.0x` font scale, and RTL locales.

## 7. Verdict assignment
Assign one verdict per screen:
- `Pass` — measurements and captures match
- `Pass with notes` — functional match, minor visual drift
- `Unverified` — no device/emulator capture available
- `Fail` — clipping, wrong token, or missing brand mark

## 8. Structured report
Every verification report must include:
- Files changed
- UI updated
- Comparison
- Figma / design-pack differences
- Manual testing
- Decision
