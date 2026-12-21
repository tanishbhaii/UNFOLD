package com.example.data.firebase

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.CaptureEntityType
import com.example.data.model.CaptureProposalItem
import com.example.data.model.Chapter
import com.example.data.model.Goal
import com.example.data.model.LifeCapturePreview
import com.example.data.model.PriorityLevel
import com.example.data.model.ReminderMode
import com.example.data.model.Subject
import com.example.data.model.TaskItem
import com.example.data.model.WorkspaceMode
import com.example.domain.DateKeys
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "GeminiAiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class GeminiAiRepository {

    private val captureSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string("Short friendly summary of what was understood from the student's input."),
            "detectedLanguage" to Schema.string("Detected language such as English, Hindi, or Hinglish."),
            "clarificationQuestions" to Schema.array(
                items = Schema.string(),
                description = "Questions for details that cannot be reliably inferred (like unclear deadlines)."
            ),
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string("Concise actionable title."),
                        "entityType" to Schema.enumeration(
                            listOf(
                                "GOAL", "MILESTONE", "TASK", "SUBTASK", "HABIT", "ROUTINE",
                                "STUDY_SESSION", "REMINDER", "CALENDAR_EVENT", "NOTE",
                                "REFLECTION", "FUTURE_IDEA", "PROGRESS_UPDATE"
                            ),
                            "Exact ecosystem entity type."
                        ),
                        "description" to Schema.string("Helpful short description or reflection text."),
                        "area" to Schema.enumeration(listOf("STUDY", "LIFE"), "Workspace area."),
                        "priority" to Schema.enumeration(listOf("HIGH", "MEDIUM", "LOW"), "Priority."),
                        "suggestedDate" to Schema.string("ISO date YYYY-MM-DD ONLY if clearly inferred; empty string otherwise."),
                        "suggestedTime" to Schema.string("24h HH:mm ONLY if clearly mentioned; empty string otherwise."),
                        "estimatedDurationMinutes" to Schema.integer("Estimated duration in minutes (0 if not applicable)."),
                        "isDateUnclear" to Schema.boolean("True when no reliable date could be inferred for a time-sensitive item."),
                        "parentGoalOrSubject" to Schema.string("Matching existing or new goal/subject name if relevant."),
                        "suggestedMilestone" to Schema.string("Suggested milestone title if relevant."),
                        "recurrence" to Schema.enumeration(listOf("NONE", "DAILY", "WEEKLY"), "Recurrence pattern."),
                        "reminderMode" to Schema.enumeration(
                            listOf("SOUND", "SOUND_VIBRATE", "NORMAL", "SILENT", "NONE"),
                            "Recommended gentle reminder mode."
                        ),
                        "matchedExistingId" to Schema.string("ID of existing goal/chapter/task/milestone if this is a PROGRESS_UPDATE."),
                        "matchedExistingType" to Schema.string("GOAL, CHAPTER, TASK, or MILESTONE if PROGRESS_UPDATE."),
                        "clarificationQuestion" to Schema.string("Specific question for this item if something essential is missing.")
                    ),
                    optionalProperties = listOf(
                        "description", "suggestedDate", "suggestedTime", "parentGoalOrSubject",
                        "suggestedMilestone", "matchedExistingId", "matchedExistingType", "clarificationQuestion"
                    )
                ),
                description = "Separated structured items extracted from the raw input."
            )
        ),
        optionalProperties = listOf("clarificationQuestions")
    )

    private val goalBreakdownSchema = Schema.obj(
        properties = mapOf(
            "roadmapSummary" to Schema.string("Practical roadmap overview."),
            "milestones" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string("Milestone title."),
                        "description" to Schema.string("Clear completion criteria."),
                        "weight" to Schema.integer("Importance weight 1-5."),
                        "targetDate" to Schema.string("Optional ISO YYYY-MM-DD or empty.")
                    ),
                    optionalProperties = listOf("targetDate")
                )
            ),
            "dailyTasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string("Actionable task title."),
                        "durationMinutes" to Schema.integer("Estimated minutes."),
                        "priority" to Schema.enumeration(listOf("HIGH", "MEDIUM", "LOW")),
                        "milestoneTitle" to Schema.string("Which milestone above it belongs to.")
                    )
                )
            )
        )
    )

    private fun captureSystemPrompt(): String = """
        You are the AI Planning Engine inside UNFOLD - Life Progress, a calm, supportive student ecosystem.
        Understand completely unstructured thoughts in English, Hindi, or Hinglish naturally.
        Rules:
        1. Separate one messy paragraph into distinct structured items across GOAL, MILESTONE, TASK, SUBTASK, HABIT, ROUTINE, STUDY_SESSION, REMINDER, CALENDAR_EVENT, NOTE, REFLECTION, FUTURE_IDEA, or PROGRESS_UPDATE.
        2. NEVER invent dates or deadlines if unclear—leave suggestedDate empty and set isDateUnclear = true, and add a brief clarification question.
        3. If the student says they completed or progressed on something matching an existing Goal, Chapter, Task, or Milestone from the provided context, emit a PROGRESS_UPDATE with matchedExistingId and matchedExistingType so the student can CONFIRM it before any status changes.
        4. Never shame the student. Use respectful, practical, encouraging wording.
        5. Keep durations realistic and modest. Today's date is ${DateKeys.today()}.
    """.trimIndent()

    private fun copilotSystemPrompt(): String = """
        You are UNFOLD Copilot, a calm, honest, supportive personal progress assistant for students.
        You understand English, Hindi, and Hinglish seamlessly without asking the user to switch languages.
        Strict honesty rules:
        - Distinguish recorded facts from estimates or suggestions.
        - NEVER invent completed tasks, fake statistics, or claim you modified the database directly.
        - Be warm, concise, practical, and non-judgmental. Never shame missed days or streaks.
        - Do not give medical diagnoses.
        Today's date is ${DateKeys.today()}.
    """.trimIndent()

    private val primaryCaptureModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, captureSchema, captureSystemPrompt()) }
    private val fallbackCaptureModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, captureSchema, captureSystemPrompt()) }

    private val primaryBreakdownModel by lazy { createJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, goalBreakdownSchema, captureSystemPrompt()) }
    private val fallbackBreakdownModel by lazy { createJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, goalBreakdownSchema, captureSystemPrompt()) }

    private val primaryChatModel by lazy { createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, copilotSystemPrompt()) }
    private val fallbackChatModel by lazy { createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, copilotSystemPrompt()) }

    private fun createJsonModel(
        name: String,
        level: ThinkingLevel,
        schema: Schema,
        systemText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = name,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = 8192
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
        systemInstruction = content { text(systemText) }
    )

    private fun createTextModel(
        name: String,
        level: ThinkingLevel,
        systemText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = name,
        generationConfig = generationConfig {
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
        systemInstruction = content { text(systemText) }
    )

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzeLifeCapture(
        rawInput: String,
        attachmentBitmap: Bitmap?,
        contextAllowed: Boolean,
        goals: List<Goal>,
        subjects: List<Subject>,
        chapters: List<Chapter>,
        tasks: List<TaskItem>,
        defaultReminderMode: ReminderMode
    ): LifeCapturePreview {
        val contextSummary = if (contextAllowed) {
            buildString {
                appendLine("EXISTING AUTHORIZED CONTEXT (for linking and PROGRESS_UPDATE matching):")
                if (goals.isNotEmpty()) {
                    appendLine("Goals:")
                    goals.take(15).forEach { appendLine("- id=${it.id} | title=${it.title} | area=${it.area} | status=${it.status}") }
                }
                if (subjects.isNotEmpty()) {
                    appendLine("Subjects:")
                    subjects.take(15).forEach { appendLine("- id=${it.id} | name=${it.name}") }
                }
                if (chapters.isNotEmpty()) {
                    appendLine("Chapters:")
                    chapters.take(25).forEach { appendLine("- id=${it.id} | subjectId=${it.subjectId} | title=${it.title} | status=${it.status}") }
                }
                if (tasks.isNotEmpty()) {
                    appendLine("Open Tasks:")
                    tasks.filter { !it.completed }.take(15).forEach { appendLine("- id=${it.id} | title=${it.title} | due=${it.dueDate}") }
                }
            }
        } else {
            "User disabled AI context access. Do NOT assume any existing records."
        }

        val promptContent: Content = content {
            text(contextSummary)
            if (attachmentBitmap != null) {
                image(attachmentBitmap)
                text("Also extract relevant plans, chapters, dates, or timetable items visible in the attached image.")
            }
            text("STUDENT RAW INPUT:\n${rawInput.ifBlank { "Please organize the items from the attached image." }}")
        }

        val jsonText = runWithFallback(primaryCaptureModel, fallbackCaptureModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        if (jsonText.isBlank()) throw IllegalStateException("AI returned an empty response. Please try again.")
        val json = JSONObject(jsonText)
        val summary = json.optString("summary", "Here is how I organized your input.")
        val lang = json.optString("detectedLanguage", "Auto")
        val questionsArr = json.optJSONArray("clarificationQuestions")
        val questions = buildList {
            if (questionsArr != null) {
                for (i in 0 until questionsArr.length()) {
                    val q = questionsArr.optString(i).trim()
                    if (q.isNotEmpty()) add(q)
                }
            }
        }

        val itemsArr = json.optJSONArray("items")
        val items = buildList {
            if (itemsArr != null) {
                for (i in 0 until itemsArr.length()) {
                    val obj = itemsArr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    if (title.isEmpty()) continue
                    val entityType = CaptureEntityType.safeValueOf(obj.optString("entityType", "TASK"))
                    val estDur = obj.optInt("estimatedDurationMinutes", 30)
                        .let { if (it <= 0 && entityType in listOf(CaptureEntityType.TASK, CaptureEntityType.STUDY_SESSION, CaptureEntityType.CALENDAR_EVENT)) 30 else it }
                    val suggestedRem = obj.optString("reminderMode", defaultReminderMode.name)
                    add(
                        CaptureProposalItem(
                            id = UUID.randomUUID().toString(),
                            title = title,
                            entityType = entityType,
                            description = obj.optString("description", ""),
                            area = WorkspaceMode.safeValueOf(obj.optString("area", "STUDY")),
                            priority = PriorityLevel.safeValueOf(obj.optString("priority", "MEDIUM")),
                            suggestedDate = obj.optString("suggestedDate", ""),
                            suggestedTime = obj.optString("suggestedTime", ""),
                            estimatedDurationMinutes = estDur,
                            isDurationEstimated = true,
                            isDateUnclear = obj.optBoolean("isDateUnclear", false),
                            parentGoalOrSubject = obj.optString("parentGoalOrSubject", ""),
                            suggestedMilestone = obj.optString("suggestedMilestone", ""),
                            reminderMode = ReminderMode.safeValueOf(suggestedRem),
                            recurrence = obj.optString("recurrence", "NONE"),
                            matchedExistingId = obj.optString("matchedExistingId", ""),
                            matchedExistingType = obj.optString("matchedExistingType", ""),
                            clarificationQuestion = obj.optString("clarificationQuestion", "")
                        )
                    )
                }
            }
        }

        return LifeCapturePreview(
            rawInput = rawInput,
            summary = summary,
            detectedLanguage = lang,
            items = items,
            clarificationQuestions = questions
        )
    }

    suspend fun breakdownGoal(goalTitle: String, goalDescription: String, targetDate: String): Triple<String, List<CaptureProposalItem>, List<CaptureProposalItem>> {
        val prompt = """
            Create a realistic, healthy roadmap for this student goal:
            Goal: $goalTitle
            Details: $goalDescription
            Target date: ${targetDate.ifBlank { "Not specified (do not invent deadlines)" }}
            Provide 3-5 meaningful milestones and 4-8 practical tasks linked to those milestones.
        """.trimIndent()

        val jsonText = runWithFallback(primaryBreakdownModel, fallbackBreakdownModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
            buf.toString()
        }
        val json = JSONObject(jsonText)
        val summary = json.optString("roadmapSummary", "Suggested roadmap for $goalTitle")
        val msArr = json.optJSONArray("milestones")
        val milestones = buildList {
            if (msArr != null) {
                for (i in 0 until msArr.length()) {
                    val obj = msArr.optJSONObject(i) ?: continue
                    add(
                        CaptureProposalItem(
                            id = UUID.randomUUID().toString(),
                            title = obj.optString("title"),
                            entityType = CaptureEntityType.MILESTONE,
                            description = obj.optString("description"),
                            suggestedDate = obj.optString("targetDate", ""),
                            parentGoalOrSubject = goalTitle
                        )
                    )
                }
            }
        }
        val tArr = json.optJSONArray("dailyTasks")
        val tasks = buildList {
            if (tArr != null) {
                for (i in 0 until tArr.length()) {
                    val obj = tArr.optJSONObject(i) ?: continue
                    add(
                        CaptureProposalItem(
                            id = UUID.randomUUID().toString(),
                            title = obj.optString("title"),
                            entityType = CaptureEntityType.TASK,
                            priority = PriorityLevel.safeValueOf(obj.optString("priority")),
                            estimatedDurationMinutes = obj.optInt("durationMinutes", 30).coerceIn(10, 180),
                            parentGoalOrSubject = goalTitle,
                            suggestedMilestone = obj.optString("milestoneTitle", "")
                        )
                    )
                }
            }
        }
        return Triple(summary, milestones, tasks)
    }

    suspend fun streamCopilotReply(
        history: List<Pair<String, String>>,
        userMessage: String,
        contextSnapshot: String,
        onDelta: (String) -> Unit
    ): String {
        val chatHistory = history.takeLast(10).map { (role, text) ->
            content(if (role == "USER") "user" else "model") { text(text) }
        }
        val messageWithContext = if (contextSnapshot.isNotBlank()) {
            "[USER RECORDED CONTEXT — do not invent items outside this]:\n$contextSnapshot\n\n[USER MESSAGE]:\n$userMessage"
        } else userMessage

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val buf = StringBuilder()
            chat.sendMessageStream(messageWithContext).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    onDelta(buf.toString())
                }
            }
            buf.toString()
        }
    }

    suspend fun generateWeeklyReview(contextSnapshot: String, onDelta: (String) -> Unit): String {
        val prompt = """
            Generate a concise, honest, supportive Weekly Progress Review strictly from the recorded activity below.
            Include: 1. Major achievements, 2. Completed milestones, 3. Study progress, 4. Habits & consistency, 5. Unfinished priorities, 6. Practical gentle improvements for next week.
            Do NOT fabricate missing achievements. If a section has no data yet, state that gently.
            
            RECORDED DATA:
            $contextSnapshot
        """.trimIndent()
        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    onDelta(buf.toString())
                }
            }
            buf.toString()
        }
    }
}
