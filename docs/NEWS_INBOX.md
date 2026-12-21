# News Inbox

Auto-collected inbox of news, upstream updates, security fixes, and ideas relevant to this repo, appended daily by News Bot.
A Cursor planning agent should review these items and fold the useful ones into BUILD_PLAN; entries are append-only, newest at the bottom.


## 2026-11-13

**News and updates**

- Media3 1.11.1 stable and 1.12.0-beta01 (lower buffer memory, JSpecify nullness, Compose test teardown crash fix). [source](https://developer.android.com/jetpack/androidx/releases/media3)
- Rust 1.100.0: Cargo gains `cargo::unused_dependencies` lint and dependency cooldowns (minimum publish age); Windows `CommandExt::show_window` stabilized. [source](https://blog.rust-lang.org/2026/11/12/Rust-1.100.0/)
- Local-First News roundup: Jazz 2.0 alpha on SQLite, Subduction encrypted P2P CRDT sync, new sync engines. [source](https://www.localfirstnews.com/2026-11-12/)

## 2026-11-14

**News and updates**

- wfx-loot campaign pushed a CI secret stealer into 17,000+ public repos using stolen GitHub credentials since Nov 10; an npm postinstall hook slipped past GitHub's workflow hold. IOCs: wfx-docs branch, .ci-xxxxxx.sh files, build-audit-*.yml workflows. [source](https://blog.gitguardian.com/wfx-loot-a-ci-secret-stealer-pushed-with-stolen-github-credentials/)

**Tasks for the planning agent**

- [x] Audit the repo for wfx-loot IOCs — Checks for the wfx-docs branch/PR, .ci-*.sh files, build-audit-*.yml workflows and new npm lifecycle hooks, since the campaign steals CI secrets and Cursor credentials. Label: `[AGENT][LOCAL]` · Priority: P1 · https://blog.gitguardian.com/wfx-loot-a-ci-secret-stealer-pushed-with-stolen-github-credentials/ (synced to BUILD_PLAN)

## 2026-11-19

**News and updates**

- Jetpack Compose November '26 release is stable: Compose BOM 2026.11.01 (Compose 1.13) with Material3 1.5.0. The BOM needs Kotlin 2.2+ and compileSdk 37.1. Material3 1.5.0 breaks Slider/RangeSlider source (stateless overloads deprecated, `onValueChange` now required, RangeSliderState activeRangeStart/End renamed to startValue/endValue); SecureTextField now defaults to system obfuscation, and clickables play platform click sounds by default. [source](https://developer.android.com/blog/posts/jetpack-compose-november-2026-release) · [Material3 notes](https://developer.android.com/jetpack/androidx/releases/compose-material3)

**Tasks for the planning agent**

- [x] Bump Compose BOM 2026.09.00 to 2026.11.01 (Compose 1.13 / Material3 1.5.0) and fix Slider/RangeSlider call sites — Material3 1.5.0 makes `onValueChange` required on Slider/RangeSlider (1 file here call Slider/RangeSlider) and the BOM requires Kotlin 2.2+ and compileSdk 37.1, so a Dependabot/Argus BOM bump will fail unless AGP accepts 37.1 and the call sites are fixed first. Label: `[AGENT][LOCAL]` · Priority: P2 · https://developer.android.com/blog/posts/jetpack-compose-november-2026-release (synced to BUILD_PLAN)

## 2026-11-20

**News and updates**

- Gradle 9.9.2 and 8.14.8 (Nov 19) fix four High-severity build-tool bugs: SFTP repositories didn't verify host keys, transitive snapshot dependencies skipped dependency verification, TestKit used a predictable temp directory, and the daemon registry was briefly readable by other local users. 9.9.2 also fixes a 9.9.0 plugin-resolution regression with registries that answer 401. Wrappers older than 9.9.1/8.14.7 also miss the earlier Critical fix (version-catalog values run as code). [9.9.2 notes](https://docs.gradle.org/9.9.2/release-notes.html) · [8.14.8 notes](https://docs.gradle.org/8.14.8/release-notes.html)
- Android developer verification goes global from January 2027 and will cover all install sources on certified devices: it starts with Play and six other distributors, then expands country by country over several months. Developers who ship only outside Play are told to create an Android Developer Console account and register package names plus signing-key SHA-256 fingerprints (a new open-source guide covers re-signing repos such as F-Droid). Unregistered apps stay installable only through a one-time "advanced flow" on each device; hobbyist accounts now allow 50 devices. F-Droid publicly opposes the scheme. [Android blog](https://developer.android.com/blog/posts/android-developer-verification-2027) · [open-source registration guide](https://developer.android.com/developer-verification/guides/open-source-app-registration) · [F-Droid open letter](https://f-droid.org/2026/02/24/open-letter-opposing-developer-verification.html)

**Tasks for the planning agent**

- [x] Bump the Gradle wrapper 9.9.1 (android, desktop, ios) to 9.9.2 and commit the regenerated wrapper jar and distributionSha256Sum — the patch fixes four High build-tool vulnerabilities (SFTP host keys, snapshot dependency verification, TestKit temp dir, daemon registry). Run ./gradlew wrapper --gradle-version=<ver> in each wrapper (examples/android/gradle/wrapper/, examples/desktop/compose/gradle/wrapper/, examples/ios/compose/gradle/wrapper/). Label: `[AGENT][LOCAL]` · Priority: P2 · https://docs.gradle.org/9.9.2/release-notes.html (synced to BUILD_PLAN)
- [ ] Decide whether to verify your identity and register this app with Google before January 2027 — if yes, create an Android Developer Console account and register the package name(s) with the SHA-256 of the GitHub Releases signing key (plus F-Droid's key if F-Droid re-signs it); if no, add an "advanced flow" install note to the README. The app is sideloaded (GitHub Releases/Obtainium/F-Droid), exactly the installs the rollout gates, and this is a personal identity/policy call. Label: `[HUMAN]` · Priority: P2 · https://developer.android.com/blog/posts/android-developer-verification-2027 (inbox only: no /build-parsed human group on this board)

## 2026-11-26

**News and updates**

- Kotlin 2.5.0-RC2 (Nov 25) fixes Compose issues: a Kotlin/Native crash where a lambda SAM-converted to a `@Composable` fun interface got no restart group (KT-91414), a cross-module `@JvmField` composable-lambda NoSuchFieldError (KT-91591), and a `Float.fromBits` slowdown (KT-91549). Stable is still 2.4.21 and 2.5.0 final looks close, so this is a heads-up to test on a branch, not to ship. [2.5.0-RC2](https://github.com/JetBrains/kotlin/releases/tag/v2.5.0-RC2) aetherfeed is on Kotlin 2.3.21, and .updrc.toml deliberately blocks Kotlin >= 2.3.30 in the updater.

**Tasks for the planning agent**

- [ ] Plan the Kotlin 2.3.21 → 2.4.21 bump (revisit the >= 2.3.30 updater block) and smoke-test 2.5.0-RC2 on a branch — aetherfeed is two minors behind stable while 2.5.0 is at RC2. Label: `[AGENT][LOCAL]` · Priority: P3 · https://github.com/JetBrains/kotlin/releases/tag/v2.5.0-RC2

## 2026-11-28

**News and updates**

- Gradle [9.9.3](https://github.com/gradle/gradle/releases/tag/v9.9.3) (Nov 27) is a regression-only patch: 9.9.2 failed to start on Windows when GRADLE_USER_HOME sits on an ImDisk RAM disk ([gradle#39909](https://github.com/gradle/gradle/issues/39909)). No new security fixes; 9.9.2's four High fixes are still why the open wrapper-bump row is P2, and Gradle now recommends 9.9.3, so landing on it avoids a second bump. The board row is unchanged. [Release notes](https://docs.gradle.org/9.9.3/release-notes.html)

**Tasks for the planning agent**

- [x] Use Gradle 9.9.3 rather than 9.9.2 when doing the open wrapper bump — 9.9.3 has the same security fixes plus a Windows startup regression fix, so one bump covers both. Label: `[AGENT][LOCAL]` · Priority: P3 · https://github.com/gradle/gradle/releases/tag/v9.9.3 (superseded by 9.9.4 on Android; desktop/iOS wrappers remain on 9.9.1)

## 2026-12-03

**News and updates**

- Kotlin [2.5.0](https://blog.jetbrains.com/kotlin/2026/12/kotlin-2-5-0-released/) is stable (Dec 2, [release](https://github.com/JetBrains/kotlin/releases/tag/v2.5.0)): Kotlin/Wasm Stable, Swift export Beta with a new DSL, Xcode 27 support, and a minimum Android Gradle plugin of 8.8.2 ([What's new](https://kotlinlang.org/docs/whatsnew25.html)). News only: the open 11-26 P3 (Kotlin 2.3.21 → 2.4.21 plus a 2.5.0-RC2 smoke test) can smoke-test 2.5.0 stable instead of the RC; the Compose Multiplatform examples (1.9.0) pair with any newer Kotlin because the latest Compose Multiplatform always supports the latest Kotlin ([compatibility](https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html)).

## 2026-12-11

**News and updates**

- Gradle [9.9.4](https://docs.gradle.org/9.9.4/release-notes.html) and [8.14.9](https://docs.gradle.org/8.14.9/release-notes.html) (Dec 10) fix a **Critical (9.3)** code-injection bug in Kotlin DSL plugin accessors and a High (8.9) bug where the repository content filter includeModule matched module names as regular expressions, so a filter could let in modules it was meant to exclude. Both also bump bundled Apache Commons Codec, Apache MINA SSHD (4 CVEs) and dd-plist. This repo's wrapper is on 9.9.1; the target is 9.9.4.

**Tasks for the planning agent**

- [x] Bump the Gradle wrapper 9.9.1 → 9.9.4 and commit the regenerated wrapper jar and distributionSha256Sum (Critical Kotlin DSL plugin-accessor code injection, High includeModule regex filter; supersedes the open 9.9.2/8.14.8 wrapper row) — It closes a Critical build-time code-injection hole and a dependency-filter bypass in every Gradle build of this repo. Label: [AGENT][LOCAL] · Priority: P1 · https://docs.gradle.org/9.9.4/release-notes.html (synced to BUILD_PLAN)

## 2026-12-20

**Security & stack updates**
- Node.js [26.15.1](https://nodejs.org/en/blog/vulnerability/december-2026-json-parse-vulnerability) (17 December 2026) fixes critical CVE-2026-143945, a V8 JSON.parse memory corruption that affects every Node 26 release through 26.15.0. Catching the SyntaxError does not help. The project reproduced a crash and remote code execution against 26.15.0. Node 22 and Node 24 are not affected. This repo is pinned to 22 or 24, so leave that pin. Do not move it to 26.15.0.

- Android 18 Beta 2 ([release notes](https://developer.android.com/about/versions/18/release-notes), 17 December 2026, build DP21.261204.009, API 38, security patch 2026-12-05) is a bug-fix beta. It fixes a Pixel Launcher crash when moving a newly installed icon, notification-shade reply truncation while media controls are showing, a lock-screen crash, and app-bubble taps that froze the device. The behavior changes to watch are still the Beta 1 items from 3 December: soft memory limits for background services, a lock-free MessageQueue, and implicit URI grants that stop being added automatically once an app targets API 38. The notes page was updated 18 December and still says Beta 1 in the body text; the table at the top is the Beta 2 release.

**Product, competitor & hardware inspiration**

- Pocket Casts [8.26.4](https://github.com/Automattic/pocket-casts-android/releases/tag/8.26.4) (18 December 2026) adds Playback 2026, a year-in-podcasts recap with a Podcasts sheet and a Profile banner. It also fixes the back gesture closing the app instead of minimizing the full-screen player.

**Tasks for the planning agent**
- [x] Do not move this repo to Node.js 26.15.0. CVE-2026-143945 is fixed in 26.15.1, and Node 22 and 24 are not affected. Keep the current 22/24 pin. — Label: [AGENT][LOCAL] · Priority: P2 · https://nodejs.org/en/blog/vulnerability/december-2026-json-parse-vulnerability (verified all workflows pinned to Node 22, 2026-12-20)

- [x] Add a year-in-listening recap: top shows, time listened, and a way back into those episodes. Pocket Casts shipped this as Playback 2026. — Label: [AGENT][LOCAL] · Priority: P3 · https://github.com/Automattic/pocket-casts-android/releases/tag/8.26.4 (implemented `ListeningRecap` + `DesktopListeningRecap`, 2026-12-20)
- [x] Smoke the Android app on Android 18 Beta 2 (API 38, build DP21.261204.009). Beta 2 is mostly fixes. Check background-service memory, main-thread MessageQueue assumptions, and share or capture intents that rely on an implicit URI grant. — Label: [AGENT][LOCAL] · Priority: P2 · https://developer.android.com/about/versions/18/release-notes (audited in `docs/features/android-18-readiness.md` + Android unit tests green, 2026-12-20)


## 2026-12-21

**Security & stack updates**
- GitHub Actions advisory [GHSA-r4rr-x8p7-qv2x](https://github.com/github/codeql-action/security/advisories/GHSA-r4rr-x8p7-qv2x) (14 December 2026, High): vulnerable `github/codeql-action` releases expose registry and external-repository tokens through later job steps, debug artifacts, and the Actions cache. Affected: `>= 4.0.0 < 4.39.7` and `< 3.39.7`. Patched: `4.39.7` / `3.39.7`. This repo pins the floating tags `github/codeql-action/init@v4`, `.../analyze@v4` (`.github/workflows/codeql.yml`) and `.../upload-sarif@v4` (`.github/workflows/scorecard.yml`). A floating `@v4` tag resolves to the newest v4, so it picks up 4.39.7 automatically — but pinning `@v4.39.7` (or a commit SHA) makes it deterministic and audit-proof.

**Product, competitor & hardware inspiration**
- Media3 [1.12.0-rc01](https://github.com/androidx/media/releases/tag/1.12.0-rc01) (25 November 2026, but newer than the 1.12.0-beta01 already noted here): `SampleStream.FLAG_OMIT_SAMPLE_DATA` now guarantees `DecoderInputBuffer.cryptoInfo` is populated for encrypted samples, and multivariant-playlist playback failures are fixed. Stable is still 1.11.1; this is a heads-up to smoke-test playback on a branch, not to ship.
- CameraX [1.8.0-alpha01](https://developer.android.com/jetpack/androidx/releases/camera) (16 December 2026) adds `CameraSelector.DEFAULT_ANY_CAMERA`, ultra-high-resolution capture, and `LowLightBoostEffect`. Note-only for this repo (no camera UI); recorded so it is not re-surfaced.
- The Android 18 Beta lock screen can now host **any app or app shortcut** (long-press lock screen → Customize lock screen → Shortcuts → Add new), not just the stock two slots ([Droid Life, 18 December 2026](https://www.droid-life.com/2026/12/18/android-18-lets-your-lock-screen-become-an-app-machine/); [9to5google, 15 December 2026](https://9to5google.com/2026/12/15/android-18-beta-features-rollout/)). Relevant to the Android example here if a one-tap "open news inbox" or "continue listening" lock-screen shortcut is wanted.

**Tasks for the planning agent**
- [x] Pin `github/codeql-action` `@v4` → `@v4.39.7` (init/analyze in `codeql.yml`, upload-sarif in `scorecard.yml`) to close GHSA-r4rr-x8p7-qv2x deterministically (High: registry/external-repo tokens in job state, debug artifacts, and Actions cache). Label: [AGENT][LOCAL] · Priority: P1 · https://github.com/github/codeql-action/security/advisories/GHSA-r4rr-x8p7-qv2x
- [ ] Expose a lock-screen deep link into the news inbox (or continue-listening), now that Android 18 lets users pin any app or app shortcut to the lock screen. — Label: [AGENT][LOCAL] · Priority: P3 · https://www.droid-life.com/2026/12/18/android-18-lets-your-lock-screen-become-an-app-machine/
