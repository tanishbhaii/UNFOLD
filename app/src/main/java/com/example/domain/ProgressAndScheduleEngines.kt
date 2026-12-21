package com.example.domain

import com.example.data.model.CalendarEvent
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.Goal
import com.example.data.model.GoalStatus
import com.example.data.model.Habit
import com.example.data.model.HorizonProgressSnapshot
import com.example.data.model.Milestone
import com.example.data.model.ProgressHorizon
import com.example.data.model.ProposedScheduleBlock
import com.example.data.model.RecoverySuggestion
import com.example.data.model.SessionRecord
import com.example.data.model.TaskItem
import com.example.data.model.UserBadge
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateKeys {
    private val iso = DateTimeFormatter.ISO_LOCAL_DATE

    fun today(): String = LocalDate.now().format(iso)

    fun parseOrNull(raw: String): LocalDate? =
        try {
            if (raw.isBlank()) null else LocalDate.parse(raw.trim().take(10), iso)
        } catch (_: Exception) {
            null
        }

    fun formatShort(raw: String): String {
        val d = parseOrNull(raw) ?: return raw
        return d.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
    }

    fun daysUntil(raw: String): Long? {
        val d = parseOrNull(raw) ?: return null
        return java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), d)
    }

    fun startOfWeek(): LocalDate =
        LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun endOfWeek(): LocalDate = startOfWeek().plusDays(6)

    fun plusDays(days: Long): String = LocalDate.now().plusDays(days).format(iso)
}

object GoalProgressEngine {
    /** Weighted progress of a goal using milestones first, then linked tasks if no milestones exist. */
    fun goalProgress(
        goalId: String,
        milestones: List<Milestone>,
        tasks: List<TaskItem>
    ): Float {
        val goalMilestones = milestones.filter { it.goalId == goalId }
        if (goalMilestones.isNotEmpty()) {
            val totalWeight = goalMilestones.sumOf { it.weight.coerceAtLeast(1) }.coerceAtLeast(1)
            val completedWeight = goalMilestones.sumOf { ms ->
                if (ms.completed) {
                    ms.weight.coerceAtLeast(1).toDouble()
                } else {
                    val msTasks = tasks.filter { it.milestoneId == ms.id }
                    if (msTasks.isEmpty()) 0.0
                    else (msTasks.count { it.completed }.toDouble() / msTasks.size) * ms.weight.coerceAtLeast(1)
                }
            }.toFloat()
            return (completedWeight / totalWeight).coerceIn(0f, 1f)
        }

        val goalTasks = tasks.filter { it.goalId == goalId }
        if (goalTasks.isEmpty()) return 0f
        return (goalTasks.count { it.completed }.toFloat() / goalTasks.size).coerceIn(0f, 1f)
    }

    fun milestoneProgress(milestone: Milestone, tasks: List<TaskItem>): Float {
        if (milestone.completed) return 1f
        val linked = tasks.filter { it.milestoneId == milestone.id }
        if (linked.isEmpty()) return 0f
        return (linked.count { it.completed }.toFloat() / linked.size).coerceIn(0f, 1f)
    }

    fun subjectProgress(chapters: List<Chapter>): Float {
        if (chapters.isEmpty()) return 0f
        val score = chapters.sumOf { ch ->
            when (ChapterStatus.safeValueOf(ch.status)) {
                ChapterStatus.COMPLETED -> 1.0
                ChapterStatus.NEEDS_REVISION -> 0.8
                ChapterStatus.IN_PROGRESS -> 0.4
                ChapterStatus.NOT_STARTED -> 0.0
            }
        }
        return (score / chapters.size).toFloat().coerceIn(0f, 1f)
    }
}

object SpacedRevisionEngine {
    /** Honest interval spacing driven by actual user confidence (1..5) and prior revisions. */
    fun computeNextRevisionDate(
        confidence: Int,
        revisionCount: Int,
        baseDate: LocalDate = LocalDate.now()
    ): String {
        val baseDays = when (confidence.coerceIn(1, 5)) {
            1 -> 1L
            2 -> 2L
            3 -> 4L
            4 -> 7L
            else -> 14L
        }
        val multiplier = when {
            revisionCount <= 1 -> 1.0
            revisionCount == 2 -> 1.6
            else -> 2.3
        }
        val days = (baseDays * multiplier).toLong().coerceIn(1L, 60L)
        return baseDate.plusDays(days).format(DateTimeFormatter.ISO_LOCAL_DATE)
    }
}

