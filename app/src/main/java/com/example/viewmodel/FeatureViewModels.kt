package com.example.viewmodel

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.attention.AttentionPrefs
import com.example.data.local.AttentionRuleEntity
import com.example.data.local.DigestEntryEntity
import com.example.data.local.NudgeLogEntity
import com.example.data.local.UnfoldLocalDb
import com.example.data.model.SessionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

data class FocusUiState(
    val mode: SessionMode = SessionMode.POMODORO,
    val running: Boolean = false,
    val elapsedSeconds: Int = 0,
    val targetMinutes: Int = 25,
    val linkedTaskId: String = "",
    val linkedTaskTitle: String = "",
    val linkedSubjectId: String = "",
    val ambientEnabled: Boolean = false,
    val ambientKind: String = "Soft Rain",
    val breakDue: Boolean = false
)

class FocusViewModel(private val appContext: Context) : ViewModel() {
    private val _state = MutableStateFlow(FocusUiState())
    val state: StateFlow<FocusUiState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var ambientJob: Job? = null

    fun setMode(mode: SessionMode) {
        stopTimer()
        _state.update {
            it.copy(
                mode = mode,
                elapsedSeconds = 0,
                targetMinutes = if (mode == SessionMode.POMODORO) 25 else if (mode == SessionMode.COUNTDOWN) 45 else 0,
                breakDue = false
            )
        }
    }

    fun setTargetMinutes(min: Int) {
        _state.update { it.copy(targetMinutes = min.coerceIn(5, 180)) }
    }

    fun linkContext(taskId: String, taskTitle: String, subjectId: String) {
        _state.update { it.copy(linkedTaskId = taskId, linkedTaskTitle = taskTitle, linkedSubjectId = subjectId) }
        if (state.value.running) {
            AttentionPrefs.prefs(appContext).edit()
                .putString(AttentionPrefs.KEY_ACTIVE_FOCUS_TITLE, taskTitle)
                .apply()
        }
    }

    fun startOrPause() {
        if (_state.value.running) {
            stopTimer()
            return
        }
        val title = _state.value.linkedTaskTitle.ifBlank { _state.value.mode.label }
        AttentionPrefs.prefs(appContext).edit()
            .putString(AttentionPrefs.KEY_ACTIVE_FOCUS_TITLE, title)
            .apply()
        _state.update { it.copy(running = true, breakDue = false) }
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                _state.update { current ->
                    val next = current.elapsedSeconds + 1
                    val targetSec = current.targetMinutes * 60
                    if (current.mode != SessionMode.STOPWATCH && targetSec > 0 && next >= targetSec) {
                        current.copy(elapsedSeconds = targetSec, running = false, breakDue = true)
                    } else {
                        current.copy(elapsedSeconds = next)
                    }
                }
                if (!_state.value.running) {
                    AttentionPrefs.prefs(appContext).edit()
                        .putString(AttentionPrefs.KEY_ACTIVE_FOCUS_TITLE, "")
                        .apply()
                    stopAmbient()
                    break
                }
            }
        }
    }

    fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        _state.update { it.copy(running = false) }
        AttentionPrefs.prefs(appContext).edit()
            .putString(AttentionPrefs.KEY_ACTIVE_FOCUS_TITLE, "")
            .apply()
    }

    fun reset(): Int {
        val elapsedMin = (_state.value.elapsedSeconds / 60).coerceAtLeast(if (_state.value.elapsedSeconds >= 30) 1 else 0)
        stopTimer()
        stopAmbient()
        _state.update { it.copy(elapsedSeconds = 0, breakDue = false) }
        return elapsedMin
    }

    fun setAmbientKind(kind: String) {
        _state.update { it.copy(ambientKind = kind) }
        if (_state.value.ambientEnabled) {
            stopAmbient()
            startAmbient()
        }
    }

    fun toggleAmbient() {
        if (_state.value.ambientEnabled) {
            stopAmbient()
            _state.update { it.copy(ambientEnabled = false) }
        } else {
            _state.update { it.copy(ambientEnabled = true) }
            startAmbient()
        }
    }

    private fun startAmbient() {
        val kind = _state.value.ambientKind
        ambientJob = viewModelScope.launch(Dispatchers.IO) {
            val sampleRate = 22050
            val bufSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufSize)
                    .build()
            } catch (_: Exception) {
                return@launch
            }
            val buffer = ShortArray(bufSize / 2)
            var last = 0f
            var phase = 0.0
            try {
                track.play()
                while (isActive) {
                    for (i in buffer.indices) {
                        val sample = when (kind) {
                            "Soft Rain" -> {
                                val white = (Random.nextFloat() * 2f - 1f)
                                last = (last + 0.05f * white) / 1.05f
                                last * 0.45f
                            }
                            else -> {
                                // Gentle warm brown hum for deep study
                                phase += 2.0 * Math.PI * 174.0 / sampleRate
                                (sin(phase) * 0.08 + sin(phase * 1.5) * 0.04).toFloat()
                            }
                        }
                        buffer[i] = (sample.coerceIn(-0.6f, 0.6f) * Short.MAX_VALUE).toInt().toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {}
            }
        }
    }

    private fun stopAmbient() {
        ambientJob?.cancel()
        ambientJob = null
    }

    override fun onCleared() {
        stopTimer()
        stopAmbient()
        super.onCleared()
    }
}

