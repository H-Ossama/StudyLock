# StudyLock

**Build healthier screen-time habits and use focused practice to earn a little more time.** StudyLock is an on-device Android app for setting limits on selected apps and practicing a subject before unlocking them.

> Your limits stay in your control. StudyLock has no account or ads. Daily release checks use GitHub; app usage and quiz data stay on-device.

**[Visit the StudyLock landing page](https://h-ossama.github.io/StudyLock/)**

## What's new in 1.9.1 Beta

### New

- App search on the Apps screen now uses a compact bottom bar that expands when focused.
- Leaving the Apps screen with unconfirmed selections now asks you to confirm or discard them.
- After an update, StudyLock shows a themed "What's new" card with a shortcut to star the project on GitHub and a feedback button.
- Added an in-app feedback screen that prepares a message for your email app or a pre-filled GitHub Issue.

### Improved

- Added more breathing room inside cards and option rows throughout the app.
- Selected app cards on the Today dashboard now have clear gaps between them instead of touching.
- Confirmation dialogs now share a consistent standard and Liquid Glass design, with Arabic translations for the new screens.

### Fixed

- Language practice quizzes for German, English, and French now keep their questions and answer options in the language being practiced; only explanations follow the selected guidance language.
- Quiz questions, multiple-choice answers, and word-order chips no longer flip direction when Arabic guidance is enabled.
- Recent-answer history in Stats now renders stored questions and answers with the correct text direction.
- The Apps list no longer shifts when the keyboard opens, and Enter or Search closes the keyboard.
- Status bar icons stay visible in Liquid Glass AMOLED when the phone is in dark mode, and Lock and Update screens respect system bar insets.
- Added regression tests for question localization and quiz text direction across all subjects.

See [CHANGELOG.md](CHANGELOG.md) for the full version history.

## What you can do

- **Choose apps and set limits.** Search installed apps, filter by installed, system, or selected, and set a separate daily allowance for each app.
- **Practice the subjects you choose.** Pick quiz subjects during setup, then change them in Settings. Available practice includes German, English, French, Math, Physics, and SVT. Quiz guidance can be set to English, Arabic, or French.
- **See your usage and progress.** The home screen shows today's usage and selected app limits. Stats include weekly usage and quiz practice.
- **Make the app yours.** Choose English or Arabic for the app, Dark or Light mode, or Liquid Glass with background images, AMOLED black, frost, and distortion controls.
- **Set optional guardrails.** Quiet hours pause selected apps overnight. Quick peek offers five minutes of access, up to twice per local day, with a two-hour cooldown. Per-app reminders can warn before a limit.
- **Stay in control.** Passing a quiz grants 15 minutes. Missed questions can return in later rounds, and a clearly labeled override remains available.
- **Check in at a glance.** Home-screen widgets show usage, review prompts, and progress.
- **Keep StudyLock current.** The app checks GitHub Releases daily and alerts you when an update is ready. Tap the alert to download it with a German flashcard, then confirm installation in Android.

## Screenshots

Captured from StudyLock running on a Samsung phone with the Liquid Glass appearance enabled.

| Today | Limits | Apps |
|---|---|---|
| <img src="docs/screenshots/home.png" width="240" alt="Today dashboard with usage and selected app limits"> | <img src="docs/screenshots/limits.png" width="240" alt="Daily limits with app usage and controls"> | <img src="docs/screenshots/apps.png" width="240" alt="Searchable installed-app picker with filters"> |

| Stats | Settings | Lock screen |
|---|---|---|
| <img src="docs/screenshots/stats.png" width="240" alt="Weekly app usage and quiz statistics"> | <img src="docs/screenshots/settings.png" width="240" alt="Subject, theme, language, and permission settings"> | <img src="docs/screenshots/lock.png" width="240" alt="App lock screen with quiz and Quick peek options"> |

## Getting started

1. Choose at least one quiz subject, app language, and appearance during setup.
2. Grant Usage access, enable the StudyLock accessibility service, and allow notifications for limit alerts.
3. Select apps and set a daily limit for each. Change subjects and permissions later in Settings or Android Settings.

## Quiz rules

- A round has five questions. Get at least four right to earn 15 minutes.
- German practice offers A1, A2, and mixed levels, with multiple-choice, fill-in-the-blank, and word-order questions.
- Other selected subjects draw from the bundled school question bank.
- Missed questions can return in later rounds. Long-term spaced repetition scheduling is not implemented yet.

## Build

**Requirements:** Android Studio, JDK 17, Android SDK, and the included Gradle wrapper.

```powershell
.\gradlew.bat :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Android 10 or newer is required.

## Technical overview

- **Platform:** Kotlin, Jetpack Compose, Material 3
- **App blocking:** Accessibility Service with periodic foreground-app checks
- **Usage measurement:** Android UsageStatsManager
- **Storage:** Local preferences and bundled quiz data; no account or remote service
- **Widgets:** Usage, review, and progress widgets

## Sideloading and release notes

The debug APK uses the repository's stable development signing key so successive debug builds can install as updates. Tagged `v*` releases attach this signed APK for the in-app updater. Android requires the user to approve installation, and may ask once to allow StudyLock to install updates. The unsigned release APK remains for manual production signing.

The app uses Android's accessibility service for app blocking and broad package visibility to populate the app picker. Review the applicable Google Play requirements before preparing a public store release.

## Project notes

See [PRODUCT.md](PRODUCT.md) for product context and [TODO.md](TODO.md) for planned work.