object ProgressHorizonEngine {
    fun compute(
        horizon: ProgressHorizon,
        tasks: List<TaskItem>,
        goals: List<Goal>,
        milestones: List<Milestone>,
        habits: List<Habit>,
        sessions: List<SessionRecord>,
        badges: List<UserBadge>,
        totalXp: Long,
        today: LocalDate = LocalDate.now()
    ): HorizonProgressSnapshot {
        val level = XpRules.levelForXp(totalXp)
        val todayStr = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekEnd = weekStart.plusDays(6)

        val (periodTasks, periodSessions, expectedHabitDays) = when (horizon) {
            ProgressHorizon.TODAY -> Triple(
                tasks.filter {
                    val d = DateKeys.parseOrNull(it.dueDate)
                    d == today || (it.completed && it.completedDate == todayStr)
                },
                sessions.filter { DateKeys.parseOrNull(it.sessionDate) == today },
                1
            )
            ProgressHorizon.WEEK -> Triple(
                tasks.filter {
                    val d = DateKeys.parseOrNull(it.dueDate) ?: DateKeys.parseOrNull(it.completedDate)
                    d != null && !d.isBefore(weekStart) && !d.isAfter(weekEnd)
                },
                sessions.filter {
                    val d = DateKeys.parseOrNull(it.sessionDate)
                    d != null && !d.isBefore(weekStart) && !d.isAfter(weekEnd)
                },
                7
            )
            ProgressHorizon.MONTH -> Triple(
                tasks.filter {
                    val d = DateKeys.parseOrNull(it.dueDate) ?: DateKeys.parseOrNull(it.completedDate)
                    d != null && d.year == today.year && d.month == today.month
                },
                sessions.filter {
                    val d = DateKeys.parseOrNull(it.sessionDate)
                    d != null && d.year == today.year && d.month == today.month
                },
                today.dayOfMonth.coerceAtLeast(1)
            )
            ProgressHorizon.YEAR -> Triple(
                tasks.filter {
                    val d = DateKeys.parseOrNull(it.dueDate) ?: DateKeys.parseOrNull(it.completedDate)
                    d != null && d.year == today.year
                },
                sessions.filter {
                    val d = DateKeys.parseOrNull(it.sessionDate)
                    d != null && d.year == today.year
                },
                today.dayOfYear.coerceAtLeast(1)
            )
            ProgressHorizon.JOURNEY -> Triple(tasks, sessions, 30)
        }

        val completedTasks = periodTasks.count { it.completed }
        val totalTasks = periodTasks.size
        val focusMinutes = periodSessions.sumOf { it.durationMinutes }
        val targetFocusMinutes = when (horizon) {
            ProgressHorizon.TODAY -> 90
            ProgressHorizon.WEEK -> 420
            ProgressHorizon.MONTH -> 1800
            ProgressHorizon.YEAR -> 12000
            ProgressHorizon.JOURNEY -> (focusMinutes.coerceAtLeast(120))
        }

        val activeHabits = habits.filter { !it.archived }
        val habitRate = if (activeHabits.isEmpty()) 0 else {
            val doneCount = activeHabits.sumOf { habit ->
                habit.completedDatesSet().count { raw ->
                    val d = DateKeys.parseOrNull(raw) ?: return@count false
                    when (horizon) {
                        ProgressHorizon.TODAY -> d == today
                        ProgressHorizon.WEEK -> !d.isBefore(weekStart) && !d.isAfter(weekEnd)
                        ProgressHorizon.MONTH -> d.year == today.year && d.month == today.month
                        ProgressHorizon.YEAR -> d.year == today.year
                        ProgressHorizon.JOURNEY -> true
                    }
                }
            }
            val denom = when (horizon) {
                ProgressHorizon.JOURNEY -> (activeHabits.size * 30).coerceAtLeast(doneCount.coerceAtLeast(1))
                else -> (activeHabits.size * expectedHabitDays).coerceAtLeast(1)
            }
            ((doneCount.toFloat() / denom) * 100f).toInt().coerceIn(0, 100)
        }

        val completedMilestones = milestones.count { it.completed }
        val completedGoals = goals.count { GoalStatus.safeValueOf(it.status) == GoalStatus.COMPLETED }

        if (horizon == ProgressHorizon.JOURNEY) {
            // Never fabricate a lifetime completion percentage.
            return HorizonProgressSnapshot(
                horizon = horizon,
                headlinePercent = null,
                primaryLabel = "Level $level • $totalXp XP",
                secondaryLabel = "$completedMilestones milestones • $completedGoals goals achieved",
                completedCount = completedTasks,
                totalCount = totalTasks,
                focusMinutes = focusMinutes,
                habitRatePercent = habitRate,
                milestonesCompleted = completedMilestones,
                goalsCompleted = completedGoals,
                xpEarned = totalXp,
                badgesUnlocked = badges.size,
                level = level,
                ring1Progress = XpRules.progressInCurrentLevel(totalXp),
                ring2Progress = (completedMilestones.toFloat() / (milestones.size.coerceAtLeast(1))),
                ring3Progress = (badges.size.toFloat() / BadgeCatalog.all.size.coerceAtLeast(1))
            )
        }

        val taskRatio = if (totalTasks == 0) 0f else (completedTasks.toFloat() / totalTasks).coerceIn(0f, 1f)
        val focusRatio = (focusMinutes.toFloat() / targetFocusMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
        val habitRatio = (habitRate / 100f).coerceIn(0f, 1f)

        val components = buildList {
            if (totalTasks > 0) add(taskRatio)
            if (focusMinutes > 0 || horizon == ProgressHorizon.TODAY) add(focusRatio)
            if (activeHabits.isNotEmpty()) add(habitRatio)
        }
        val overallPercent = if (components.isEmpty()) 0 else {
            (components.average() * 100.0).toInt().coerceIn(0, 100)
        }

        return HorizonProgressSnapshot(
            horizon = horizon,
            headlinePercent = overallPercent,
            primaryLabel = "$completedTasks of $totalTasks planned tasks",
            secondaryLabel = "${focusMinutes}m focused • $habitRate% habits",
            completedCount = completedTasks,
            totalCount = totalTasks,
            focusMinutes = focusMinutes,
            habitRatePercent = habitRate,
            milestonesCompleted = completedMilestones,
            goalsCompleted = completedGoals,
            xpEarned = totalXp,
            badgesUnlocked = badges.size,
            level = level,
            ring1Progress = taskRatio,
            ring2Progress = focusRatio,
            ring3Progress = habitRatio
        )
    }
}

object SchedulePlannerEngine {
    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

