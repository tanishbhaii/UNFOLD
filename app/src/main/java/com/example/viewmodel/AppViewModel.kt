package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.attention.AttentionPrefs
import com.example.data.firebase.GeminiAiRepository
import com.example.data.firebase.UnfoldRepository
import com.example.data.model.AiMessage
import com.example.data.model.BadgeProgressState
import com.example.data.model.CalendarEvent
import com.example.data.model.CaptureEntityType
import com.example.data.model.CaptureProposalItem
import com.example.data.model.CelebrationEvent
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.Examination
import com.example.data.model.Goal
import com.example.data.model.GoalStatus
import com.example.data.model.Habit
import com.example.data.model.HorizonProgressSnapshot
import com.example.data.model.LifeCapturePreview
import com.example.data.model.Milestone
import com.example.data.model.NoteItem
import com.example.data.model.NoteType
import com.example.data.model.ProgressHorizon
import com.example.data.model.RecoverySuggestion
import com.example.data.model.ReminderMode
import com.example.data.model.Routine
import com.example.data.model.SessionMode
import com.example.data.model.SessionRecord
import com.example.data.model.Subject
import com.example.data.model.TaskItem
import com.example.data.model.UserBadge
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceMode
import com.example.data.model.XpTransaction
import com.example.domain.BadgeCatalog
import com.example.domain.DateKeys
import com.example.domain.GoalProgressEngine
import com.example.domain.ProgressHorizonEngine
import com.example.domain.SchedulePlannerEngine
import com.example.domain.SmartRecoveryEngine
import com.example.domain.SpacedRevisionEngine
import com.example.domain.XpRules
import com.example.reminders.ReminderScheduler
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface CaptureUiState {
    data object Idle : CaptureUiState
    data class Analyzing(val stageLabel: String) : CaptureUiState
    data class PreviewReady(val preview: LifeCapturePreview) : CaptureUiState
    data class Error(val message: String) : CaptureUiState
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

class AppViewModel(
    private val appContext: Context,
    private val repo: UnfoldRepository,
    private val aiRepo: GeminiAiRepository = GeminiAiRepository(),
    initialDisplayName: String = "Student"
) : ViewModel() {

    private fun <T> Flow<T>.safeState(default: T): StateFlow<T> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            _toastMessage.value = fsErr?.message ?: error.message ?: "Unable to sync data."
            emit(default)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), default)

    val profile: StateFlow<UserProfile?> = repo.observeProfile().safeState(null)
    val goals: StateFlow<List<Goal>> = repo.observeGoals().safeState(emptyList())
    val milestones: StateFlow<List<Milestone>> = repo.observeMilestones().safeState(emptyList())
    val tasks: StateFlow<List<TaskItem>> = repo.observeTasks().safeState(emptyList())
    val subjects: StateFlow<List<Subject>> = repo.observeSubjects().safeState(emptyList())
    val chapters: StateFlow<List<Chapter>> = repo.observeChapters().safeState(emptyList())
    val exams: StateFlow<List<Examination>> = repo.observeExams().safeState(emptyList())
    val habits: StateFlow<List<Habit>> = repo.observeHabits().safeState(emptyList())
    val routines: StateFlow<List<Routine>> = repo.observeRoutines().safeState(emptyList())
    val sessions: StateFlow<List<SessionRecord>> = repo.observeSessions().safeState(emptyList())
    val notes: StateFlow<List<NoteItem>> = repo.observeNotes().safeState(emptyList())
    val calendarEvents: StateFlow<List<CalendarEvent>> = repo.observeCalendarEvents().safeState(emptyList())
    val xpTransactions: StateFlow<List<XpTransaction>> = repo.observeXpTransactions().safeState(emptyList())
    val badges: StateFlow<List<UserBadge>> = repo.observeBadges().safeState(emptyList())
    val aiMessages: StateFlow<List<AiMessage>> = repo.observeAiMessages().safeState(emptyList())

    private val _selectedHorizon = MutableStateFlow(ProgressHorizon.TODAY)
    val selectedHorizon: StateFlow<ProgressHorizon> = _selectedHorizon.asStateFlow()

    private val _captureState = MutableStateFlow<CaptureUiState>(CaptureUiState.Idle)
    val captureState: StateFlow<CaptureUiState> = _captureState.asStateFlow()

    private val _copilotState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val copilotState: StateFlow<AiStreamState> = _copilotState.asStateFlow()

    private val _weeklyReviewState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val weeklyReviewState: StateFlow<AiStreamState> = _weeklyReviewState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _celebration = MutableStateFlow<CelebrationEvent?>(null)
    val celebration: StateFlow<CelebrationEvent?> = _celebration.asStateFlow()

    private val _recoverySuggestions = MutableStateFlow<List<RecoverySuggestion>>(emptyList())
    val recoverySuggestions: StateFlow<List<RecoverySuggestion>> = _recoverySuggestions.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    val horizonSnapshot: StateFlow<HorizonProgressSnapshot> = combine(
        _selectedHorizon,
        tasks,
        goals,
        milestones,
        combine(habits, sessions, badges, profile) { h, s, b, p ->
            Quad(h, s, b, p?.totalXp ?: 0L)
        }
    ) { horizon, t, g, m, quad ->
        ProgressHorizonEngine.compute(
            horizon = horizon,
            tasks = t,
            goals = g,
            milestones = m,
            habits = quad.first,
            sessions = quad.second,
            badges = quad.third,
            totalXp = quad.fourth
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        ProgressHorizonEngine.compute(
            ProgressHorizon.TODAY, emptyList(), emptyList(), emptyList(),
            emptyList(), emptyList(), emptyList(), 0L
        )
    )

    val badgeStates: StateFlow<List<BadgeProgressState>> = combine(
        goals,
        milestones,
        tasks,
        chapters,
        combine(habits, sessions, notes, badges, profile) { h, s, n, b, p ->
            Five(h, s, n, b, p?.totalXp ?: 0L)
        }
    ) { g, m, t, c, five ->
        BadgeCatalog.evaluateAll(g, m, t, c, five.a, five.b, five.c, five.e, five.d)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            repo.ensureProfileExists(initialDisplayName).onFailure {
                _toastMessage.value = "Sync setup issue: ${it.localizedMessage}"
            }
        }
        viewModelScope.launch {
            profile.collect { p ->
                if (p != null) {
                    AttentionPrefs.prefs(appContext).edit()
                        .putInt(AttentionPrefs.KEY_QUIET_START, p.quietStartHour)
                        .putInt(AttentionPrefs.KEY_QUIET_END, p.quietEndHour)
                        .apply()
                }
            }
        }
    }

    fun selectHorizon(horizon: ProgressHorizon) {
        _selectedHorizon.value = horizon
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun dismissCelebration() {
        _celebration.value = null
    }

    fun clearExportedJson() {
        _exportedJson.value = null
    }

    fun updateProfileFields(updates: Map<String, Any?>) {
        viewModelScope.launch {
            repo.updateProfile(updates).onFailure {
                _toastMessage.value = it.localizedMessage ?: "Couldn't save preferences."
            }
        }
    }

    fun setWorkspaceMode(mode: WorkspaceMode) = updateProfileFields(mapOf("workspaceMode" to mode.name))

    // --- TASKS ---
    fun addOrUpdateTask(task: TaskItem) {
        viewModelScope.launch {
            repo.saveTask(task).onSuccess { id ->
                val mode = ReminderMode.safeValueOf(task.reminderMode)
                if (!task.completed && task.dueDate.isNotBlank() && mode != ReminderMode.NONE) {
                    val p = profile.value
                    val outcome = ReminderScheduler.schedule(
                        context = appContext,
                        itemId = id,
                        title = task.title,
                        dateIso = task.dueDate,
                        timeHhMm = task.reminderTime.ifBlank { task.startTime },
                        advanceMinutes = task.reminderAdvanceMinutes,
                        mode = mode,
                        snoozeMinutes = task.snoozeMinutes,
                        quietStartHour = p?.quietStartHour ?: 23,
                        quietEndHour = p?.quietEndHour ?: 7
                    )
                    _toastMessage.value = if (outcome.scheduled) "Saved • ${outcome.statusNote}" else "Task saved"
                } else {
                    _toastMessage.value = "Task saved"
                }
                checkAndUnlockBadges()
            }.onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save task" }
        }
    }

    fun toggleTask(task: TaskItem) {
        val nextDone = !task.completed
        viewModelScope.launch {
            repo.toggleTaskComplete(task.id, nextDone).onSuccess {
                if (nextDone) {
                    ReminderScheduler.cancel(appContext, task.id)
                    if (XpRules.canAwardDailyXp("TASK", DateKeys.today(), xpTransactions.value)) {
                        val awarded = repo.awardXpIdempotent(
                            XpRules.taskEventKey(task.id), "TASK", task.title, XpRules.TASK_COMPLETE_XP
                        ).getOrDefault(false)
                        if (awarded) {
                            _toastMessage.value = "Completed! +${XpRules.TASK_COMPLETE_XP} XP"
                        }
                    }
                    checkAndUnlockBadges()
                }
            }.onFailure { _toastMessage.value = it.localizedMessage ?: "Couldn't update task" }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            ReminderScheduler.cancel(appContext, taskId)
            repo.deleteDocument("tasks", taskId)
        }
    }

    // --- GOALS & MILESTONES ---
    fun saveGoal(goal: Goal) {
        viewModelScope.launch {
            repo.saveGoal(goal).onSuccess {
                _toastMessage.value = "Goal saved"
                checkAndUnlockBadges()
            }.onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save goal" }
        }
    }

    fun completeGoal(goal: Goal) {
        viewModelScope.launch {
            repo.updateGoalStatus(goal.id, GoalStatus.COMPLETED.name).onSuccess {
                val awarded = repo.awardXpIdempotent(
                    XpRules.goalEventKey(goal.id), "GOAL", goal.title, goal.xpReward.coerceAtLeast(XpRules.GOAL_COMPLETE_XP)
                ).getOrDefault(false)
                val nextLevel = XpRules.levelForXp((profile.value?.totalXp ?: 0L) + if (awarded) goal.xpReward else 0)
                val leveledUp = nextLevel > (profile.value?.currentLevel ?: 1)
                _celebration.value = CelebrationEvent(
                    id = UUID.randomUUID().toString(),
                    title = "Goal Achieved!",
                    subtitle = goal.title,
                    xpEarned = if (awarded) goal.xpReward else 0,
                    isMajor = true,
                    newLevel = if (leveledUp) nextLevel else null
                )
                checkAndUnlockBadges()
            }
        }
    }

    fun saveMilestone(milestone: Milestone) {
        viewModelScope.launch {
            repo.saveMilestone(milestone).onSuccess { _toastMessage.value = "Milestone saved" }
        }
    }

    fun toggleMilestone(milestone: Milestone) {
        val nextDone = !milestone.completed
        viewModelScope.launch {
            repo.toggleMilestoneComplete(milestone.id, nextDone).onSuccess {
                if (nextDone) {
                    val xp = milestone.xpReward.coerceIn(XpRules.MILESTONE_MIN_XP, XpRules.MILESTONE_MAX_XP)
                    val awarded = repo.awardXpIdempotent(
                        XpRules.milestoneEventKey(milestone.id), "MILESTONE", milestone.title, xp
                    ).getOrDefault(false)
                    val nextXp = (profile.value?.totalXp ?: 0L) + if (awarded) xp else 0
                    val nextLevel = XpRules.levelForXp(nextXp)
                    val leveledUp = nextLevel > (profile.value?.currentLevel ?: 1)
                    _celebration.value = CelebrationEvent(
                        id = UUID.randomUUID().toString(),
                        title = "Milestone Reached",
                        subtitle = milestone.title,
                        xpEarned = if (awarded) xp else 0,
                        isMajor = true,
                        newLevel = if (leveledUp) nextLevel else null
                    )
                    // Check if all milestones in parent goal are complete
                    val parentGoal = goals.value.firstOrNull { it.id == milestone.goalId }
                    if (parentGoal != null) {
                        val updatedProgress = GoalProgressEngine.goalProgress(
                            parentGoal.id,
                            milestones.value.map { if (it.id == milestone.id) it.copy(completed = true) else it },
                            tasks.value
                        )
                        if (updatedProgress >= 1f && parentGoal.status != GoalStatus.COMPLETED.name) {
                            _toastMessage.value = "All milestones complete! Ready to mark \"${parentGoal.title}\" achieved."
                        }
                    }
                    checkAndUnlockBadges()
                }
            }
        }
    }

    // --- STUDY MODE ---
    fun saveSubject(subject: Subject) {
        viewModelScope.launch { repo.saveSubject(subject).onSuccess { _toastMessage.value = "Subject saved" } }
    }

    fun saveChapter(chapter: Chapter) {
        viewModelScope.launch {
            repo.saveChapter(chapter).onSuccess { id ->
                if (chapter.status == ChapterStatus.COMPLETED.name) {
                    repo.awardXpIdempotent(
                        XpRules.chapterEventKey(id), "CHAPTER", chapter.title, XpRules.CHAPTER_COMPLETE_XP
                    )
                }
                checkAndUnlockBadges()
                _toastMessage.value = "Chapter updated"
            }
        }
    }

    fun logChapterRevision(chapter: Chapter, confidence: Int) {
        val nextCount = chapter.revisionCount + 1
        val nextDate = SpacedRevisionEngine.computeNextRevisionDate(confidence, nextCount)
        val nextStatus = if (confidence >= 4) ChapterStatus.COMPLETED.name else ChapterStatus.NEEDS_REVISION.name
        saveChapter(
            chapter.copy(
                confidence = confidence,
                revisionCount = nextCount,
                lastRevisedDate = DateKeys.today(),
                nextRevisionDate = nextDate,
                status = nextStatus
            )
        )
        _toastMessage.value = "Revision logged • Next review ${DateKeys.formatShort(nextDate)}"
    }

    fun saveExam(exam: Examination) {
        viewModelScope.launch { repo.saveExam(exam).onSuccess { _toastMessage.value = "Exam saved" } }
    }

    // --- HABITS & ROUTINES ---
    fun saveHabit(habit: Habit) {
        viewModelScope.launch { repo.saveHabit(habit).onSuccess { _toastMessage.value = "Habit saved" } }
    }

    fun toggleHabitToday(habit: Habit) {
        val today = DateKeys.today()
        val set = habit.completedDatesSet().toMutableSet()
        if (set.contains(today)) set.remove(today) else set.add(today)
        val sorted = set.sortedDescending()
        // Gentle streak count based on consecutive logged dates
        var streak = 0
        var cursor = java.time.LocalDate.now()
        while (set.contains(cursor.toString())) {
            streak++
            cursor = cursor.minusDays(1)
        }
        viewModelScope.launch {
            repo.saveHabit(
                habit.copy(
                    completedDatesCsv = sorted.take(180).joinToString(","),
                    streakCount = streak
                )
            ).onSuccess { checkAndUnlockBadges() }
        }
    }

    fun saveRoutine(routine: Routine) {
        viewModelScope.launch { repo.saveRoutine(routine).onSuccess { _toastMessage.value = "Routine saved" } }
    }

    fun completeRoutine(routine: Routine) {
        viewModelScope.launch {
            repo.saveRoutine(routine.copy(lastCompletedDate = DateKeys.today()))
            _toastMessage.value = "${routine.title} completed!"
        }
    }

    // --- SESSIONS & NOTES & CALENDAR ---
    fun logSession(
        mode: SessionMode,
        title: String,
        durationMinutes: Int,
        taskId: String = "",
        subjectId: String = "",
        chapterId: String = "",
        confidenceRating: Int = 0
    ) {
        if (durationMinutes <= 0) return
        viewModelScope.launch {
            repo.saveSession(
                SessionRecord(
                    mode = mode.name,
                    title = title.ifBlank { mode.label },
                    durationMinutes = durationMinutes,
                    sessionDate = DateKeys.today(),
                    taskId = taskId,
                    subjectId = subjectId,
                    chapterId = chapterId,
                    confidenceRating = confidenceRating
                )
            ).onSuccess { id ->
                if (durationMinutes >= XpRules.MIN_SESSION_MINUTES_FOR_XP &&
                    XpRules.canAwardDailyXp("SESSION", DateKeys.today(), xpTransactions.value)
                ) {
                    val awarded = repo.awardXpIdempotent(
                        XpRules.sessionEventKey(id), "SESSION", title.ifBlank { mode.label }, XpRules.SESSION_COMPLETE_XP
                    ).getOrDefault(false)
                    _toastMessage.value = if (awarded) "Session logged • +${XpRules.SESSION_COMPLETE_XP} XP" else "Session logged"
                } else {
                    _toastMessage.value = "Session logged (${durationMinutes}m)"
                }
                checkAndUnlockBadges()
            }
        }
    }

    fun saveNote(note: NoteItem) {
        viewModelScope.launch {
            repo.saveNote(note).onSuccess {
                if (note.noteType == NoteType.REFLECTION.name || note.noteType == NoteType.JOURNAL.name) {
                    val awarded = repo.awardXpIdempotent(
                        XpRules.reflectionEventKey(DateKeys.today()),
                        "REFLECTION",
                        "Daily Reflection",
                        XpRules.WEEKLY_REFLECTION_XP
                    ).getOrDefault(false)
                    if (awarded) _toastMessage.value = "Reflection saved • +${XpRules.WEEKLY_REFLECTION_XP} XP"
                    else _toastMessage.value = "Saved"
                } else {
                    _toastMessage.value = "Note saved"
                }
                checkAndUnlockBadges()
            }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch { repo.deleteDocument("notes", noteId) }
    }

    fun saveCalendarEvent(ev: CalendarEvent) {
        viewModelScope.launch { repo.saveCalendarEvent(ev).onSuccess { _toastMessage.value = "Event added" } }
    }

    // --- LIFE CAPTURE AI PLANNING INBOX ---
    fun analyzeLifeCapture(rawInput: String, attachmentBitmap: Bitmap? = null) {
        if (rawInput.isBlank() && attachmentBitmap == null) {
            _toastMessage.value = "Write a thought or attach an image first."
            return
        }
        viewModelScope.launch {
            _captureState.value = CaptureUiState.Analyzing("Understanding your input…")
            try {
                val p = profile.value
                val allowed = p?.aiContextAllowed ?: true
                val defaultMode = ReminderMode.safeValueOf(p?.defaultReminderMode)
                val preview = aiRepo.analyzeLifeCapture(
                    rawInput = rawInput,
                    attachmentBitmap = attachmentBitmap,
                    contextAllowed = allowed,
                    goals = goals.value,
                    subjects = subjects.value,
                    chapters = chapters.value,
                    tasks = tasks.value,
                    defaultReminderMode = defaultMode
                )

                val scheduleCandidates = preview.items
                    .filter {
                        it.entityType in listOf(
                            CaptureEntityType.TASK,
                            CaptureEntityType.STUDY_SESSION,
                            CaptureEntityType.CALENDAR_EVENT
                        )
                    }
                    .map { Triple(it.id, it.title, it.estimatedDurationMinutes.coerceAtLeast(15)) }

                val (blocks, warning) = SchedulePlannerEngine.buildDailyFit(
                    candidates = scheduleCandidates,
                    existingTasks = tasks.value,
                    existingEvents = calendarEvents.value,
                    targetDate = DateKeys.today(),
                    workStartHour = p?.workStartHour ?: 16,
                    workEndHour = p?.workEndHour ?: 22,
                    breakMinutes = p?.breakMinutes ?: 15
                )

                _captureState.value = CaptureUiState.PreviewReady(
                    preview.copy(
                        suggestedSchedule = blocks,
                        overloadWarning = warning
                    )
                )
            } catch (e: TimeoutCancellationException) {
                Log.e("LifeCapture", "AI capture timed out", e)
                _captureState.value = CaptureUiState.Error("Life Capture timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("LifeCapture", "AI capture failed", e)
                _captureState.value = CaptureUiState.Error(e.localizedMessage ?: "Couldn't organize input right now.")
            }
        }
    }

    fun updateProposalItem(itemId: String, transform: (CaptureProposalItem) -> CaptureProposalItem) {
        val current = _captureState.value as? CaptureUiState.PreviewReady ?: return
        val updated = current.preview.items.map { if (it.id == itemId) transform(it) else it }
        _captureState.value = CaptureUiState.PreviewReady(current.preview.copy(items = updated))
    }

    fun removeProposalItem(itemId: String) {
        val current = _captureState.value as? CaptureUiState.PreviewReady ?: return
        val updated = current.preview.items.filterNot { it.id == itemId }
        _captureState.value = CaptureUiState.PreviewReady(current.preview.copy(items = updated))
    }

    fun dismissCapturePreview() {
        _captureState.value = CaptureUiState.Idle
    }

    fun approveCaptureItems(onlySelected: Boolean, singleItemId: String? = null) {
        val current = _captureState.value as? CaptureUiState.PreviewReady ?: return
        val targets = when {
            singleItemId != null -> current.preview.items.filter { it.id == singleItemId }
            onlySelected -> current.preview.items.filter { it.selected && !it.approved }
            else -> current.preview.items.filter { !it.approved }
        }
        if (targets.isEmpty()) return

        viewModelScope.launch {
            val captureId = UUID.randomUUID().toString()
            repo.commitCaptureProposals(
                approvedItems = targets,
                captureId = captureId,
                existingGoals = goals.value,
                existingSubjects = subjects.value
            ).onSuccess { savedPairs ->
                val p = profile.value
                var exactRestrictedNote = false
                savedPairs.forEach { (id, item) ->
                    if (item.reminderMode != ReminderMode.NONE && item.suggestedDate.isNotBlank()) {
                        val outcome = ReminderScheduler.schedule(
                            context = appContext,
                            itemId = id,
                            title = item.title,
                            dateIso = item.suggestedDate,
                            timeHhMm = item.suggestedTime,
                            advanceMinutes = item.reminderAdvanceMinutes,
                            mode = item.reminderMode,
                            snoozeMinutes = item.snoozeMinutes,
                            quietStartHour = p?.quietStartHour ?: 23,
                            quietEndHour = p?.quietEndHour ?: 7
                        )
                        if (outcome.scheduled && !outcome.exactAlarmUsed) {
                            exactRestrictedNote = true
                        }
                    }
                }
                val suffix = if (exactRestrictedNote) " (flexible reminders used)" else ""
                _toastMessage.value = "Added ${savedPairs.size} item(s) to UNFOLD$suffix"
                if (singleItemId != null) {
                    val remaining = current.preview.items.map {
                        if (it.id == singleItemId) it.copy(approved = true, selected = false) else it
                    }
                    if (remaining.all { it.approved }) {
                        _captureState.value = CaptureUiState.Idle
                    } else {
                        _captureState.value = CaptureUiState.PreviewReady(current.preview.copy(items = remaining))
                    }
                } else {
                    _captureState.value = CaptureUiState.Idle
                }
                checkAndUnlockBadges()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to save approved items."
            }
        }
    }

    // --- GOAL BREAKDOWN ---
    fun requestGoalBreakdown(goal: Goal) {
        viewModelScope.launch {
            _captureState.value = CaptureUiState.Analyzing("Building roadmap for \"${goal.title}\"…")
            try {
                val (summary, msItems, taskItems) = aiRepo.breakdownGoal(
                    goal.title, goal.description, goal.targetDate
                )
                val all = msItems + taskItems
                _captureState.value = CaptureUiState.PreviewReady(
                    LifeCapturePreview(
                        rawInput = goal.title,
                        summary = summary,
                        items = all
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _captureState.value = CaptureUiState.Error(e.localizedMessage ?: "Could not generate roadmap.")
            }
        }
    }

    // --- SMART RECOVERY ---
    fun computeSmartRecovery() {
        val hours = profile.value?.availableHoursPerDay ?: 4.0
        _recoverySuggestions.value = SmartRecoveryEngine.analyzeUnfinished(tasks.value, hours)
    }

    fun applyRecoverySuggestions(selectedIds: Set<String>) {
        viewModelScope.launch {
            val suggestions = _recoverySuggestions.value.filter { it.taskId in selectedIds }
            suggestions.forEach { s ->
                val task = tasks.value.firstOrNull { it.id == s.taskId } ?: return@forEach
                repo.saveTask(
                    task.copy(
                        dueDate = s.suggestedDate,
                        durationMinutes = s.suggestedDurationMinutes,
                        durationEstimated = true
                    )
                )
            }
            _recoverySuggestions.value = emptyList()
            _toastMessage.value = "Updated ${suggestions.size} task(s) for a lighter plan"
        }
    }

    // --- AI COPILOT & WEEKLY REVIEW ---
    private fun buildContextSnapshot(): String {
        if (profile.value?.aiContextAllowed == false) return ""
        val snap = horizonSnapshot.value
        return buildString {
            appendLine("Level ${snap.level} | Total XP: ${snap.xpEarned} | Today: ${snap.completedCount}/${snap.totalCount} tasks, ${snap.focusMinutes}m focused, ${snap.habitRatePercent}% habits.")
            appendLine("Active Goals (${goals.value.count { it.status == "ACTIVE" }}): " +
                goals.value.take(8).joinToString("; ") { "${it.title} [${it.horizon}]" })
            appendLine("Milestones completed: ${milestones.value.count { it.completed }}/${milestones.value.size}")
            appendLine("Subjects (${subjects.value.size}): " + subjects.value.joinToString(", ") { it.name })
            appendLine("Chapters completed: ${chapters.value.count { it.status == "COMPLETED" }}/${chapters.value.size}")
            appendLine("Unfinished tasks: ${tasks.value.count { !it.completed }}")
            appendLine("Exams: " + exams.value.take(5).joinToString("; ") { "${it.title} on ${it.examDate}" })
        }
    }

    fun sendCopilotMessage(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repo.saveAiMessage("USER", text)
            _copilotState.value = AiStreamState.Loading
            try {
                val history = aiMessages.value.sortedBy { it.createdAt?.seconds ?: 0L }.map { it.role to it.text }
                val reply = aiRepo.streamCopilotReply(
                    history = history,
                    userMessage = text,
                    contextSnapshot = buildContextSnapshot(),
                    onDelta = { partial -> _copilotState.value = AiStreamState.Streaming(partial) }
                )
                if (reply.isNotBlank()) {
                    repo.saveAiMessage("MODEL", reply)
                }
                _copilotState.value = AiStreamState.Idle
            } catch (e: TimeoutCancellationException) {
                _copilotState.value = AiStreamState.Error("Copilot timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _copilotState.value = AiStreamState.Error(e.localizedMessage ?: "Copilot failed to respond.")
            }
        }
    }

    fun clearCopilotHistory() {
        viewModelScope.launch {
            repo.clearAiConversations()
            _copilotState.value = AiStreamState.Idle
            _toastMessage.value = "AI conversation deleted"
        }
    }

    fun generateWeeklyReview() {
        viewModelScope.launch {
            _weeklyReviewState.value = AiStreamState.Loading
            try {
                val result = aiRepo.generateWeeklyReview(buildContextSnapshot()) { partial ->
                    _weeklyReviewState.value = AiStreamState.Streaming(partial)
                }
                _weeklyReviewState.value = AiStreamState.Streaming(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _weeklyReviewState.value = AiStreamState.Error(e.localizedMessage ?: "Could not generate weekly review.")
            }
        }
    }

    // --- EXPORT & DELETE ---
    fun exportData() {
        viewModelScope.launch {
            repo.exportAllDataJson().onSuccess { json ->
                _exportedJson.value = json
            }.onFailure { _toastMessage.value = it.localizedMessage ?: "Export failed" }
        }
    }

    fun deleteAccountData(onComplete: () -> Unit) {
        viewModelScope.launch {
            repo.deleteAllUserData().onSuccess {
                _toastMessage.value = "All cloud data removed"
                onComplete()
            }.onFailure { _toastMessage.value = it.localizedMessage ?: "Deletion failed" }
        }
    }

    private suspend fun checkAndUnlockBadges() {
        val evaluated = BadgeCatalog.evaluateAll(
            goals.value, milestones.value, tasks.value, chapters.value,
            habits.value, sessions.value, notes.value,
            profile.value?.totalXp ?: 0L, badges.value
        )
        val savedKeys = badges.value.map { it.badgeKey }.toSet()
        evaluated.filter { it.unlocked && it.definition.key !in savedKeys }.forEach { newly ->
            val ok = repo.unlockBadgeIdempotent(
                newly.definition.key, newly.definition.title, newly.definition.category
            ).getOrDefault(false)
            if (ok && _celebration.value == null) {
                _celebration.value = CelebrationEvent(
                    id = UUID.randomUUID().toString(),
                    title = "Badge Unlocked!",
                    subtitle = newly.definition.description,
                    xpEarned = 0,
                    isMajor = false,
                    badgeTitle = newly.definition.title
                )
            }
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
    private data class Five<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
