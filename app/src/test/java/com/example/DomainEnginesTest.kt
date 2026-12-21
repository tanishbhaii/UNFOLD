package com.example

import com.example.data.model.CalendarEvent
import com.example.data.model.Chapter
import com.example.data.model.Goal
import com.example.data.model.Milestone
import com.example.data.model.ProgressHorizon
import com.example.data.model.TaskItem
import com.example.data.model.XpTransaction
import com.example.domain.BadgeCatalog
import com.example.domain.GoalProgressEngine
import com.example.domain.ProgressHorizonEngine
import com.example.domain.SchedulePlannerEngine
import com.example.domain.SmartRecoveryEngine
import com.example.domain.SpacedRevisionEngine
import com.example.domain.XpRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DomainEnginesTest {

    @Test
    fun xpRules_levelCurveAndEventKeysAreDeterministic() {
        assertEquals(1, XpRules.levelForXp(0L))
        assertEquals(1, XpRules.levelForXp(49L))
        assertEquals(2, XpRules.levelForXp(50L))
        assertEquals(3, XpRules.levelForXp(200L))
        assertEquals("task_t1_complete", XpRules.taskEventKey("t1"))
        assertEquals("milestone_m9_complete", XpRules.milestoneEventKey("m9"))
        assertEquals(XpRules.MILESTONE_MAX_XP, XpRules.milestoneXp(10))
        assertEquals(XpRules.MILESTONE_MIN_XP, XpRules.milestoneXp(1))
    }

    @Test
    fun xpRules_dailyAntiSpamCapBlocksExcessAwards() {
        val date = "2026-12-21"
        val txs = (1..XpRules.MAX_REWARDED_TASKS_PER_DAY).map { i ->
            XpTransaction(eventKey = "task_${i}_complete", sourceType = "TASK", amount = 5, awardedDate = date)
        }
        assertFalse(XpRules.canAwardDailyXp("TASK", date, txs))
        assertTrue(XpRules.canAwardDailyXp("SESSION", date, txs))
        assertTrue(XpRules.canAwardDailyXp("TASK", "2026-12-22", txs))
    }

    @Test
    fun progressHorizonEngine_overallJourneyNeverFabricatesPercent() {
        val today = LocalDate.of(2026, 12, 21)
        val snap = ProgressHorizonEngine.compute(
            horizon = ProgressHorizon.JOURNEY,
            tasks = listOf(TaskItem(id = "1", dueDate = "2026-12-21", completed = true)),
            goals = listOf(Goal(id = "g1", status = "COMPLETED")),
            milestones = listOf(Milestone(id = "m1", goalId = "g1", completed = true)),
            habits = emptyList(),
            sessions = emptyList(),
            badges = emptyList(),
            totalXp = 150L,
            today = today
        )
        assertNull(snap.headlinePercent)
        assertEquals(150L, snap.xpEarned)
        assertEquals(1, snap.goalsCompleted)
    }

    @Test
    fun progressHorizonEngine_todayComputesRealRatios() {
        val today = LocalDate.of(2026, 12, 21)
        val tasks = listOf(
            TaskItem(id = "1", dueDate = "2026-12-21", completed = true, completedDate = "2026-12-21"),
            TaskItem(id = "2", dueDate = "2026-12-21", completed = false)
        )
        val snap = ProgressHorizonEngine.compute(
            horizon = ProgressHorizon.TODAY,
            tasks = tasks,
            goals = emptyList(),
            milestones = emptyList(),
            habits = emptyList(),
            sessions = emptyList(),
            badges = emptyList(),
            totalXp = 0L,
            today = today
        )
        assertNotNull(snap.headlinePercent)
        assertEquals(1, snap.completedCount)
        assertEquals(2, snap.totalCount)
        assertEquals(0.5f, snap.ring1Progress, 0.001f)
    }

    @Test
    fun goalProgressEngine_usesWeightedMilestonesAndTasks() {
        val ms = listOf(
            Milestone(id = "m1", goalId = "g1", weight = 3, completed = true),
            Milestone(id = "m2", goalId = "g1", weight = 1, completed = false)
        )
        assertEquals(0.75f, GoalProgressEngine.goalProgress("g1", ms, emptyList()), 0.001f)

        val chapters = listOf(
            Chapter(id = "c1", status = "COMPLETED"),
            Chapter(id = "c2", status = "NOT_STARTED")
        )
        assertEquals(0.5f, GoalProgressEngine.subjectProgress(chapters), 0.001f)
    }

    @Test
    fun spacedRevisionEngine_scalesIntervalByConfidence() {
        val base = LocalDate.of(2026, 12, 1)
        assertEquals("2026-12-02", SpacedRevisionEngine.computeNextRevisionDate(1, 1, base))
        assertEquals("2026-12-08", SpacedRevisionEngine.computeNextRevisionDate(4, 1, base))
        assertEquals("2026-12-15", SpacedRevisionEngine.computeNextRevisionDate(5, 1, base))
    }

    @Test
    fun schedulePlannerEngine_avoidsOverlapsAndWarnsWhenOverloaded() {
        val events = listOf(
            CalendarEvent(id = "e1", title = "Class", eventDate = "2026-12-21", startTime = "16:00", durationMinutes = 60)
        )
        val candidates = listOf(
            Triple("p1", "Physics", 60),
            Triple("p2", "Math", 90)
        )
        val (blocks, warning) = SchedulePlannerEngine.buildDailyFit(
            candidates = candidates,
            existingTasks = emptyList(),
            existingEvents = events,
            targetDate = "2026-12-21",
            workStartHour = 16,
            workEndHour = 18,
            breakMinutes = 15
        )
        assertTrue(blocks.any { it.title == "Physics" })
        assertTrue(warning.isNotBlank())
    }

    @Test
    fun smartRecoveryEngine_splitsLargeOverdueTaskAndReschedules() {
        val today = LocalDate.of(2026, 12, 21)
        val tasks = listOf(
            TaskItem(id = "big", title = "Full Mock Test", dueDate = "2026-12-20", durationMinutes = 120, priority = "HIGH"),
            TaskItem(id = "small", title = "Short Quiz", dueDate = "2026-12-20", durationMinutes = 30, priority = "LOW")
        )
        val suggestions = SmartRecoveryEngine.analyzeUnfinished(tasks, availableHoursPerDay = 2.0, today = today)
        assertEquals(2, suggestions.size)
        assertEquals("SPLIT", suggestions.first { it.taskId == "big" }.action)
        assertEquals(60, suggestions.first { it.taskId == "big" }.suggestedDurationMinutes)
        assertEquals("RESCHEDULE", suggestions.first { it.taskId == "small" }.action)
    }

    @Test
    fun badgeCatalog_containsEighteenDefinitions() {
        assertEquals(18, BadgeCatalog.all.size)
        val states = BadgeCatalog.evaluateAll(
            goals = listOf(Goal(id = "g1")),
            milestones = emptyList(),
            tasks = emptyList(),
            chapters = emptyList(),
            habits = emptyList(),
            sessions = emptyList(),
            notes = emptyList(),
            totalXp = 0L,
            existingBadges = emptyList()
        )
        assertTrue(states.first { it.definition.key == "first_goal" }.unlocked)
        assertFalse(states.first { it.definition.key == "goal_achiever" }.unlocked)
    }
}
