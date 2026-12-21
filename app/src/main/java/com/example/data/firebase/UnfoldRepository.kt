package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AiMessage
import com.example.data.model.CalendarEvent
import com.example.data.model.CaptureEntityType
import com.example.data.model.CaptureProposalItem
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.Examination
import com.example.data.model.Goal
import com.example.data.model.Habit
import com.example.data.model.Milestone
import com.example.data.model.NoteItem
import com.example.data.model.NoteType
import com.example.data.model.Routine
import com.example.data.model.SessionRecord
import com.example.data.model.Subject
import com.example.data.model.TaskItem
import com.example.data.model.UserBadge
import com.example.data.model.UserProfile
import com.example.data.model.XpTransaction
import com.example.domain.DateKeys
import com.example.domain.XpRules
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class UnfoldRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your progress.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeSubcollection(
        collection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collection"
        emitAll(
            userDoc(uid).collection(collection)
                .snapshots()
                .map { snap ->
                    snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeGoals(): Flow<List<Goal>> = observeSubcollection("goals", Goal::class.java)
    fun observeMilestones(): Flow<List<Milestone>> = observeSubcollection("milestones", Milestone::class.java)
    fun observeTasks(): Flow<List<TaskItem>> = observeSubcollection("tasks", TaskItem::class.java)
    fun observeSubjects(): Flow<List<Subject>> = observeSubcollection("subjects", Subject::class.java)
    fun observeChapters(): Flow<List<Chapter>> = observeSubcollection("chapters", Chapter::class.java)
    fun observeExams(): Flow<List<Examination>> = observeSubcollection("exams", Examination::class.java)
    fun observeHabits(): Flow<List<Habit>> = observeSubcollection("habits", Habit::class.java)
    fun observeRoutines(): Flow<List<Routine>> = observeSubcollection("routines", Routine::class.java)
    fun observeSessions(): Flow<List<SessionRecord>> = observeSubcollection("sessions", SessionRecord::class.java)
    fun observeNotes(): Flow<List<NoteItem>> = observeSubcollection("notes", NoteItem::class.java)
    fun observeCalendarEvents(): Flow<List<CalendarEvent>> = observeSubcollection("calendarEvents", CalendarEvent::class.java)
    fun observeXpTransactions(): Flow<List<XpTransaction>> = observeSubcollection("xpTransactions", XpTransaction::class.java)
    fun observeBadges(): Flow<List<UserBadge>> = observeSubcollection("userBadges", UserBadge::class.java)
    fun observeAiMessages(): Flow<List<AiMessage>> = observeSubcollection("aiConversations", AiMessage::class.java)

    suspend fun ensureProfileExists(defaultDisplayName: String): Result<Unit> = runCatchingFs(OperationType.CREATE, "users/profile") {
        val uid = requireUserId()
        val ref = userDoc(uid)
        val snap = ref.get().await()
        if (!snap.exists()) {
            val payload = mapOf(
                "userId" to uid,
                "displayName" to defaultDisplayName.ifBlank { "Student" }.take(120),
                "workspaceMode" to "STUDY",
                "themeMode" to "DARK",
                "accentPreset" to "INDIGO_CYAN",
                "reducedMotion" to false,
                "aiContextAllowed" to true,
                "preferredLanguage" to "Auto (EN / HI / Hinglish)",
                "availableHoursPerDay" to 4.0,
                "workStartHour" to 16,
                "workEndHour" to 22,
                "breakMinutes" to 15,
                "quietStartHour" to 23,
                "quietEndHour" to 7,
                "defaultReminderMode" to "NORMAL",
                "restDays" to "SUNDAY",
                "dashboardWidgets" to "PRIORITY,SESSIONS,HABITS,EXAMS,MILESTONES,FOCUS,SUGGESTION",
                "onboardingCompleted" to false,
                "totalXp" to 0L,
                "currentLevel" to 1,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
        }
    }

    suspend fun updateProfile(updates: Map<String, Any?>): Result<Unit> = runCatchingFs(OperationType.UPDATE, "users/profile") {
        val uid = requireUserId()
        val clean = updates.filterValues { it != null }.toMutableMap()
        clean["updatedAt"] = FieldValue.serverTimestamp()
        userDoc(uid).update(clean).await()
    }

    suspend fun saveGoal(goal: Goal): Result<String> = runCatchingFsId(OperationType.CREATE, "goals") {
        val uid = requireUserId()
        val ref = if (goal.id.isBlank()) userDoc(uid).collection("goals").document()
        else userDoc(uid).collection("goals").document(goal.id)
        val data = mutableMapOf<String, Any>(
            "userId" to uid,
            "title" to goal.title.trim().take(200).ifBlank { "Untitled Goal" },
            "description" to goal.description.trim().take(2000),
            "category" to goal.category.trim().take(60).ifBlank { "General" },
            "area" to goal.area,
            "horizon" to goal.horizon,
            "priority" to goal.priority,
            "status" to goal.status,
            "targetDate" to goal.targetDate.take(30),
            "subjectId" to goal.subjectId.take(128),
            "reflection" to goal.reflection.take(2000),
            "xpReward" to goal.xpReward.coerceIn(0, 1000),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (goal.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
        } else {
            ref.update(data).await()
        }
        ref.id
    }

    suspend fun saveMilestone(milestone: Milestone): Result<String> = runCatchingFsId(OperationType.CREATE, "milestones") {
        val uid = requireUserId()
        val ref = if (milestone.id.isBlank()) userDoc(uid).collection("milestones").document()
        else userDoc(uid).collection("milestones").document(milestone.id)
        val data = mutableMapOf<String, Any>(
            "userId" to uid,
            "goalId" to milestone.goalId.take(128),
            "title" to milestone.title.trim().take(200).ifBlank { "Milestone" },
            "description" to milestone.description.trim().take(1500),
            "targetDate" to milestone.targetDate.take(30),
            "weight" to milestone.weight.coerceIn(1, 10),
            "xpReward" to milestone.xpReward.coerceIn(0, 500),
            "completed" to milestone.completed,
            "completedDate" to milestone.completedDate.take(30),
            "orderIndex" to milestone.orderIndex.coerceIn(0, 1000),
            "notes" to milestone.notes.take(1500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (milestone.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
        } else {
            ref.update(data).await()
        }
        ref.id
    }

    suspend fun saveTask(task: TaskItem): Result<String> = runCatchingFsId(OperationType.CREATE, "tasks") {
        val uid = requireUserId()
        val ref = if (task.id.isBlank()) userDoc(uid).collection("tasks").document()
        else userDoc(uid).collection("tasks").document(task.id)
        val data = mutableMapOf<String, Any>(
            "userId" to uid,
            "title" to task.title.trim().take(220).ifBlank { "Untitled Task" },
            "description" to task.description.trim().take(2000),
            "area" to task.area,
            "category" to task.category.trim().take(60).ifBlank { "General" },
            "priority" to task.priority,
            "dueDate" to task.dueDate.take(30),
            "startTime" to task.startTime.take(20),
            "durationMinutes" to task.durationMinutes.coerceIn(0, 1440),
            "durationEstimated" to task.durationEstimated,
            "completed" to task.completed,
            "completedDate" to task.completedDate.take(30),
            "recurrence" to task.recurrence.take(40).ifBlank { "NONE" },
            "goalId" to task.goalId.take(128),
            "milestoneId" to task.milestoneId.take(128),
            "subjectId" to task.subjectId.take(128),
            "chapterId" to task.chapterId.take(128),
            "subtasksJson" to task.subtasksJson.take(4000).ifBlank { "[]" },
            "reminderMode" to task.reminderMode.take(40).ifBlank { "NORMAL" },
            "reminderTime" to task.reminderTime.take(30),
            "reminderAdvanceMinutes" to task.reminderAdvanceMinutes.coerceIn(0, 1440),
            "snoozeMinutes" to task.snoozeMinutes.coerceIn(1, 180),
            "sourceCaptureId" to task.sourceCaptureId.take(128),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (task.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
        } else {
            ref.update(data).await()
        }
        ref.id
    }

    suspend fun toggleTaskComplete(taskId: String, completed: Boolean): Result<Unit> =
        runCatchingFs(OperationType.UPDATE, "tasks/$taskId") {
            val uid = requireUserId()
            userDoc(uid).collection("tasks").document(taskId).update(
                mapOf(
                    "completed" to completed,
                    "completedDate" to if (completed) DateKeys.today() else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun toggleMilestoneComplete(milestoneId: String, completed: Boolean): Result<Unit> =
        runCatchingFs(OperationType.UPDATE, "milestones/$milestoneId") {
            val uid = requireUserId()
            userDoc(uid).collection("milestones").document(milestoneId).update(
                mapOf(
                    "completed" to completed,
                    "completedDate" to if (completed) DateKeys.today() else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun updateGoalStatus(goalId: String, status: String): Result<Unit> =
        runCatchingFs(OperationType.UPDATE, "goals/$goalId") {
            val uid = requireUserId()
            userDoc(uid).collection("goals").document(goalId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun saveSubject(subject: Subject): Result<String> = runCatchingFsId(OperationType.CREATE, "subjects") {
        val uid = requireUserId()
        val ref = if (subject.id.isBlank()) userDoc(uid).collection("subjects").document()
        else userDoc(uid).collection("subjects").document(subject.id)
        val data = mutableMapOf<String, Any>(
            "userId" to uid,
            "name" to subject.name.trim().take(120).ifBlank { "Subject" },
            "code" to subject.code.trim().take(40),
            "colorKey" to subject.colorKey.take(40).ifBlank { "INDIGO" },
            "targetChapters" to subject.targetChapters.coerceIn(0, 500),
            "notes" to subject.notes.take(2000),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (subject.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
        } else {
            ref.update(data).await()
        }
        ref.id
    }

    suspend fun saveChapter(chapter: Chapter): Result<String> = runCatchingFsId(OperationType.CREATE, "chapters") {
        val uid = requireUserId()
        val ref = if (chapter.id.isBlank()) userDoc(uid).collection("chapters").document()
        else userDoc(uid).collection("chapters").document(chapter.id)
        val data = mutableMapOf<String, Any>(
            "userId" to uid,
            "subjectId" to chapter.subjectId.take(128),
            "title" to chapter.title.trim().take(200).ifBlank { "Chapter" },
            "status" to chapter.status,
            "confidence" to chapter.confidence.coerceIn(0, 5),
            "revisionCount" to chapter.revisionCount.coerceIn(0, 1000),
            "lastRevisedDate" to chapter.lastRevisedDate.take(30),
            "nextRevisionDate" to chapter.nextRevisionDate.take(30),
            "notes" to chapter.notes.take(2500),
            "orderIndex" to chapter.orderIndex.coerceIn(0, 1000),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (chapter.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
        } else {
            ref.update(data).await()
        }
        ref.id
    }

    suspend fun saveExam(exam: Examination): Result<String> = runCatchingFsId(OperationType.CREATE, "exams") {
        val uid = requireUserId()
        val ref = if (exam.id.isBlank()) userDoc(uid).collection("exams").document()
        else userDoc(uid).collection("exams").document(exam.id)
        val data = mutableMapOf<String, Any>(
            "userId" to uid,
            "title" to exam.title.trim().take(200).ifBlank { "Examination" },
            "examDate" to exam.examDate.take(30).ifBlank { DateKeys.plusDays(14) },
            "subjectIdsCsv" to exam.subjectIdsCsv.take(1000),
            "syllabusNotes" to exam.syllabusNotes.take(2500),
            "readinessPercent" to exam.readinessPercent.coerceIn(0, 100),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (exam.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
        } else {
            ref.update(data).await()
        }
        ref.id
    }

    suspend fun saveHabit(habit: Habit): Result<String> = runCatchingFsId(OperationType.CREATE, "habits") {
        val uid = requireUserId()
        val ref = if (habit.id.isBlank()) userDoc(uid).collection("habits").document()
        else userDoc(uid).collection("habits").document(habit.id)
        val data = mutableMapOf<String, Any>(
            "userId" to uid,
            "title" to habit.title.trim().take(180).ifBlank { "Habit" },
            "category" to habit.category.take(60).ifBlank { "Wellness" },
            "recurrence" to habit.recurrence.take(40).ifBlank { "DAILY" },
            "targetPerWeek" to habit.targetPerWeek.coerceIn(1, 7),
            "routineId" to habit.routineId.take(128),
            "reminderMode" to habit.reminderMode.take(40).ifBlank { "NORMAL" },
            "reminderTime" to habit.reminderTime.take(30),
            "streakCount" to habit.streakCount.coerceIn(0, 10000),
            "completedDatesCsv" to habit.completedDatesCsv.take(8000),
            "archived" to habit.archived,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (habit.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
        } else {
            ref.update(data).await()
        }
        ref.id
    }

    suspend fun saveRoutine(routine: Routine): Result<String> = runCatchingFsId(OperationType.CREATE, "routines") {
        val uid = requireUserId()
        val ref = if (routine.id.isBlank()) userDoc(uid).collection("routines").document()
        else userDoc(uid).collection("routines").document(routine.id)
        val data = mutableMapOf<String, Any>(
            "userId" to uid,
            "title" to routine.title.trim().take(160).ifBlank { "Routine" },
            "timeOfDay" to routine.timeOfDay.take(40).ifBlank { "Morning" },
            "stepsJson" to routine.stepsJson.take(6000).ifBlank { "[]" },
            "reminderTime" to routine.reminderTime.take(30),
            "lastCompletedDate" to routine.lastCompletedDate.take(30),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (routine.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
        } else {
            ref.update(data).await()
        }
        ref.id
    }

    suspend fun saveSession(session: SessionRecord): Result<String> = runCatchingFsId(OperationType.CREATE, "sessions") {
        val uid = requireUserId()
        val ref = userDoc(uid).collection("sessions").document()
        val data = mapOf(
            "userId" to uid,
            "mode" to session.mode,
            "title" to session.title.trim().take(200),
            "durationMinutes" to session.durationMinutes.coerceIn(0, 1440),
            "sessionDate" to session.sessionDate.take(30).ifBlank { DateKeys.today() },
            "taskId" to session.taskId.take(128),
            "subjectId" to session.subjectId.take(128),
            "chapterId" to session.chapterId.take(128),
            "confidenceRating" to session.confidenceRating.coerceIn(0, 5),
            "notes" to session.notes.take(1500),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        ref.set(data).await()
        ref.id
    }

    suspend fun saveNote(note: NoteItem): Result<String> = runCatchingFsId(OperationType.CREATE, "notes") {
        val uid = requireUserId()
        val ref = if (note.id.isBlank()) userDoc(uid).collection("notes").document()
        else userDoc(uid).collection("notes").document(note.id)
        val data = mutableMapOf<String, Any>(
            "userId" to uid,
            "title" to note.title.trim().take(200).ifBlank { "Note" },
            "content" to note.content.take(12000),
            "noteType" to note.noteType,
            "pinned" to note.pinned,
            "noteDate" to note.noteDate.take(30).ifBlank { DateKeys.today() },
            "goalId" to note.goalId.take(128),
            "subjectId" to note.subjectId.take(128),
            "taskId" to note.taskId.take(128),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (note.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
        } else {
            ref.update(data).await()
        }
        ref.id
    }

    suspend fun saveCalendarEvent(ev: CalendarEvent): Result<String> = runCatchingFsId(OperationType.CREATE, "calendarEvents") {
        val uid = requireUserId()
        val ref = if (ev.id.isBlank()) userDoc(uid).collection("calendarEvents").document()
        else userDoc(uid).collection("calendarEvents").document(ev.id)
        val data = mutableMapOf<String, Any>(
            "userId" to uid,
            "title" to ev.title.trim().take(200).ifBlank { "Event" },
            "description" to ev.description.take(1500),
            "eventDate" to ev.eventDate.take(30).ifBlank { DateKeys.today() },
            "startTime" to ev.startTime.take(20).ifBlank { "16:00" },
            "durationMinutes" to ev.durationMinutes.coerceIn(5, 1440),
            "area" to ev.area,
            "recurrence" to ev.recurrence.take(40).ifBlank { "NONE" },
            "reminderMode" to ev.reminderMode.take(40).ifBlank { "NORMAL" },
            "reminderAdvanceMinutes" to ev.reminderAdvanceMinutes.coerceIn(0, 1440),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (ev.id.isBlank()) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
        } else {
            ref.update(data).await()
        }
        ref.id
    }

    suspend fun deleteDocument(collection: String, docId: String): Result<Unit> =
        runCatchingFs(OperationType.DELETE, "$collection/$docId") {
            val uid = requireUserId()
            userDoc(uid).collection(collection).document(docId).delete().await()
        }

    /** Atomically awards XP once per deterministic eventKey using Firestore transaction. */
    suspend fun awardXpIdempotent(
        eventKey: String,
        sourceType: String,
        sourceTitle: String,
        amount: Int
    ): Result<Boolean> {
        if (amount <= 0) return Result.success(false)
        val safeKey = eventKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return try {
            val uid = requireUserId()
            val txRef = userDoc(uid).collection("xpTransactions").document(safeKey)
            val profileRef = userDoc(uid)
            val awarded = db.runTransaction { tr ->
                val existingTx = tr.get(txRef)
                if (existingTx.exists()) return@runTransaction false
                val profSnap = tr.get(profileRef)
                val currentXp = (profSnap.getLong("totalXp") ?: 0L)
                val nextXp = currentXp + amount.toLong()
                val nextLevel = XpRules.levelForXp(nextXp)
                tr.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "eventKey" to safeKey,
                        "sourceType" to sourceType.take(60),
                        "sourceTitle" to sourceTitle.take(200),
                        "amount" to amount.coerceIn(1, 500),
                        "awardedDate" to DateKeys.today(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                if (profSnap.exists()) {
                    tr.update(
                        profileRef,
                        mapOf(
                            "totalXp" to nextXp,
                            "currentLevel" to nextLevel,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                true
            }.await()
            Result.success(awarded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "xpTransactions/$safeKey")
            Result.failure(e)
        }
    }

    suspend fun unlockBadgeIdempotent(badgeKey: String, title: String, category: String): Result<Boolean> {
        val safeKey = badgeKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("userBadges").document(safeKey)
            val unlocked = db.runTransaction { tr ->
                val snap = tr.get(ref)
                if (snap.exists()) return@runTransaction false
                tr.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "badgeKey" to safeKey,
                        "title" to title.take(120),
                        "category" to category.take(60),
                        "unlockedDate" to DateKeys.today(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                true
            }.await()
            Result.success(unlocked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "userBadges/$safeKey")
            Result.failure(e)
        }
    }

    suspend fun saveAiMessage(role: String, text: String, source: String = "COPILOT"): Result<Unit> =
        runCatchingFs(OperationType.CREATE, "aiConversations") {
            val uid = requireUserId()
            userDoc(uid).collection("aiConversations").document().set(
                mapOf(
                    "userId" to uid,
                    "role" to role,
                    "text" to text.take(16000).ifBlank { "(empty)" },
                    "source" to source.take(60),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun clearAiConversations(): Result<Unit> =
        runCatchingFs(OperationType.DELETE, "aiConversations") {
            val uid = requireUserId()
            val snap = userDoc(uid).collection("aiConversations").get().await()
            snap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }

    /** Commits approved Life Capture proposals into their canonical collections in order (goals -> milestones -> tasks/etc). */
    suspend fun commitCaptureProposals(
        approvedItems: List<CaptureProposalItem>,
        captureId: String,
        existingGoals: List<Goal>,
        existingSubjects: List<Subject>
    ): Result<List<Pair<String, CaptureProposalItem>>> {
        return try {
            val uid = requireUserId()
            val createdGoalIds = mutableMapOf<String, String>()
            val createdMilestoneIds = mutableMapOf<String, String>()
            val scheduledResults = mutableListOf<Pair<String, CaptureProposalItem>>()

            // Pass 1: Goals
            approvedItems.filter { it.entityType == CaptureEntityType.GOAL }.forEach { item ->
                val id = saveGoal(
                    Goal(
                        title = item.title,
                        description = item.description,
                        category = item.area.label,
                        area = item.area.name,
                        horizon = "MONTHLY",
                        priority = item.priority.name,
                        targetDate = item.suggestedDate
                    )
                ).getOrThrow()
                createdGoalIds[item.title.lowercase()] = id
                scheduledResults.add(id to item)
            }

            // Pass 2: Milestones
            approvedItems.filter { it.entityType == CaptureEntityType.MILESTONE }.forEach { item ->
                val parentId = createdGoalIds.entries.firstOrNull {
                    item.parentGoalOrSubject.isNotBlank() && it.key.contains(item.parentGoalOrSubject.lowercase())
                }?.value
                    ?: existingGoals.firstOrNull {
                        item.parentGoalOrSubject.isNotBlank() &&
                            it.title.contains(item.parentGoalOrSubject, ignoreCase = true)
                    }?.id
                    ?: createdGoalIds.values.firstOrNull()
                    ?: existingGoals.firstOrNull()?.id
                    ?: saveGoal(Goal(title = item.parentGoalOrSubject.ifBlank { item.title }, area = item.area.name)).getOrThrow()

                val id = saveMilestone(
                    Milestone(
                        goalId = parentId,
                        title = item.title,
                        description = item.description,
                        targetDate = item.suggestedDate,
                        weight = 2,
                        xpReward = XpRules.milestoneXp(2)
                    )
                ).getOrThrow()
                createdMilestoneIds[item.title.lowercase()] = id
                scheduledResults.add(id to item)
            }

            // Pass 3: Remaining items
            approvedItems.filter {
                it.entityType != CaptureEntityType.GOAL && it.entityType != CaptureEntityType.MILESTONE
            }.forEach { item ->
                val matchedGoalId = item.matchedExistingId.takeIf { item.matchedExistingType == "GOAL" }
                    ?: createdGoalIds.entries.firstOrNull {
                        item.parentGoalOrSubject.isNotBlank() && it.key.contains(item.parentGoalOrSubject.lowercase())
                    }?.value
                    ?: existingGoals.firstOrNull {
                        item.parentGoalOrSubject.isNotBlank() &&
                            it.title.contains(item.parentGoalOrSubject, ignoreCase = true)
                    }?.id ?: ""

                val matchedSubjectId = existingSubjects.firstOrNull {
                    item.parentGoalOrSubject.isNotBlank() &&
                        it.name.contains(item.parentGoalOrSubject, ignoreCase = true)
                }?.id ?: ""

                val matchedMilestoneId = createdMilestoneIds.entries.firstOrNull {
                    item.suggestedMilestone.isNotBlank() && it.key.contains(item.suggestedMilestone.lowercase())
                }?.value ?: ""

                when (item.entityType) {
                    CaptureEntityType.TASK,
                    CaptureEntityType.SUBTASK,
                    CaptureEntityType.STUDY_SESSION,
                    CaptureEntityType.REMINDER -> {
                        val id = saveTask(
                            TaskItem(
                                title = item.title,
                                description = item.description,
                                area = if (item.entityType == CaptureEntityType.STUDY_SESSION) "STUDY" else item.area.name,
                                category = item.entityType.label,
                                priority = item.priority.name,
                                dueDate = item.suggestedDate,
                                startTime = item.suggestedTime,
                                durationMinutes = item.estimatedDurationMinutes,
                                durationEstimated = item.isDurationEstimated,
                                recurrence = item.recurrence,
                                goalId = matchedGoalId,
                                milestoneId = matchedMilestoneId,
                                subjectId = matchedSubjectId,
                                reminderMode = item.reminderMode.name,
                                reminderTime = item.suggestedTime,
                                reminderAdvanceMinutes = item.reminderAdvanceMinutes,
                                snoozeMinutes = item.snoozeMinutes,
                                sourceCaptureId = captureId
                            )
                        ).getOrThrow()
                        scheduledResults.add(id to item)
                    }
                    CaptureEntityType.HABIT -> {
                        val id = saveHabit(
                            Habit(
                                title = item.title,
                                category = item.area.label,
                                recurrence = item.recurrence.ifBlank { "DAILY" },
                                targetPerWeek = if (item.recurrence == "WEEKLY") 3 else 7,
                                reminderMode = item.reminderMode.name,
                                reminderTime = item.suggestedTime
                            )
                        ).getOrThrow()
                        scheduledResults.add(id to item)
                    }
                    CaptureEntityType.ROUTINE -> {
                        val steps = JSONArray().apply { put(item.title) }.toString()
                        val id = saveRoutine(
                            Routine(
                                title = item.title,
                                timeOfDay = "Custom",
                                stepsJson = steps,
                                reminderTime = item.suggestedTime
                            )
                        ).getOrThrow()
                        scheduledResults.add(id to item)
                    }
                    CaptureEntityType.CALENDAR_EVENT -> {
                        val id = saveCalendarEvent(
                            CalendarEvent(
                                title = item.title,
                                description = item.description,
                                eventDate = item.suggestedDate.ifBlank { DateKeys.today() },
                                startTime = item.suggestedTime.ifBlank { "16:00" },
                                durationMinutes = item.estimatedDurationMinutes.coerceAtLeast(15),
                                area = item.area.name,
                                recurrence = item.recurrence,
                                reminderMode = item.reminderMode.name,
                                reminderAdvanceMinutes = item.reminderAdvanceMinutes
                            )
                        ).getOrThrow()
                        scheduledResults.add(id to item)
                    }
                    CaptureEntityType.NOTE,
                    CaptureEntityType.REFLECTION,
                    CaptureEntityType.FUTURE_IDEA -> {
                        val noteType = when (item.entityType) {
                            CaptureEntityType.REFLECTION -> NoteType.REFLECTION.name
                            CaptureEntityType.FUTURE_IDEA -> NoteType.IDEA.name
                            else -> NoteType.QUICK.name
                        }
                        val id = saveNote(
                            NoteItem(
                                title = item.title,
                                content = item.description.ifBlank { item.title },
                                noteType = noteType,
                                noteDate = item.suggestedDate.ifBlank { DateKeys.today() },
                                goalId = matchedGoalId,
                                subjectId = matchedSubjectId
                            )
                        ).getOrThrow()
                        scheduledResults.add(id to item)
                    }
                    CaptureEntityType.PROGRESS_UPDATE -> {
                        if (item.matchedExistingId.isNotBlank()) {
                            when (item.matchedExistingType) {
                                "CHAPTER" -> userDoc(uid).collection("chapters").document(item.matchedExistingId)
                                    .update(
                                        mapOf(
                                            "status" to ChapterStatus.COMPLETED.name,
                                            "lastRevisedDate" to DateKeys.today(),
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    ).await()
                                "TASK" -> toggleTaskComplete(item.matchedExistingId, true).getOrThrow()
                                "MILESTONE" -> toggleMilestoneComplete(item.matchedExistingId, true).getOrThrow()
                                "GOAL" -> updateGoalStatus(item.matchedExistingId, "COMPLETED").getOrThrow()
                            }
                            scheduledResults.add(item.matchedExistingId to item)
                        }
                    }
                    else -> Unit
                }
            }
            Result.success(scheduledResults)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "lifeCapture/commit")
            Result.failure(e)
        }
    }

    suspend fun exportAllDataJson(): Result<String> = runCatchingFsId(OperationType.GET, "export") {
        val uid = requireUserId()
        val root = JSONObject()
        val collections = listOf(
            "goals", "milestones", "tasks", "subjects", "chapters", "exams",
            "habits", "routines", "sessions", "notes", "calendarEvents",
            "xpTransactions", "userBadges"
        )
        root.put("exportedAt", DateKeys.today())
        val profile = userDoc(uid).get().await().data
        root.put("profile", JSONObject(profile?.mapValues { it.value.toString() } ?: emptyMap<String, String>()))
        collections.forEach { col ->
            val snap = userDoc(uid).collection(col).get().await()
            val arr = JSONArray()
            snap.documents.forEach { doc ->
                val obj = JSONObject()
                obj.put("id", doc.id)
                doc.data?.forEach { (k, v) -> obj.put(k, v?.toString() ?: "") }
                arr.put(obj)
            }
            root.put(col, arr)
        }
        root.toString(2)
    }

    suspend fun deleteAllUserData(): Result<Unit> = runCatchingFs(OperationType.DELETE, "users/all") {
        val uid = requireUserId()
        val collections = listOf(
            "goals", "milestones", "tasks", "subjects", "chapters", "exams",
            "habits", "routines", "sessions", "notes", "calendarEvents",
            "xpTransactions", "userBadges", "aiConversations"
        )
        collections.forEach { col ->
            val snap = userDoc(uid).collection(col).get().await()
            snap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }
        userDoc(uid).delete().await()
    }

    private suspend fun runCatchingFs(
        op: OperationType,
        path: String,
        block: suspend () -> Unit
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    private suspend fun runCatchingFsId(
        op: OperationType,
        path: String,
        block: suspend () -> String
    ): Result<String> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
