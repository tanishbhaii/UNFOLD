package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.configureAppCheck
import com.example.auth.signOutUser
import com.example.data.firebase.UnfoldRepository
import com.example.data.model.ReminderMode
import com.example.data.model.WorkspaceMode
import com.example.reminders.ReminderScheduler
import com.example.ui.components.AdaptiveSideRail
import com.example.ui.components.LifeCapturePreviewSheet
import com.example.ui.components.LiquidGlassNavBar
import com.example.ui.components.MainDestination
import com.example.ui.components.MilestoneCelebrationOverlay
import com.example.ui.components.QuickAddSheet
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.AiCopilotScreen
import com.example.ui.screens.AnalyticsWrappedScreen
import com.example.ui.screens.AttentionDigestScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HabitsRoutinesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.NotesJournalScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.SecondaryRoute
import com.example.ui.screens.SettingsIntegrationsScreen
import com.example.ui.screens.StudyModeScreen
import com.example.ui.theme.UnfoldTheme
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.AttentionViewModel
import com.example.viewmodel.CaptureUiState
import com.example.viewmodel.FocusViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Must run before setContent or any ViewModel initializes Firebase AI Logic / Firestore.
        configureAppCheck(this, intent)
        ReminderScheduler.ensureChannels(this)

        setContent {
            UnfoldRootApp()
        }
    }
}

