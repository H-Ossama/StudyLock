# Changelog

All notable changes to StudyLock are documented in this file.

## 1.9.1 Beta — 2026-12-31

### Added
- Compact bottom search bar on the Apps screen that expands when focused, with Liquid Glass styling in glass themes.
- Confirmation prompt when leaving the Apps screen with unconfirmed selections, allowing changes to be confirmed or discarded.
- Themed "What's new" dialog shown once after an app update, with shortcuts to star StudyLock on GitHub and send feedback.
- Feedback screen that prepares a message for an email app or a pre-filled GitHub Issue, with fallback from email to GitHub when no email app is available.
- Arabic translations for the new release notes and feedback screens.

### Changed
- Increased inner padding on cards, option rows, quiz answers, permission cards, and onboarding choices across the app.
- Added spacing between selected app cards on the Today dashboard and removed touching dividers in Liquid Glass mode.
- Restyled confirmation dialogs with a shared standard and Liquid Glass surface, including the unconfirmed-changes and system-app prompts.
- Updated system bar handling to use transparent edge-to-edge bars and safe insets on the Lock and Update screens.

### Fixed
- Language practice quizzes for German, English, and French now always keep questions and answer options in the language being practiced. Only explanations follow the selected guidance language.
- Quiz questions, multiple-choice answers, and word-order chips no longer display right-to-left or reverse order when Arabic guidance is enabled.
- Recent-answer history in Stats now renders stored questions and answers with the correct text direction.
- The Apps list no longer shifts when the keyboard opens; Enter or Search closes the keyboard.
- Status bar icons stay visible in Liquid Glass AMOLED when the phone is in dark mode.
- Added regression tests for question localization and quiz text direction across all subjects.

## 1.9.0 Beta

- Current release baseline.
