# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

People who want a healthier balance with selected apps and a way to practice chosen school subjects during intentional breaks. The current project was built for personal use on a Samsung S24 Ultra; broader audience assumptions remain open.

## Product Purpose

StudyLock helps people set daily limits on selected apps, then offers a short subject quiz as a way to earn a temporary unlock. It also supports sleep hours, usage history, and home-screen widgets. The user chose balanced digital wellbeing as the product's primary direction.

## Positioning

The app pairs user-controlled app limits with short practice in user-selected subjects as an optional path to extra time. Users can always turn blocking off.

## Operating Context

Android phones. Users select apps, set per-app daily limits and optional advance reminders, grant Usage Access and enable the accessibility service, then monitor usage and adjust quiz level and sleep hours. All data and quiz activity stay on-device; reminder notifications use Android's notification permission.

## Capabilities and Constraints

- Native Kotlin and Jetpack Compose Android application; minimum Android 10.
- App selection, per-app limits and optional local warnings before a limit, usage tracking, accessibility-based blocking, selectable subject quizzes, temporary quiz unlocks, cooldowns and override, two daily five-minute Quick peeks with a two-hour cooldown, weekly stats, sleep mode, and usage/review/progress widgets.
- No account or ads. The app checks public GitHub Releases for updates; personal usage and quiz data remain on-device.
- B1 quizzes and long-term spaced repetition scheduling are not implemented.
- Accessibility service and usage access permissions are required for enforcement and usage measurement.

## Brand Commitments

The product name is StudyLock. Existing copy describes its tone as gentle friction, not a cage; users remain in control and can disable blocking. The user selected balanced digital wellbeing as the primary product direction.

## Evidence on Hand

The repository's README and Android implementation document the current feature set. No external research, customer evidence, or testimonials are present; do not invent them.

## Product Principles

- Keep users in control of their limits and blocking.
- Make app usage and enforcement status understandable.
- Make subject practice useful and approachable.
- Keep personal data and quiz activity on-device.
