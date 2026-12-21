package com.example.domain

import com.example.data.model.BadgeDefinition
import com.example.data.model.BadgeProgressState
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.Goal
import com.example.data.model.GoalStatus
import com.example.data.model.Habit
import com.example.data.model.Milestone
import com.example.data.model.NoteItem
import com.example.data.model.NoteType
import com.example.data.model.SessionMode
import com.example.data.model.SessionRecord
import com.example.data.model.TaskItem
import com.example.data.model.UserBadge
import com.example.data.model.XpTransaction
import kotlin.math.sqrt

object XpRules {
    const val TASK_COMPLETE_XP = 5
    const val MAX_REWARDED_TASKS_PER_DAY = 15
    const val SESSION_COMPLETE_XP = 8
    const val MAX_REWARDED_SESSIONS_PER_DAY = 8
    const val MIN_SESSION_MINUTES_FOR_XP = 10
    const val CHAPTER_COMPLETE_XP = 15
    const val MILESTONE_MIN_XP = 25
    const val MILESTONE_MAX_XP = 100
    const val GOAL_COMPLETE_XP = 100
    const val WEEKLY_REFLECTION_XP = 10

    fun taskEventKey(taskId: String): String = "task_${taskId}_complete"
    fun sessionEventKey(sessionId: String): String = "session_${sessionId}_complete"
    fun chapterEventKey(chapterId: String): String = "chapter_${chapterId}_complete"
    fun milestoneEventKey(milestoneId: String): String = "milestone_${milestoneId}_complete"
    fun goalEventKey(goalId: String): String = "goal_${goalId}_complete"
    fun reflectionEventKey(dateKey: String): String = "reflection_${dateKey}"

    fun canAwardDailyXp(
        sourceType: String,
        dateKey: String,
        existingTxs: List<XpTransaction>
    ): Boolean {
        val countToday = existingTxs.count { it.sourceType == sourceType && it.awardedDate == dateKey }
        return when (sourceType) {
            "TASK" -> countToday < MAX_REWARDED_TASKS_PER_DAY
            "SESSION" -> countToday < MAX_REWARDED_SESSIONS_PER_DAY
            else -> true
        }
    }

    fun milestoneXp(weight: Int): Int =
        (weight.coerceIn(1, 10) * 15).coerceIn(MILESTONE_MIN_XP, MILESTONE_MAX_XP)

    /** Smooth progressive level curve: Level 1 = 0 XP, Level 2 = 100 XP, Level 3 = 300 XP, etc. */
    fun levelForXp(totalXp: Long): Int {
        if (totalXp <= 0L) return 1
        return (1 + sqrt(totalXp / 50.0).toInt()).coerceIn(1, 500)
    }

    fun xpThresholdForLevel(level: Int): Long {
        if (level <= 1) return 0L
        val delta = (level - 1).toLong()
        return delta * delta * 50L
    }

