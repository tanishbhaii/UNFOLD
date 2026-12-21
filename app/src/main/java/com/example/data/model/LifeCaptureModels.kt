package com.example.data.model

enum class CaptureEntityType(val label: String) {
    GOAL("Goal"),
    MILESTONE("Milestone"),
    TASK("Task"),
    SUBTASK("Subtask"),
    HABIT("Habit"),
    ROUTINE("Routine"),
    STUDY_SESSION("Study Session"),
    REMINDER("Reminder"),
    CALENDAR_EVENT("Calendar Event"),
    NOTE("Note"),
    REFLECTION("Reflection"),
    FUTURE_IDEA("Future Idea"),
    PROGRESS_UPDATE("Update Existing");

    companion object {
        fun safeValueOf(raw: String?): CaptureEntityType {
            val normalized = raw?.uppercase()?.replace(" ", "_")?.replace("-", "_") ?: "TASK"
            return entries.firstOrNull { it.name == normalized } ?: TASK
        }
    }
}

data class CaptureProposalItem(
    val id: String,
    val title: String,
    val entityType: CaptureEntityType,
    val description: String = "",
    val area: WorkspaceMode = WorkspaceMode.STUDY,
    val priority: PriorityLevel = PriorityLevel.MEDIUM,
    val suggestedDate: String = "",
    val suggestedTime: String = "",
    val estimatedDurationMinutes: Int = 30,
    val isDurationEstimated: Boolean = true,
    val isDateUnclear: Boolean = false,
    val parentGoalOrSubject: String = "",
    val suggestedMilestone: String = "",
    val reminderMode: ReminderMode = ReminderMode.NORMAL,
    val reminderAdvanceMinutes: Int = 15,
    val snoozeMinutes: Int = 10,
    val recurrence: String = "NONE",
    val matchedExistingId: String = "",
    val matchedExistingType: String = "",
    val clarificationQuestion: String = "",
    val selected: Boolean = true,
    val approved: Boolean = false,
    val dismissed: Boolean = false
)

data class ProposedScheduleBlock(
    val proposalId: String,
    val startTime: String,
    val endTime: String,
    val title: String,
    val durationMinutes: Int,
    val isBreak: Boolean = false,
    val isEstimated: Boolean = true,
    val note: String = ""
)

data class LifeCapturePreview(
    val rawInput: String,
    val summary: String,
    val detectedLanguage: String = "Auto",
    val items: List<CaptureProposalItem> = emptyList(),
    val suggestedSchedule: List<ProposedScheduleBlock> = emptyList(),
    val clarificationQuestions: List<String> = emptyList(),
    val overloadWarning: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class HorizonProgressSnapshot(
    val horizon: ProgressHorizon,
    val headlinePercent: Int?, // null for OVERALL JOURNEY (never fake lifetime %)
    val primaryLabel: String,
    val secondaryLabel: String,
    val completedCount: Int,
    val totalCount: Int,
    val focusMinutes: Int,
    val habitRatePercent: Int,
    val milestonesCompleted: Int,
    val goalsCompleted: Int,
    val xpEarned: Long,
    val badgesUnlocked: Int,
    val level: Int,
    val ring1Progress: Float, // Tasks / Core actions
    val ring2Progress: Float, // Study / Focus
    val ring3Progress: Float  // Habits / Consistency
)

data class RecoverySuggestion(
    val taskId: String,
    val title: String,
    val action: String, // RESCHEDULE, SPLIT, DROP
    val suggestedDate: String,
    val suggestedDurationMinutes: Int,
    val reason: String,
    val selected: Boolean = true
)
