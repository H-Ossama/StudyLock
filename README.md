# DeutschLock

**Build healthier screen-time habits and turn a short language practice into a little more time.** DeutschLock is a native Android app that lets you choose apps, set daily limits, and optionally unlock a blocked app by answering a quick quiz.

> Your limits stay in your control. DeutschLock works on-device and has no account, ads, or network-dependent features.

**[Visit the DeutschLock landing page](https://h-ossama.github.io/DeutschLock/)**

## What you can do

- **Choose apps and set limits.** Search installed apps, filter by installed/system/selected, and set a separate daily allowance for each app. System apps require confirmation before they are added.
- **See what is happening.** The home screen shows today's usage, selected-app limits, and whether the permissions needed for blocking are active. Stats include weekly usage and quiz practice.
- **Choose what to practice.** Select quiz subjects and English, Arabic, or French quiz guidance during setup, then change them later in Settings. German practice offers A1, A2, and mixed levels, with multiple-choice, fill-in-the-blank, and word-order questions.
- **Choose your language and look.** First-run setup and Settings offer English or Arabic, Dark or Light, and Liquid Glass appearance. Arabic uses a right-to-left layout. The glass appearance includes AMOLED black, frost, and distortion controls.
- **Use optional guardrails.** Sleep hours can pause selected apps overnight. Quick peek offers five minutes of access, up to twice per local day, with a two-hour cooldown. Per-app reminders can warn before a limit.
- **Keep the choice yours.** A passed German quiz grants 15 minutes. Missed answers can return in later rounds; a cooldown follows a failed quiz. A clearly labeled override and blocking controls remain available.
- **Check in at a glance.** Home-screen widgets show usage, review prompts, and progress.

## Screenshots

The Limits screenshot below was captured from DeutschLock running on a connected Samsung phone. Other screenshots show the app's main areas.

| Today | Limits | Apps |
|---|---|---|
| <img src="docs/screenshots/home.png" width="240" alt="Today dashboard with usage and selected app limits"> | <img src="docs/screenshots/limits.png" width="240" alt="Daily limits with app usage and the blue add and done icon actions"> | <img src="docs/screenshots/apps.png" width="240" alt="Searchable installed-app picker with filters"> |

| Stats | Settings | Lock screen |
|---|---|---|
| <img src="docs/screenshots/stats.png" width="240" alt="Weekly app usage and quiz statistics"> | <img src="docs/screenshots/settings.png" width="240" alt="Theme, quiz, sleep, and permission settings"> | <img src="docs/screenshots/lock.png" width="240" alt="App lock screen with quiz and Quick peek options"> |

## Getting started

1. Open DeutschLock, choose at least one quiz subject, and set your app language and appearance.
2. Grant **Usage access** and enable the **DeutschLock accessibility service** from the setup screen. Allow notifications for limit alerts.
3. Select apps and set the daily time you want for each one. You can change subjects and permissions later in Settings or Android Settings.

## Quiz rules

- A round has five questions. Get at least four right to earn 15 minutes.
- German practice has A1, A2, and mixed levels, plus multiple-choice, fill-in-the-blank, and word-order formats.
- English-to-German, Arabic-to-German, and Arabic-to-English use bundled vocabulary sets.
- Recent German questions are avoided when possible. Missed questions can be repeated until answered correctly twice in a row.
- B1 content and long-term, day-based spaced repetition are not implemented yet.

## Build

**Requirements:** Android Studio, JDK 17, Android SDK, and the included Gradle wrapper.

```powershell
\.\gradlew.bat :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. On Windows, open the project in Android Studio or install that APK on a test device. Android 10 or newer is required.

## Technical overview

- **Platform:** Kotlin, Jetpack Compose, Material 3
- **App blocking:** Accessibility Service with periodic foreground-app checks
- **Usage measurement:** Android UsageStatsManager
- **Storage:** Local preferences and bundled quiz data; no account or remote service
- **Widgets:** Usage, review, and progress widgets
- **Tests:** Kotlin unit tests for usage math, locking, quiz rounds, sleep schedules, unlocks, and related decision logic

## Sideloading and release notes

The debug APK uses the repository's stable development signing key so successive debug builds can install as updates. It is for development and testing, not a production release. A release APK is unsigned unless a production signing key is configured.

The app uses Android's accessibility service for app blocking and broad package visibility to populate the app picker. Review the applicable Google Play requirements before preparing a public store release.

## Project notes

See [PRODUCT.md](PRODUCT.md) for product context and [TODO.md](TODO.md) for planned work.
