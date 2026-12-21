package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class WorkspaceMode(val label: String) {
    STUDY("Study"),
    LIFE("Life");

    companion object {
        fun safeValueOf(raw: String?): WorkspaceMode =
            entries.firstOrNull { it.name == raw } ?: STUDY
    }
}

enum class GoalHorizon(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    LONG_TERM("Long-Term");

    companion object {
        fun safeValueOf(raw: String?): GoalHorizon =
            entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

enum class PriorityLevel(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun safeValueOf(raw: String?): PriorityLevel =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class GoalStatus(val label: String) {
    ACTIVE("Active"),
    COMPLETED("Completed"),
    PAUSED("Paused"),
    ARCHIVED("Archived");

    companion object {
        fun safeValueOf(raw: String?): GoalStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ChapterStatus(val label: String) {
    NOT_STARTED("Not Started"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    NEEDS_REVISION("Needs Revision");

    companion object {
        fun safeValueOf(raw: String?): ChapterStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_STARTED
    }
}

enum class SessionMode(val label: String) {
    POMODORO("Pomodoro"),
    COUNTDOWN("Countdown"),
    STOPWATCH("Stopwatch"),
    STUDY("Study Session");

    companion object {
        fun safeValueOf(raw: String?): SessionMode =
            entries.firstOrNull { it.name == raw } ?: POMODORO
    }
}

enum class NoteType(val label: String) {
    QUICK("Quick Note"),
    STUDY("Study Note"),
    JOURNAL("Daily Journal"),
    REFLECTION("Reflection"),
    IDEA("Future Idea"),
    CHECKLIST("Checklist");

    companion object {
        fun safeValueOf(raw: String?): NoteType =
            entries.firstOrNull { it.name == raw } ?: QUICK
    }
}

enum class ReminderMode(val label: String, val shortLabel: String) {
    SOUND("Sound notification", "Sound"),
    SOUND_VIBRATE("Sound and vibration", "Sound + Vib"),
    NORMAL("Normal notification", "Normal"),
    SILENT("Silent notification", "Silent"),
    NONE("No reminder", "Off");

    companion object {
        fun safeValueOf(raw: String?): ReminderMode =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class ProgressHorizon(val label: String) {
    TODAY("Today"),
    WEEK("This week"),
    MONTH("This month"),
    YEAR("This year"),
    JOURNEY("Overall journey")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Student",
    val academicYear: String = "",
    val courseOrGrade: String = "",
    val institution: String = "",
    val workspaceMode: String = "STUDY",
    val themeMode: String = "DARK",
    val accentPreset: String = "INDIGO_CYAN",
    val reducedMotion: Boolean = false,
    val aiContextAllowed: Boolean = true,
    val preferredLanguage: String = "Auto (EN / HI / Hinglish)",
    val availableHoursPerDay: Double = 4.0,
    val workStartHour: Int = 16,
    val workEndHour: Int = 22,
    val breakMinutes: Int = 15,
    val quietStartHour: Int = 23,
    val quietEndHour: Int = 7,
    val defaultReminderMode: String = "NORMAL",
    val restDays: String = "SUNDAY",
    val dashboardWidgets: String = "PRIORITY,SESSIONS,HABITS,EXAMS,MILESTONES,FOCUS,SUGGESTION",
    val onboardingCompleted: Boolean = false,
    val totalXp: Long = 0L,
    val currentLevel: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Goal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "General",
    val area: String = "STUDY",
    val horizon: String = "MONTHLY",
    val priority: String = "MEDIUM",
    val status: String = "ACTIVE",
    val targetDate: String = "",
    val subjectId: String = "",
    val reflection: String = "",
    val xpReward: Int = 100,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Milestone(
    @DocumentId val id: String = "",
    val userId: String = "",
    val goalId: String = "",
    val title: String = "",
    val description: String = "",
    val targetDate: String = "",
    val weight: Int = 1,
    val xpReward: Int = 40,
    val completed: Boolean = false,
    val completedDate: String = "",
    val orderIndex: Int = 0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val area: String = "STUDY",
    val category: String = "General",
    val priority: String = "MEDIUM",
    val dueDate: String = "",
    val startTime: String = "",
    val durationMinutes: Int = 30,
    val durationEstimated: Boolean = false,
    val completed: Boolean = false,
    val completedDate: String = "",
    val recurrence: String = "NONE",
    val goalId: String = "",
    val milestoneId: String = "",
    val subjectId: String = "",
    val chapterId: String = "",
    val subtasksJson: String = "[]",
    val reminderMode: String = "NORMAL",
    val reminderTime: String = "",
    val reminderAdvanceMinutes: Int = 15,
    val snoozeMinutes: Int = 10,
    val sourceCaptureId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Subject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val code: String = "",
    val colorKey: String = "INDIGO",
    val targetChapters: Int = 0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Chapter(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val title: String = "",
    val status: String = "NOT_STARTED",
    val confidence: Int = 0,
    val revisionCount: Int = 0,
    val lastRevisedDate: String = "",
    val nextRevisionDate: String = "",
    val notes: String = "",
    val orderIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Examination(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val examDate: String = "",
    val subjectIdsCsv: String = "",
    val syllabusNotes: String = "",
    val readinessPercent: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "Wellness",
    val recurrence: String = "DAILY",
    val targetPerWeek: Int = 7,
    val routineId: String = "",
    val reminderMode: String = "NORMAL",
    val reminderTime: String = "",
    val streakCount: Int = 0,
    val completedDatesCsv: String = "",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun completedDatesSet(): Set<String> =
        completedDatesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

@Keep
@IgnoreExtraProperties
data class Routine(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val timeOfDay: String = "Morning",
    val stepsJson: String = "[]",
    val reminderTime: String = "",
    val lastCompletedDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SessionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "POMODORO",
    val title: String = "",
    val durationMinutes: Int = 0,
    val sessionDate: String = "",
    val taskId: String = "",
    val subjectId: String = "",
    val chapterId: String = "",
    val confidenceRating: Int = 0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val noteType: String = "QUICK",
    val pinned: Boolean = false,
    val noteDate: String = "",
    val goalId: String = "",
    val subjectId: String = "",
    val taskId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalendarEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val eventDate: String = "",
    val startTime: String = "16:00",
    val durationMinutes: Int = 60,
    val area: String = "STUDY",
    val recurrence: String = "NONE",
    val reminderMode: String = "NORMAL",
    val reminderAdvanceMinutes: Int = 15,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class XpTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventKey: String = "",
    val sourceType: String = "",
    val sourceTitle: String = "",
    val amount: Int = 0,
    val awardedDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBadge(
    @DocumentId val id: String = "",
    val userId: String = "",
    val badgeKey: String = "",
    val title: String = "",
    val category: String = "",
    val unlockedDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "USER",
    val text: String = "",
    val source: String = "COPILOT",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SubtaskEntry(
    val title: String,
    val done: Boolean = false
)

data class BadgeDefinition(
    val key: String,
    val title: String,
    val category: String,
    val description: String,
    val criteriaLabel: String,
    val targetCount: Int
)

data class BadgeProgressState(
    val definition: BadgeDefinition,
    val currentCount: Int,
    val unlocked: Boolean,
    val unlockedDate: String = ""
)

data class CelebrationEvent(
    val id: String,
    val title: String,
    val subtitle: String,
    val xpEarned: Int,
    val isMajor: Boolean,
    val badgeTitle: String? = null,
    val newLevel: Int? = null
)
