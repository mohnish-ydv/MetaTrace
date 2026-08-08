# META//TRACE v0.3.1 M3 Build Fix

This patch was produced from the supplied GitHub Actions failure log and the supplied M1-M3 repository.

## Fixed from the CI log
- Replaced AndroidX Core 1.19.0 with 1.17.0 for the API 36 / AGP 8.10.x baseline.
- Replaced Lifecycle 2.11.0 artifacts with 2.9.3.
- Replaced Activity Compose 1.13.0 with 1.11.0, which is compiled with API 36.
- Updated GitHub Actions to Node 24 generations: checkout v6, setup-java v5, setup-android v4, setup-gradle v5, upload-artifact v6.

## Hidden source issues fixed during the audit
- Fixed an invalid positional `TextStyle` argument in `FileHero` that would have failed Kotlin/Compose compilation after dependency resolution succeeded.
- Added cancellation/generation handling so an older scan cannot overwrite a newer selection.
- Changed fingerprinting to fail explicitly if the selected document cannot be reopened rather than silently returning the hash of an empty stream.
- Removed the hash-code-only LazyColumn key to avoid theoretical key collisions in the RAW metadata list.

## Build matrix intentionally preserved
- compileSdk / targetSdk: 36
- Android Gradle Plugin: 8.10.1
- Gradle: 8.11.1
- JDK: 17 in CI
- Kotlin / Compose compiler plugin: 2.3.20

The Android build must be executed by GitHub Actions or a local Android SDK environment. The delivery environment used for this patch does not contain an Android SDK, so no fake local `assembleDebug` success is claimed.
