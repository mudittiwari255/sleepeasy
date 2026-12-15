# SleepEasy

An Android app to help you fall asleep. Offline, no account, no ads, no tracking.

## Features

**Tonight**
- **Cognitive Shuffle**: a slow voice reads random calm words. Picture each one. Stops racing thoughts.
- **Breathe**: 4-7-8, 4-6 slow and box breathing with a soft circle and gentle vibration.
- **Body scan**: voice-guided progressive muscle relaxation.
- **Sounds**: brown, pink, white noise, rain, ocean, fan. All generated live, mixable, with fade-out timer. Keeps playing with the screen off.
- **Brain dump**: write worries down so your head can let go.
- **Can't sleep?**: CBT-I stimulus-control steps.

**Routine**
- **Morning diary** (3 questions) that suggests a CBT-I sleep window after 3 nights.
- **Fixed wake alarm**, set in your Clock app.
- **Wind-down reminder** notification.

**By design**: pure black and dim red UI, auto-dimmed screen, no clock, no sleep scores.

## Install

Grab the APK from [Releases](../../releases) (built from `main`), or from the Actions run artifacts for any branch.

## Build locally

JDK 17 + Android SDK, then `gradle assembleRelease`.

## Optional: stable release signing

Without secrets, CI signs with a cached debug key. To use your own key, add repo secrets
`SIGNING_KEYSTORE_B64` (base64 of a PKCS12 keystore, alias `sleepeasy`) and `SIGNING_PASSWORD`.