    fun parseMinutes(hhMm: String): Int? {
        val clean = hhMm.trim()
        if (clean.isEmpty()) return null
        val parts = clean.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun formatMinutes(totalMin: Int): String {
        val safe = totalMin.coerceIn(0, 23 * 60 + 59)
        return LocalTime.of(safe / 60, safe % 60).format(timeFmt)
    }

    fun formatMinutes24(totalMin: Int): String {
        val safe = totalMin.coerceIn(0, 23 * 60 + 59)
        return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
    }

    /** Places candidate tasks into open gaps without overlapping existing events or exceeding work window. */
    fun buildDailyFit(
        candidates: List<Triple<String, String, Int>>, // (id, title, estDuration)
        existingTasks: List<TaskItem>,
        existingEvents: List<CalendarEvent>,
        targetDate: String,
        workStartHour: Int,
        workEndHour: Int,
        breakMinutes: Int
    ): Pair<List<ProposedScheduleBlock>, String> {
        val startMin = workStartHour.coerceIn(6, 20) * 60
        val endMin = workEndHour.coerceIn(workStartHour + 1, 23) * 60
        val safeBreak = breakMinutes.coerceIn(5, 45)

        val busy = mutableListOf<Pair<Int, Int>>()
        existingTasks.filter { !it.completed && it.dueDate == targetDate && it.startTime.isNotBlank() }
            .forEach { task ->
                val s = parseMinutes(task.startTime) ?: return@forEach
                busy.add(s to (s + task.durationMinutes.coerceAtLeast(15)))
            }
        existingEvents.filter { it.eventDate == targetDate }.forEach { ev ->
            val s = parseMinutes(ev.startTime) ?: return@forEach
            busy.add(s to (s + ev.durationMinutes.coerceAtLeast(15)))
        }
        busy.sortBy { it.first }

        val blocks = mutableListOf<ProposedScheduleBlock>()
        var cursor = startMin
        var unscheduledCount = 0

        for ((id, title, rawDur) in candidates) {
            val dur = rawDur.coerceIn(15, 180)
            var placed = false
            while (cursor + dur <= endMin) {
                val clash = busy.firstOrNull { (bs, be) -> cursor < be && (cursor + dur) > bs }
                if (clash == null) {
                    val slotStart = cursor
                    val slotEnd = cursor + dur
                    blocks.add(
                        ProposedScheduleBlock(
                            proposalId = id,
                            startTime = formatMinutes(slotStart),
                            endTime = formatMinutes(slotEnd),
                            title = title,
                            durationMinutes = dur,
                            isBreak = false,
                            isEstimated = true,
                            note = "Suggested open slot"
                        )
                    )
                    busy.add(slotStart to slotEnd)
                    busy.sortBy { it.first }
                    cursor = slotEnd
                    if (cursor + safeBreak < endMin) {
                        blocks.add(
                            ProposedScheduleBlock(
                                proposalId = "break_$id",
                                startTime = formatMinutes(cursor),
                                endTime = formatMinutes(cursor + safeBreak),
                                title = "Break",
                                durationMinutes = safeBreak,
                                isBreak = true,
                                isEstimated = true,
                                note = "Rest & reset"
                            )
                        )
                        cursor += safeBreak
                    }
                    placed = true
                    break
                } else {
                    cursor = clash.second
                }
            }
            if (!placed) unscheduledCount++
        }

        val warning = if (unscheduledCount > 0) {
            "$unscheduledCount item(s) didn't fit inside your ${workStartHour}:00–${workEndHour}:00 window. Consider moving lower-priority items to another day."
        } else ""

        return blocks to warning
    }
}

object SmartRecoveryEngine {
    fun analyzeUnfinished(
        tasks: List<TaskItem>,
        availableHoursPerDay: Double,
        today: LocalDate = LocalDate.now()
    ): List<RecoverySuggestion> {
        val tomorrowStr = today.plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
        val capacityMinutes = (availableHoursPerDay * 60).toInt().coerceAtLeast(60)
        var usedMinutesTomorrow = tasks
            .filter { !it.completed && it.dueDate == tomorrowStr }
            .sumOf { it.durationMinutes.coerceAtLeast(15) }

        val overdue = tasks.filter { task ->
            if (task.completed) return@filter false
            val d = DateKeys.parseOrNull(task.dueDate) ?: return@filter false
            d.isBefore(today)
        }.sortedBy { task ->
            when (task.priority) {
                "HIGH" -> 0
                "MEDIUM" -> 1
                else -> 2
            }
        }

        return overdue.map { task ->
            val dur = task.durationMinutes.coerceAtLeast(20)
            when {
                dur >= 90 -> RecoverySuggestion(
                    taskId = task.id,
                    title = task.title,
                    action = "SPLIT",
                    suggestedDate = tomorrowStr,
                    suggestedDurationMinutes = dur / 2,
                    reason = "Large task (${dur}m). Splitting makes tomorrow realistic."
                )
                usedMinutesTomorrow + dur <= capacityMinutes -> {
                    usedMinutesTomorrow += dur
                    RecoverySuggestion(
                        taskId = task.id,
                        title = task.title,
                        action = "RESCHEDULE",
                        suggestedDate = tomorrowStr,
                        suggestedDurationMinutes = dur,
                        reason = "Fits tomorrow's available capacity (${dur}m)."
                    )
                }
                else -> {
                    val dayAfter = today.plusDays(2).format(DateTimeFormatter.ISO_LOCAL_DATE)
                    RecoverySuggestion(
                        taskId = task.id,
                        title = task.title,
                        action = "RESCHEDULE",
                        suggestedDate = dayAfter,
                        suggestedDurationMinutes = dur,
                        reason = "Tomorrow is full — suggested for ${DateKeys.formatShort(dayAfter)}."
                    )
                }
            }
        }
    }
}
