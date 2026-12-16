# LinguaForge

LinguaForge is an Arabic-first Android language-learning app. The learning path starts with Russian (A0), followed by Korean and Italian.

## Product principles

- Arabic-first explanations and right-to-left navigation.
- Foreign-language text is explicitly rendered left-to-right.
- Offline-first learning progress, separate for each language.
- Content is stored separately from learner progress; content updates must never reset progress.
- Uncertain linguistic or cultural material is marked with `needsReview: true`.
- No feature is considered complete until its behavior is implemented and verified.

## Planned stack

Kotlin, Jetpack Compose, Material 3, Navigation Compose, Room/KSP, DataStore, kotlinx.serialization, and WorkManager. MVVM with repositories and a manually wired AppContainer; one app module; minSdk 26; no Hilt.

Dependency and plugin versions must be aligned with the versions supported by the target CodeAssist environment before the first Gradle sync. No build success is claimed until an actual build is run.

## Development status

See [PROGRESS.md](PROGRESS.md) for the implementation ledger and verification status. GitHub Actions has passed the unit tests and assembled a debug APK. Download the latest `LinguaForge-debug-apk` artifact from the repository's Actions workflow run.

## Initial learning scope

Russian is the first complete language: alphabet and sounds plus three A0 units (introductions, food and shopping, transport and emergencies). Korean and Italian are intentionally deferred until the Russian path is complete.
