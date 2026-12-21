# UNFOLD - Life Progress — Product Spec

**UNFOLD - Life Progress** is a Student Personal Progress Ecosystem connecting:

`GOALS → PLANNING → EXECUTION → MILESTONES → PROGRESS → IMPROVEMENT`

## Core Workspaces
- **Study Mode**: Subjects, syllabus chapters, mastery & confidence tracking, spaced revision scheduling, exams countdown, and study sessions.
- **Life Mode**: Personal goals, weighted milestones, Life Map hierarchy, habits with gentle streaks, routine builder, focus & discipline.
- Both workspaces share one task, calendar, goal, reminder, AI, and XP infrastructure.

## Centerpiece: Life Capture (AI Planning Inbox)
- Located on Home directly beneath the 3D animated multi-horizon progress visualization (`Today`, `This week`, `This month`, `This year`, `Overall journey`).
- Accepts unstructured text, voice input (`RecognizerIntent`), and Photo Picker attachments (`PickVisualMedia`) in English, Hindi, and Hinglish.
- Always presents an **editable AI Plan Preview** before creating any Firestore records, supporting single, selected, and bulk approval, clarification questions without invented dates, non-overlapping daily timetable fitting, and 5 reminder modes (`Sound`, `Sound + Vib`, `Normal`, `Silent`, `Off`).

## Motivation & Privacy
- Idempotent XP ledger with daily anti-spam caps, progressive level curve, 18 badges, and reduced-motion-safe celebrations.
- `Overall journey` never fabricates a lifetime completion percentage.
- Private per-user cloud records; on-device Room storage strictly for opt-in Notification Digest metadata and gentle focus nudges.
