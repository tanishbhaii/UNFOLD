# Platform Capabilities & Boundaries

## Implemented & Live
- **Google Sign-In (Credential Manager)** + **Firebase Auth** (no anonymous or email/password fallbacks).
- **Cloud Firestore** real-time sync with strict per-user security rules.
- **Firebase AI Logic (Gemini)** with App Check protection for Life Capture (multimodal), Goal Breakdown, streaming AI Copilot (English/Hindi/Hinglish), and Weekly Review.
- **Android Photo Picker (`PickVisualMedia`)** — zero broad media permissions required.
- **Speech Input (`RecognizerIntent`)** — launched safely when a recognizer service exists on device.
- **Reminder Channels & Alarm Scheduling** — 4 distinct notification channels (`Sound`, `Sound + Vib`, `Normal`, `Silent`) plus `Off`. Uses `SCHEDULE_EXACT_ALARM` with `canScheduleExactAlarms()` runtime check and honest inexact fallback.
- **Notification Digest Companion** — opt-in `NotificationListenerService` storing strictly allowlisted metadata locally in Room (optional short preview behind warning toggle).
- **Offline Ambient Focus Audio** — synthesized via Android `AudioTrack` (`Soft Rain` and warm study hum).

## Honest Platform Boundaries
- Web/iOS clients and Supabase from the broad initial brief are outside this native Android workspace.
- External integrations requiring third-party OAuth or Business API credentials (Google Calendar Sync, WhatsApp Business API, Instagram Graph API, YouTube Data API, Health Connect) are honestly labeled as requiring external credentials or being platform-restricted in Settings → Integrations Hub.
