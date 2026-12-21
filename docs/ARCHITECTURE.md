# Architecture

- **Platform**: Native Android (Kotlin, Jetpack Compose, Material 3).
- **UI Architecture**: MVVM with `StateFlow` + `collectAsStateWithLifecycle`, adaptive `BoxWithConstraints` layout (phone floating Liquid Glass pill bar + tablet `NavigationRail`), edge-to-edge insets.
- **Auth & Cloud**: Firebase Auth (Google Sign-In via Jetpack `CredentialManager` exclusively), Cloud Firestore Enterprise named database, Firebase App Check (Debug provider in debug builds, reCAPTCHA Enterprise in release).
- **AI**: Firebase AI Logic (`Firebase.ai`) with structured JSON `Schema.obj` output for Life Capture and Goal Breakdown, plus streaming replies for AI Copilot and Weekly Review.
- **Local Storage**: Room (`unfold_device_only.db`) exclusively for device-only Notification Digest entries, allowlist rules, gentle nudge logs, and local scheduled alarm metadata.
- **Key Packages**:
  - `auth/` — App Check initialization, Credential Manager Google Sign-In, Welcome `AuthScreen`.
  - `data/model/` — `@Keep @IgnoreExtraProperties` Firestore models and Life Capture DTOs.
  - `data/firebase/` — `UnfoldRepository` (named DB, `Result<T>` mutations, atomic XP/badge transactions) and `GeminiAiRepository`.
  - `data/local/` — Room database for privacy-first on-device attention companion and alarm tracking.
  - `domain/` — Pure Kotlin engines (`XpRules`, `BadgeCatalog`, `GoalProgressEngine`, `SpacedRevisionEngine`, `ProgressHorizonEngine`, `SchedulePlannerEngine`, `SmartRecoveryEngine`).
  - `reminders/` — 4 notification channels, quiet hours, `canScheduleExactAlarms()` check with inexact fallback, snooze receiver.
  - `attention/` — Opt-in `NotificationListenerService` with package allowlist, metadata-only default, and nudge cooldowns.
  - `viewmodel/` — `AppViewModel`, `FocusViewModel`, `AttentionViewModel` keyed by `uid`.
  - `ui/` — Theme (`Obsidian` / `Daylight` + 4 accent presets), reusable glass components, 5 primary screens, and 8 secondary modules.