@Composable
private fun UnfoldRootApp() {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        UnfoldTheme(themeMode = "DARK") {
            AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
        }
    } else {
        key(user.uid) {
            AuthenticatedUnfoldApp(
                uid = user.uid,
                userDisplayName = user.displayName ?: "Student",
                userEmail = user.email.orEmpty(),
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedUnfoldApp(
    uid: String,
    userDisplayName: String,
    userEmail: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val appViewModel: AppViewModel = viewModel(
        key = "app_$uid",
        factory = viewModelFactory {
            initializer {
                AppViewModel(
                    appContext = appContext,
                    repo = UnfoldRepository(appContext),
                    initialDisplayName = userDisplayName
                )
            }
        }
    )
    val focusViewModel: FocusViewModel = viewModel(
        key = "focus_$uid",
        factory = viewModelFactory {
            initializer { FocusViewModel(appContext) }
        }
    )
    val attentionViewModel: AttentionViewModel = viewModel(
        key = "attention_$uid",
        factory = viewModelFactory {
            initializer { AttentionViewModel(appContext) }
        }
    )

    val profile by appViewModel.profile.collectAsStateWithLifecycle()
    val goals by appViewModel.goals.collectAsStateWithLifecycle()
    val milestones by appViewModel.milestones.collectAsStateWithLifecycle()
    val tasks by appViewModel.tasks.collectAsStateWithLifecycle()
    val subjects by appViewModel.subjects.collectAsStateWithLifecycle()
    val chapters by appViewModel.chapters.collectAsStateWithLifecycle()
    val exams by appViewModel.exams.collectAsStateWithLifecycle()
    val habits by appViewModel.habits.collectAsStateWithLifecycle()
    val routines by appViewModel.routines.collectAsStateWithLifecycle()
    val sessions by appViewModel.sessions.collectAsStateWithLifecycle()
    val notes by appViewModel.notes.collectAsStateWithLifecycle()
    val events by appViewModel.calendarEvents.collectAsStateWithLifecycle()
    val xpTransactions by appViewModel.xpTransactions.collectAsStateWithLifecycle()
    val aiMessages by appViewModel.aiMessages.collectAsStateWithLifecycle()

    val selectedHorizon by appViewModel.selectedHorizon.collectAsStateWithLifecycle()
    val horizonSnapshot by appViewModel.horizonSnapshot.collectAsStateWithLifecycle()
    val badgeStates by appViewModel.badgeStates.collectAsStateWithLifecycle()
    val captureState by appViewModel.captureState.collectAsStateWithLifecycle()
    val copilotState by appViewModel.copilotState.collectAsStateWithLifecycle()
    val weeklyReviewState by appViewModel.weeklyReviewState.collectAsStateWithLifecycle()
    val toastMessage by appViewModel.toastMessage.collectAsStateWithLifecycle()
    val celebration by appViewModel.celebration.collectAsStateWithLifecycle()
    val recoverySuggestions by appViewModel.recoverySuggestions.collectAsStateWithLifecycle()
    val exportedJson by appViewModel.exportedJson.collectAsStateWithLifecycle()

    val focusState by focusViewModel.state.collectAsStateWithLifecycle()

    val accessGranted by attentionViewModel.accessGranted.collectAsStateWithLifecycle()
    val previewOptIn by attentionViewModel.previewOptIn.collectAsStateWithLifecycle()
    val storeDigest by attentionViewModel.storeDigest.collectAsStateWithLifecycle()
    val cooldownMin by attentionViewModel.cooldownMin.collectAsStateWithLifecycle()
    val attentionRules by attentionViewModel.rules.collectAsStateWithLifecycle()
    val attentionEntries by attentionViewModel.entries.collectAsStateWithLifecycle()
    val attentionNudges by attentionViewModel.nudges.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainDestination.HOME) }
    var activeSecondary by remember { mutableStateOf<SecondaryRoute?>(null) }
    var showQuickAdd by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            scope.launch { snackbarHostState.showSnackbar("Notifications disabled — reminders saved without alerts.") }
        }
    }

    val ensureNotifPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            appViewModel.clearToast()
        }
    }

    LaunchedEffect(exportedJson) {
        exportedJson?.let { json ->
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_SUBJECT, "UNFOLD - Life Progress Export")
                putExtra(Intent.EXTRA_TEXT, json)
            }
            context.startActivity(Intent.createChooser(share, "Export UNFOLD Data"))
            appViewModel.clearExportedJson()
        }
    }

    val performSignOut: () -> Unit = {
        focusViewModel.stopTimer()
        signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
    }

    UnfoldTheme(
        themeMode = profile?.themeMode ?: "DARK",
        accentPresetName = profile?.accentPreset ?: "INDIGO_CYAN"
    ) {
        if (profile != null && profile?.onboardingCompleted == false) {
            OnboardingScreen(
                initialName = profile?.displayName ?: userDisplayName,
                onFinish = { updates -> appViewModel.updateProfileFields(updates) }
            )
            return@UnfoldTheme
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val isExpanded = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    AdaptiveSideRail(
                        current = currentTab,
                        onSelect = { dest ->
                            activeSecondary = null
                            currentTab = dest
                        },
                        onQuickAdd = { showQuickAdd = true }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    val secondary = activeSecondary
                    if (secondary != null) {
                        when (secondary) {
                            SecondaryRoute.STUDY -> StudyModeScreen(
                                subjects = subjects,
                                chapters = chapters,
                                exams = exams,
                                onSaveSubject = appViewModel::saveSubject,
                                onSaveChapter = appViewModel::saveChapter,
                                onLogRevision = appViewModel::logChapterRevision,
                                onSaveExam = appViewModel::saveExam,
                                onLogStudySession = appViewModel::logSession,
                                onBack = { activeSecondary = null }
                            )
                            SecondaryRoute.COPILOT -> AiCopilotScreen(
                                messages = aiMessages,
                                streamState = copilotState,
                                aiContextAllowed = profile?.aiContextAllowed ?: true,
                                onSendMessage = appViewModel::sendCopilotMessage,
                                onClearHistory = appViewModel::clearCopilotHistory,
                                onBack = { activeSecondary = null }
                            )
                            SecondaryRoute.HABITS -> HabitsRoutinesScreen(
                                habits = habits,
                                routines = routines,
                                onSaveHabit = appViewModel::saveHabit,
                                onToggleHabitToday = appViewModel::toggleHabitToday,
                                onSaveRoutine = appViewModel::saveRoutine,
                                onCompleteRoutine = appViewModel::completeRoutine,
                                onBack = { activeSecondary = null }
                            )
                            SecondaryRoute.NOTES -> NotesJournalScreen(
                                notes = notes,
                                onSaveNote = appViewModel::saveNote,
                                onDeleteNote = appViewModel::deleteNote,
                                onBack = { activeSecondary = null }
                            )
                            SecondaryRoute.ACHIEVEMENTS -> AchievementsScreen(
                                profile = profile,
                                badgeStates = badgeStates,
                                xpTransactions = xpTransactions,
                                onBack = { activeSecondary = null }
                            )
                            SecondaryRoute.ANALYTICS -> AnalyticsWrappedScreen(
                                tasks = tasks,
                                goals = goals,
                                milestones = milestones,
                                chapters = chapters,
                                habits = habits,
                                sessions = sessions,
                                notes = notes,
                                weeklyReviewState = weeklyReviewState,
                                onGenerateWeeklyReview = appViewModel::generateWeeklyReview,
                                onBack = { activeSecondary = null }
                            )
                            SecondaryRoute.ATTENTION -> AttentionDigestScreen(
                                accessGranted = accessGranted,
                                previewOptIn = previewOptIn,
                                storeDigest = storeDigest,
                                cooldownMin = cooldownMin,
                                rules = attentionRules,
                                entries = attentionEntries,
                                nudges = attentionNudges,
                                onRefreshAccess = attentionViewModel::refreshAccessState,
                                onSetPreviewOptIn = attentionViewModel::setPreviewOptIn,
                                onSetStoreDigest = attentionViewModel::setStoreDigest,
                                onSetCooldown = attentionViewModel::setCooldown,
                                onTogglePackage = attentionViewModel::togglePackageRule,
                                onClearDigest = attentionViewModel::clearAllDigest,
                                onBack = { activeSecondary = null }
                            )
                            SecondaryRoute.SETTINGS -> SettingsIntegrationsScreen(
                                profile = profile,
                                userEmail = userEmail,
                                onUpdateProfile = appViewModel::updateProfileFields,
                                onExportJson = appViewModel::exportData,
                                onDeleteAccountData = {
                                    appViewModel.deleteAccountData(onComplete = performSignOut)
                                },
                                onSignOut = performSignOut,
                                onBack = { activeSecondary = null }
                            )
                        }
                    } else {
                        when (currentTab) {
                            MainDestination.HOME -> HomeScreen(
                                profile = profile,
                                snapshot = horizonSnapshot,
                                selectedHorizon = selectedHorizon,
                                onSelectHorizon = appViewModel::selectHorizon,
                                captureState = captureState,
                                onCaptureSubmit = appViewModel::analyzeLifeCapture,
                                onOpenCapturePreview = {},
                                onNotice = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                onSetWorkspace = appViewModel::setWorkspaceMode,
                                tasks = tasks,
                                goals = goals,
                                milestones = milestones,
                                habits = habits,
                                exams = exams,
                                sessions = sessions,
                                onToggleTask = appViewModel::toggleTask,
                                onToggleHabit = appViewModel::toggleHabitToday,
                                onOpenCopilot = { activeSecondary = SecondaryRoute.COPILOT },
                                onOpenFocus = { currentTab = MainDestination.FOCUS },
                                onOpenGoals = { currentTab = MainDestination.GOALS },
                                onOpenStudy = { activeSecondary = SecondaryRoute.STUDY },
                                onOpenPlanner = { currentTab = MainDestination.PLANNER }
                            )
                            MainDestination.PLANNER -> PlannerScreen(
                                tasks = tasks,
                                events = events,
                                recoverySuggestions = recoverySuggestions,
                                onToggleTask = appViewModel::toggleTask,
                                onDeleteTask = appViewModel::deleteTask,
                                onSaveEvent = appViewModel::saveCalendarEvent,
                                onTriggerRecovery = appViewModel::computeSmartRecovery,
                                onApplyRecovery = appViewModel::applyRecoverySuggestions,
                                onQuickAdd = { showQuickAdd = true }
                            )
                            MainDestination.GOALS -> GoalsScreen(
                                goals = goals,
                                milestones = milestones,
                                tasks = tasks,
                                onSaveGoal = appViewModel::saveGoal,
                                onCompleteGoal = appViewModel::completeGoal,
                                onSaveMilestone = appViewModel::saveMilestone,
                                onToggleMilestone = appViewModel::toggleMilestone,
                                onAiBreakdown = appViewModel::requestGoalBreakdown,
                                onOpenAchievements = { activeSecondary = SecondaryRoute.ACHIEVEMENTS }
                            )
                            MainDestination.FOCUS -> FocusScreen(
                                focusState = focusState,
                                tasks = tasks,
                                subjects = subjects,
                                sessions = sessions,
                                onSetMode = focusViewModel::setMode,
                                onSetTargetMinutes = focusViewModel::setTargetMinutes,
                                onLinkContext = focusViewModel::linkContext,
                                onStartPause = focusViewModel::startOrPause,
                                onResetAndSave = { shouldSave ->
                                    val mins = focusViewModel.reset()
                                    if (shouldSave && mins > 0) {
                                        appViewModel.logSession(
                                            mode = focusState.mode,
                                            title = focusState.linkedTaskTitle.ifBlank { focusState.mode.label },
                                            durationMinutes = mins,
                                            taskId = focusState.linkedTaskId,
                                            subjectId = focusState.linkedSubjectId
                                        )
                                    }
                                },
                                onToggleAmbient = focusViewModel::toggleAmbient,
                                onSetAmbientKind = focusViewModel::setAmbientKind
                            )
                            MainDestination.MORE -> MoreScreen(
                                onOpenRoute = { route -> activeSecondary = route }
                            )
                        }
                    }

                    // Floating Quick Add FAB on phones above the Liquid Glass bar
                    if (!isExpanded && activeSecondary != SecondaryRoute.COPILOT) {
                        FloatingActionButton(
                            onClick = { showQuickAdd = true },
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .navigationBarsPadding()
                                .padding(end = 18.dp, bottom = 92.dp)
                                .testTag("fab_quick_add")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Quick Add")
                        }
                    }

                    if (!isExpanded && activeSecondary != SecondaryRoute.COPILOT) {
                        LiquidGlassNavBar(
                            current = currentTab,
                            onSelect = { dest ->
                                activeSecondary = null
                                currentTab = dest
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = if (isExpanded) 18.dp else 94.dp, start = 16.dp, end = 16.dp)
                    )
                }
            }

            // Life Capture Preview Sheet (always surfaced whenever AI preview is ready)
            val preview = (captureState as? CaptureUiState.PreviewReady)?.preview
            if (preview != null) {
                LifeCapturePreviewSheet(
                    preview = preview,
                    onUpdateItem = appViewModel::updateProposalItem,
                    onRemoveItem = appViewModel::removeProposalItem,
                    onApproveSingle = { id ->
                        ensureNotifPermission()
                        appViewModel.approveCaptureItems(onlySelected = false, singleItemId = id)
                    },
                    onApproveSelected = {
                        ensureNotifPermission()
                        appViewModel.approveCaptureItems(onlySelected = true)
                    },
                    onApproveAll = {
                        ensureNotifPermission()
                        appViewModel.approveCaptureItems(onlySelected = false)
                    },
                    onDismiss = appViewModel::dismissCapturePreview
                )
            }

            if (showQuickAdd) {
                QuickAddSheet(
                    defaultArea = WorkspaceMode.safeValueOf(profile?.workspaceMode),
                    defaultReminderMode = ReminderMode.safeValueOf(profile?.defaultReminderMode),
                    goals = goals,
                    onDismiss = { showQuickAdd = false },
                    onCreateTask = { task ->
                        if (ReminderMode.safeValueOf(task.reminderMode) != ReminderMode.NONE) {
                            ensureNotifPermission()
                        }
                        appViewModel.addOrUpdateTask(task)
                    },
                    onCreateGoal = appViewModel::saveGoal,
                    onCreateNote = appViewModel::saveNote
                )
            }

            MilestoneCelebrationOverlay(
                event = celebration,
                reducedMotion = profile?.reducedMotion ?: false,
                onDismiss = appViewModel::dismissCelebration
            )
        }
    }
}