class AttentionViewModel(private val appContext: Context) : ViewModel() {
    private val dao = UnfoldLocalDb.getInstance(appContext).digestDao()
    private val prefs = AttentionPrefs.prefs(appContext)

    val entries: StateFlow<List<DigestEntryEntity>> = dao.observeEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val rules: StateFlow<List<AttentionRuleEntity>> = dao.observeRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val nudges: StateFlow<List<NudgeLogEntity>> = dao.observeNudges()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _accessGranted = MutableStateFlow(AttentionPrefs.isNotificationAccessGranted(appContext))
    val accessGranted: StateFlow<Boolean> = _accessGranted.asStateFlow()

    private val _previewOptIn = MutableStateFlow(prefs.getBoolean(AttentionPrefs.KEY_PREVIEW_OPT_IN, false))
    val previewOptIn: StateFlow<Boolean> = _previewOptIn.asStateFlow()

    private val _storeDigest = MutableStateFlow(prefs.getBoolean(AttentionPrefs.KEY_SUMMARY_STORE, true))
    val storeDigest: StateFlow<Boolean> = _storeDigest.asStateFlow()

    private val _cooldownMin = MutableStateFlow(prefs.getInt(AttentionPrefs.KEY_COOLDOWN_MIN, 20))
    val cooldownMin: StateFlow<Int> = _cooldownMin.asStateFlow()

    fun refreshAccessState() {
        _accessGranted.value = AttentionPrefs.isNotificationAccessGranted(appContext)
    }

    fun setPreviewOptIn(enabled: Boolean) {
        prefs.edit().putBoolean(AttentionPrefs.KEY_PREVIEW_OPT_IN, enabled).apply()
        _previewOptIn.value = enabled
    }

    fun setStoreDigest(enabled: Boolean) {
        prefs.edit().putBoolean(AttentionPrefs.KEY_SUMMARY_STORE, enabled).apply()
        _storeDigest.value = enabled
    }

    fun setCooldown(min: Int) {
        val safe = min.coerceIn(5, 180)
        prefs.edit().putInt(AttentionPrefs.KEY_COOLDOWN_MIN, safe).apply()
        _cooldownMin.value = safe
    }

    fun togglePackageRule(pkg: String, label: String, monitored: Boolean) {
        viewModelScope.launch {
            dao.upsertRule(AttentionRuleEntity(pkg, label, monitored = monitored, focusOnlyNudge = true))
        }
    }

    fun clearAllDigest() {
        viewModelScope.launch {
            dao.clearAllEntries()
            dao.clearNudges()
        }
    }
}
