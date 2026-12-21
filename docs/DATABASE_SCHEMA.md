# Database Schema

All cloud data is isolated per user under `/users/{userId}` in the single named Firestore database configured in `app/src/main/res/values/firebase_applet_config.xml` and protected by `/firestore.rules`.

## Firestore Subcollections (`/users/{userId}/...`)
- `/users/{userId}` — `UserProfile` (workspace mode, theme, accent preset, work/quiet hours, dashboard widgets, `totalXp`, `currentLevel`, `aiContextAllowed`).
- `/goals/{goalId}` — `Goal` (horizon, priority, status, area, target date, XP reward).
- `/milestones/{milestoneId}` — `Milestone` (linked `goalId`, weight 1–10, completion state, order).
- `/tasks/{taskId}` — `TaskItem` (linked goal/milestone/subject/chapter, due date, start time, duration, reminder mode, subtasks JSON).
- `/subjects/{subjectId}` — `Subject` (academic subject metadata).
- `/chapters/{chapterId}` — `Chapter` (linked `subjectId`, status, confidence 0–5, spaced revision dates).
- `/exams/{examId}` — `Examination` (exam date, linked subjects, readiness).
- `/habits/{habitId}` — `Habit` (recurrence, target per week, CSV of completed dates, streak).
- `/routines/{routineId}` — `Routine` (morning/evening/custom steps JSON, last completed date).
- `/sessions/{sessionId}` — `SessionRecord` (Pomodoro/Countdown/Stopwatch/Study duration & links).
- `/notes/{noteId}` — `NoteItem` (quick, study, journal, reflection, idea, checklist, pinned flag).
- `/calendarEvents/{eventId}` — `CalendarEvent` (date, start time, duration, reminder mode).
- `/xpTransactions/{eventKey}` — immutable `XpTransaction` ledger keyed deterministically for idempotency.
- `/userBadges/{badgeKey}` — immutable `UserBadge` unlock records.
- `/aiConversations/{msgId}` — `AiMessage` conversation history (user-deletable).

## Device-Only Room (`unfold_device_only.db`)
- `digest_entries` — local notification summaries (metadata-only by default).
- `attention_rules` — user package allowlist toggles.
- `nudge_logs` — gentle focus nudge timestamps for cooldown enforcement.
- `scheduled_reminders` — local AlarmManager tracking rows.