    fun progressInCurrentLevel(totalXp: Long): Float {
        val level = levelForXp(totalXp)
        val floor = xpThresholdForLevel(level)
        val ceil = xpThresholdForLevel(level + 1)
        val span = (ceil - floor).coerceAtLeast(1L)
        return ((totalXp - floor).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
}

object BadgeCatalog {
    val all: List<BadgeDefinition> = listOf(
        // Getting Started
        BadgeDefinition("first_goal", "First Horizon", "Getting Started", "Created your first goal inside UNFOLD.", "Create 1 goal", 1),
        BadgeDefinition("first_task", "First Step", "Getting Started", "Completed your first planned task.", "Complete 1 task", 1),
        BadgeDefinition("first_milestone", "Milestone Maker", "Getting Started", "Completed your first weighted milestone.", "Complete 1 milestone", 1),
        BadgeDefinition("first_study", "Study Spark", "Getting Started", "Logged your first meaningful study session.", "Log 1 study session", 1),
        // Consistency
        BadgeDefinition("three_study_days", "3-Day Rhythm", "Consistency", "Studied or focused across 3 distinct days.", "3 active study/focus days", 3),
        BadgeDefinition("first_reflection", "Honest Mirror", "Consistency", "Saved a daily journal or reflection entry.", "Write 1 reflection", 1),
        BadgeDefinition("habit_builder", "Habit Builder", "Consistency", "Logged 5 completed habit check-ins.", "5 habit check-ins", 5),
        BadgeDefinition("consistent_planner", "Steady Planner", "Consistency", "Completed 10 planned tasks.", "Complete 10 tasks", 10),
        // Academic
        BadgeDefinition("first_chapter", "Chapter Unlocked", "Academic", "Completed your first syllabus chapter.", "Complete 1 chapter", 1),
        BadgeDefinition("revision_champion", "Revision Champion", "Academic", "Completed 5 spaced-revision reviews.", "5 chapter revisions", 5),
        BadgeDefinition("subject_momentum", "Subject Momentum", "Academic", "Completed 5 syllabus chapters.", "Complete 5 chapters", 5),
        // Focus
        BadgeDefinition("first_focus", "Deep Work Begin", "Focus", "Completed a 15+ minute focus session.", "1 focus session (15m+)", 1),
        BadgeDefinition("ten_focus", "Focus Craft", "Focus", "Completed 10 focus or study sessions.", "Complete 10 sessions", 10),
        BadgeDefinition("focus_hour_club", "Deep Hours", "Focus", "Accumulated 300 minutes of real focus.", "300 total focus minutes", 300),
        // Personal Growth
        BadgeDefinition("goal_achiever", "Goal Achiever", "Personal Growth", "Completed a full multi-step goal.", "Complete 1 goal", 1),
        BadgeDefinition("milestone_five", "Journey Builder", "Personal Growth", "Reached 5 completed milestones.", "Complete 5 milestones", 5),
        BadgeDefinition("note_collector", "Clear Mind", "Personal Growth", "Captured 5 notes, journals, or ideas.", "Save 5 notes", 5),
        BadgeDefinition("level_five", "Rising Trajectory", "Personal Growth", "Reached Level 5 through consistent action.", "Reach Level 5", 5)
    )

    fun evaluateAll(
        goals: List<Goal>,
        milestones: List<Milestone>,
        tasks: List<TaskItem>,
        chapters: List<Chapter>,
        habits: List<Habit>,
        sessions: List<SessionRecord>,
        notes: List<NoteItem>,
        totalXp: Long,
        existingBadges: List<UserBadge>
    ): List<BadgeProgressState> {
        val unlockedMap = existingBadges.associateBy { it.badgeKey }
        val completedTasks = tasks.count { it.completed }
        val completedMilestones = milestones.count { it.completed }
        val completedGoals = goals.count { GoalStatus.safeValueOf(it.status) == GoalStatus.COMPLETED }
        val completedChapters = chapters.count { ChapterStatus.safeValueOf(it.status) == ChapterStatus.COMPLETED }
        val totalRevisions = chapters.sumOf { it.revisionCount }
        val studySessions = sessions.count { SessionMode.safeValueOf(it.mode) == SessionMode.STUDY }
        val focusSessions15 = sessions.count { it.durationMinutes >= 15 }
        val totalFocusMinutes = sessions.sumOf { it.durationMinutes }
        val distinctActiveDays = sessions.map { it.sessionDate }.filter { it.isNotBlank() }.distinct().size
        val reflectionCount = notes.count {
            NoteType.safeValueOf(it.noteType) == NoteType.REFLECTION ||
                NoteType.safeValueOf(it.noteType) == NoteType.JOURNAL
        }
        val habitCheckIns = habits.sumOf { it.completedDatesSet().size }
        val level = XpRules.levelForXp(totalXp)

        return all.map { def ->
            val current = when (def.key) {
                "first_goal" -> goals.size
                "first_task", "consistent_planner" -> completedTasks
                "first_milestone", "milestone_five" -> completedMilestones
                "first_study" -> studySessions.coerceAtLeast(if (sessions.isNotEmpty()) 1 else 0)
                "three_study_days" -> distinctActiveDays
                "first_reflection" -> reflectionCount
                "habit_builder" -> habitCheckIns
                "first_chapter", "subject_momentum" -> completedChapters
                "revision_champion" -> totalRevisions
                "first_focus" -> focusSessions15
                "ten_focus" -> sessions.size
                "focus_hour_club" -> totalFocusMinutes
                "goal_achiever" -> completedGoals
                "note_collector" -> notes.size
                "level_five" -> level
                else -> 0
            }
            val saved = unlockedMap[def.key]
            val unlocked = saved != null || current >= def.targetCount
            BadgeProgressState(
                definition = def,
                currentCount = current.coerceAtMost(def.targetCount),
                unlocked = unlocked,
                unlockedDate = saved?.unlockedDate ?: ""
            )
        }
    }
}
