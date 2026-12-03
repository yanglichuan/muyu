package com.muyu.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.muyu.app.audio.KnockPlayer
import com.muyu.app.data.MuyuRepository
import com.muyu.app.domain.model.AchievementUnlock
import com.muyu.app.domain.model.MuyuLogic
import com.muyu.app.domain.model.MuyuState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.abs

data class PracticeUi(
    val running: Boolean = false,
    val status: String = "选一个板式就开始。",
    val count: String = "",
    val judge: String = "",
    val beat: Int = 0,
    val ring: Float = 0f,
    val result: String? = null,
    val bpm: Int = 0
)

data class KnockFeedback(
    val text: String,
    val crit: Boolean,
    val bell: Boolean,
    val manual: Boolean
)

private class PracticeSession(
    val intervalNs: Long,
    val lead: Long,
    val start: Long,
    val judged: Array<String?> = arrayOfNulls(16),
    var perfect: Int = 0,
    var good: Int = 0,
    var miss: Int = 0,
    var soundCursor: Int = -1,
    var finished: Boolean = false
)

class MuyuViewModel(
    private val repository: MuyuRepository,
    private val player: KnockPlayer
) : ViewModel() {
    private val mutex = Mutex()
    private var loaded = false
    private var lastManual = 0L
    private var session: PracticeSession? = null
    private var practiceJob: Job? = null
    private var practiceToken = 0

    private val _state = MutableStateFlow(MuyuLogic.createState())
    val state: StateFlow<MuyuState> = _state.asStateFlow()

    private val _hits = MutableStateFlow(0)
    val hits: StateFlow<Int> = _hits.asStateFlow()

    private val _practice = MutableStateFlow(PracticeUi())
    val practice: StateFlow<PracticeUi> = _practice.asStateFlow()

    private val _toasts = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toasts: SharedFlow<String> = _toasts.asSharedFlow()

    private val _feedback = MutableSharedFlow<KnockFeedback>(extraBufferCapacity = 8)
    val feedback: SharedFlow<KnockFeedback> = _feedback.asSharedFlow()

    private val _wishError = MutableStateFlow("")
    val wishError: StateFlow<String> = _wishError.asStateFlow()

    private val _wishAccepted = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val wishAccepted: SharedFlow<Unit> = _wishAccepted.asSharedFlow()

    init {
        viewModelScope.launch {
            mutex.withLock {
                if (!loaded) {
                    _state.value = runCatching { repository.load() }.getOrElse { MuyuLogic.createState() }
                    loaded = true
                }
            }
        }
    }

    fun knock() {
        val now = System.currentTimeMillis()
        if (now - lastManual < 20L) return
        lastManual = now
        launchLocked {
            val result = MuyuLogic.applyKnock(_state.value, kind = "manual")
            commit(result.state, result.achievements)
            _hits.value = _hits.value + 1
            _feedback.tryEmit(
                KnockFeedback(
                    text = knockText(result.gain, result.crit, result.bell),
                    crit = result.crit,
                    bell = result.bell,
                    manual = true
                )
            )
            player.playKnock(result.state.sound, audible(), result.crit, result.bell)
        }
    }

    fun autoKnock() {
        launchLocked {
            if (_state.value.auto.isEmpty()) return@launchLocked
            val result = MuyuLogic.applyKnock(_state.value, kind = "auto")
            commit(result.state, result.achievements)
            _hits.value = _hits.value + 1
            player.playKnock(result.state.sound, audible(0.45f), crit = false, milestone = result.bell)
            if (result.bell) {
                _feedback.tryEmit(KnockFeedback(knockText(result.gain, crit = false, bell = true), crit = false, bell = true, manual = false))
            }
        }
    }

    fun buy(id: String) = launchLocked {
        val current = _state.value
        val result = MuyuLogic.buy(current, id)
        if (!result.ok) {
            val item = MuyuLogic.findItem(id)
            if (result.reason == "功德不够" && item != null) {
                val gap = (item.price.toLong() - current.merit).coerceAtLeast(0)
                toast("功德不够，还差 ${MuyuLogic.formatNum(gap)}")
            } else {
                toast(result.reason)
            }
            return@launchLocked
        }
        val equipped = MuyuLogic.equip(result.state, id)
        commit(if (equipped.ok) equipped.state else result.state, result.achievements)
        toast("${result.itemName}请回来了")
    }

    fun equip(id: String) = launchLocked {
        val result = MuyuLogic.equip(_state.value, id)
        if (!result.ok) {
            toast(result.reason)
            return@launchLocked
        }
        commit(result.state)
    }

    fun claimSignin() = launchLocked {
        val result = MuyuLogic.claimSignin(_state.value)
        if (!result.ok) {
            toast(result.reason)
            return@launchLocked
        }
        commit(result.state, result.achievements)
        toast("连续 ${result.streak} 天，功德 +${result.reward}")
    }

    fun addWish(text: String) = launchLocked {
        val result = MuyuLogic.addWish(_state.value, text)
        if (!result.ok) {
            _wishError.value = result.reason
            return@launchLocked
        }
        _wishError.value = ""
        commit(result.state, result.achievements)
        _wishAccepted.tryEmit(Unit)
    }

    fun fulfillWish(id: String) = launchLocked {
        val result = MuyuLogic.fulfillWish(_state.value, id)
        if (!result.ok) {
            _wishError.value = result.reason
            return@launchLocked
        }
        _wishError.value = ""
        commit(result.state, result.achievements)
        toast("还愿，功德 +${result.bless}")
    }

    fun setVolume(value: Float) = launchLocked {
        commit(MuyuLogic.patchSettings(_state.value, volume = value.toDouble()))
    }

    fun setHaptic(enabled: Boolean) = launchLocked {
        commit(MuyuLogic.patchSettings(_state.value, haptic = enabled))
    }

    fun setParticles(enabled: Boolean) = launchLocked {
        commit(MuyuLogic.patchSettings(_state.value, particles = enabled))
    }

    fun setMute(enabled: Boolean) = launchLocked {
        commit(MuyuLogic.patchSettings(_state.value, mute = enabled))
    }

    fun reset() = launchLocked {
        session?.finished = true
        session = null
        practiceJob?.cancel()
        _practice.value = PracticeUi()
        _wishError.value = ""
        commit(MuyuLogic.createState())
        toast("账本已经合上")
    }

    fun startPractice(bpm: Int) {
        if (bpm != 72 && bpm != 96 && bpm != 132) return
        practiceToken += 1
        practiceJob?.cancel()
        session?.finished = true
        val intervalNs = 60_000_000_000L / bpm
        val lead = System.nanoTime() + 80_000_000L
        val created = PracticeSession(intervalNs = intervalNs, lead = lead, start = lead + intervalNs * 3)
        session = created
        _practice.value = PracticeUi(
            running = true,
            status = "听三声，第四声起算",
            count = "3",
            bpm = bpm
        )
        practiceJob = viewModelScope.launch {
            while (isActive && session === created && !created.finished) {
                advance(created)
                delay(16)
            }
        }
    }

    fun practiceTap() {
        val current = session ?: return
        if (current.finished) return
        val now = System.nanoTime()
        var best = -1
        var bestAbs = Long.MAX_VALUE
        for (index in 0 until 16) {
            if (current.judged[index] != null) continue
            val offset = now - (current.start + current.intervalNs * index)
            val distance = abs(offset)
            if (distance < bestAbs) {
                bestAbs = distance
                best = index
            }
        }
        if (best < 0) return
        val offsetMs = (now - (current.start + current.intervalNs * best)) / 1_000_000.0
        if (offsetMs < -130.0) {
            if (offsetMs > -260.0) _practice.update { it.copy(judge = "早了") }
            return
        }
        mark(current, best, MuyuLogic.judgeHit(offsetMs))
    }

    fun stopPractice(interrupted: Boolean) {
        val current = session ?: return
        if (current.finished) return
        practiceToken += 1
        current.finished = true
        session = null
        practiceJob?.cancel()
        _practice.value = PracticeUi()
        if (interrupted) toast("功课中断，这一轮不算")
    }

    override fun onCleared() {
        practiceJob?.cancel()
        player.release()
    }

    private fun advance(current: PracticeSession) {
        if (current.finished || session !== current) return
        val now = System.nanoTime()
        var played = false
        while (current.soundCursor < 18) {
            val next = current.soundCursor + 1
            val at = current.lead + current.intervalNs * next
            if (now < at) break
            current.soundCursor = next
            played = true
            val countIn = next < 3
            _practice.update {
                it.copy(
                    count = if (countIn) "${3 - next}" else "${next - 2}/16",
                    status = if (countIn) "预备" else "敲在圈收紧的时候"
                )
            }
        }
        if (played) {
            player.playTick(if (current.soundCursor < 3) "count" else "beat", audible(0.55f))
        }
        for (index in 0 until 16) {
            if (current.finished) return
            if (current.judged[index] != null) continue
            val beat = current.start + current.intervalNs * index
            if (now > beat + 130_000_000L) mark(current, index, "miss")
        }
        if (current.finished || session !== current) return
        val beatIndex = ((now - current.start) / current.intervalNs).toInt()
        if (beatIndex in 0..15 && current.judged[beatIndex] == null) {
            val beat = current.start + current.intervalNs * beatIndex
            val closeness = (1.0 - abs(now - beat) / 130_000_000.0).coerceIn(0.0, 1.0)
            _practice.update { it.copy(ring = closeness.toFloat(), beat = beatIndex + 1) }
        } else if (beatIndex < 0) {
            _practice.update { it.copy(ring = 0f, beat = 0) }
        }
    }

    private fun mark(current: PracticeSession, index: Int, judgement: String) {
        if (current.finished || session !== current || current.judged[index] != null) return
        current.judged[index] = judgement
        when (judgement) {
            "perfect" -> current.perfect += 1
            "good" -> current.good += 1
            else -> current.miss += 1
        }
        val label = when (judgement) {
            "perfect" -> "正好"
            "good" -> "还行"
            else -> "错过"
        }
        _practice.update { it.copy(judge = label, count = "${index + 1}/16") }
        if (judgement != "miss") {
            player.playKnock(_state.value.sound, audible(), crit = judgement == "perfect", milestone = false)
            _hits.value = _hits.value + 1
        }
        if (current.judged.all { it != null }) finish(current, practiceToken)
    }

    private fun finish(current: PracticeSession, token: Int) {
        if (current.finished || session !== current) return
        current.finished = true
        val perfect = current.perfect
        val good = current.good
        val miss = current.miss
        viewModelScope.launch {
            mutex.withLock {
                val result = MuyuLogic.applyRhythm(_state.value, perfect, good, miss, total = 16)
                if (result.ok) commit(result.state, result.achievements)
                if (practiceToken != token) return@withLock
                val text = when {
                    !result.ok -> "这局不算"
                    miss == 16 && perfect == 0 && good == 0 -> "这回先听个响"
                    result.perfectRun -> "十六声圆满，功德 +${result.merit}"
                    else -> "正好 $perfect · 还行 $good · 错过 $miss，功德 +${result.merit}"
                }
                _practice.value = PracticeUi(
                    running = false,
                    status = "这一轮结束",
                    result = text,
                    bpm = _practice.value.bpm
                )
                if (session === current) session = null
            }
        }
    }

    private fun launchLocked(block: suspend () -> Unit) {
        viewModelScope.launch {
            mutex.withLock { block() }
        }
    }

    private suspend fun commit(state: MuyuState, achievements: List<AchievementUnlock> = emptyList()) {
        _state.value = state
        runCatching { repository.save(state) }
        achievements.forEach { toast("${it.name} · ${it.desc}") }
    }

    private fun audible(scale: Float = 1f): Float {
        val current = _state.value
        if (current.mute) return 0f
        return (current.volume * scale).toFloat().coerceIn(0f, 1f)
    }

    private fun toast(message: String) {
        if (message.isNotEmpty()) _toasts.tryEmit(message)
    }

    private fun knockText(gain: Int, crit: Boolean, bell: Boolean): String {
        val head = buildString {
            if (crit) append("善哉")
            if (bell) append("百八")
        }
        return if (head.isEmpty()) "+$gain" else "$head +$gain"
    }
}
