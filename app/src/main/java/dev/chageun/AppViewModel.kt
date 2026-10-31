package dev.chageun

import android.app.Application
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

enum class Screen { HOME, ALERT, GUIDE, DONE, RECORDS, CATALOG }

/**
 * 경고가 켜지고 꺼질 때의 흐름을 맡는다. 화면이 다시 만들어져도(주야간 전환 등) 상태가 유지된다.
 * 경고는 놓치지 않고 대기열에 쌓고, 위험한 경고는 어떤 화면에서도 먼저 띄운다.
 * 기어가 P 가 아니면 화면을 넘기지 않고 음성으로만 알린다.
 */
class AppViewModel(app: Application) : AndroidViewModel(app), TextToSpeech.OnInitListener {

    private val watcher = VehicleWatcher(app)
    private val store = RecordStore(app)
    private var tts: TextToSpeech? = TextToSpeech(app, this)
    private var ttsReady = false
    private var pendingSpeech: String? = null

    var screen by mutableStateOf(Screen.HOME)
        private set
    var current by mutableStateOf(CareItems.washer)
        private set
    var guideStep by mutableIntStateOf(0)
        private set
    var doneMessage by mutableStateOf("")
        private set
    /** 홈에 잠깐 보여 줄 한 줄 (경고 꺼짐, 안내 없음 등) */
    var homeNotice by mutableStateOf<String?>(null)
        private set
    var demoActive by mutableStateOf(emptySet<CareItem>())
        private set
    var realActive by mutableStateOf(emptyList<CareItem>())
        private set
    var connected by mutableStateOf(false)
        private set
    val records = mutableStateListOf<WarningRecord>().apply { addAll(store.load()) }

    val active: List<CareItem>
        get() = (realActive + demoActive).distinct().sortedBy { it.priority }

    val isDemo: Boolean
        get() = current in demoActive && current !in realActive

    private val queue = mutableListOf<CareItem>()
    private var resumeGuide: Pair<CareItem, Int>? = null
    private var pendingGuide: CareItem? = null
    private var driving: Boolean? = null
    private var telltaleBaseline = false
    private val settling = mutableMapOf<CareItem, Long>()
    private var lastStepChange = 0L

    init {
        watcher.start()
        viewModelScope.launch {
            watcher.status.collect { status ->
                connected = status.connected && status.telltales != null
                val wasDriving = driving
                driving = status.driving
                evaluate(status)
                if (wasDriving == true && status.driving != true) pump()
            }
        }
    }

    private fun evaluate(status: CarStatus) {
        val signals = status.telltales ?: emptyList()
        val candidates = WarningRules.activeItems(signals, status.driving).toMutableList()
        if (status.washerLow == true) candidates += CareItems.washer
        val isBaseline = status.telltales != null && !telltaleBaseline

        // 꺼졌거나 판단이 바뀐 항목
        settling.keys.retainAll(candidates.toSet())
        (realActive - candidates.toSet()).forEach(::onTurnedOff)
        // 새로 켜진 항목: 시동 직후 잠깐 켜지는 점등을 거르기 위해 잠시 지켜본 뒤 알린다
        candidates.filter { it !in realActive && it !in settling }.forEach { item ->
            settling[item] = SystemClock.elapsedRealtime()
            viewModelScope.launch {
                delay(SETTLE_MS)
                if (settling.remove(item) != null) onTurnedOn(item, preexisting = isBaseline)
            }
        }
        if (status.telltales != null) telltaleBaseline = true
    }

    private fun onTurnedOn(item: CareItem, preexisting: Boolean) {
        realActive = (realActive + item).sortedBy { it.priority }
        homeNotice = null
        demoActive = demoActive - item
        if (item.kind == CareKind.HAND_OFF) record(item, turnedOn = true, demo = false)
        // 앱을 켜기 전부터 켜져 있던 경고는 위험한 것만 바로 띄우고 나머지는 홈에 보여 준다
        if (preexisting && !item.urgent) return
        present(item)
    }

    private fun onTurnedOff(item: CareItem) {
        realActive = realActive - item
        queue.remove(item)
        if (item.kind == CareKind.HAND_OFF) record(item, turnedOn = false, demo = false)
        when {
            screen == Screen.ALERT && current == item && item.kind != CareKind.HAND_OFF -> {
                doneMessage = item.doneBody.takeIf { item.kind == CareKind.QUICK_FIX } ?: "${item.name} 경고가 꺼졌어요."
                screen = Screen.DONE
                speak(doneMessage)
            }
            screen == Screen.HOME && item.kind != CareKind.HAND_OFF -> homeNotice = "${item.name} 경고가 꺼졌어요."
        }
    }

    /** 지금 띄울 수 있으면 띄우고, 아니면 대기열에 넣는다. */
    private fun present(item: CareItem) {
        if (driving == true) {
            speak(item.alertVoice)
            enqueue(item)
            return
        }
        val busy = screen == Screen.ALERT || screen == Screen.GUIDE || screen == Screen.DONE
        when {
            !busy -> open(item)
            item.urgent && !(screen == Screen.ALERT && current.urgent) -> {
                if (screen == Screen.GUIDE) resumeGuide = current to guideStep
                else if (screen == Screen.ALERT) enqueue(current)
                open(item)
            }
            else -> enqueue(item)
        }
    }

    private fun enqueue(item: CareItem) {
        if (item !in queue) queue += item
        queue.sortBy { it.priority }
    }

    /** 화면이 비었을 때 기다리던 것을 이어서 보여 준다. */
    private fun pump() {
        if (driving == true || screen != Screen.HOME) return
        val guide = pendingGuide
        val next = queue.removeFirstOrNull()
        val resume = resumeGuide
        when {
            next != null && next.urgent -> open(next)
            guide != null -> {
                pendingGuide = null
                next?.let(::enqueue)
                openGuide(guide, 0)
            }
            resume != null -> {
                resumeGuide = null
                next?.let(::enqueue)
                openGuide(resume.first, resume.second)
            }
            next != null -> open(next)
        }
    }

    private fun record(item: CareItem, turnedOn: Boolean, demo: Boolean) {
        val time = System.currentTimeMillis()
        watcher.readDistance { km ->
            viewModelScope.launch {
                records.add(0, WarningRecord(time, item.name, turnedOn, demo, km))
                store.save(records)
            }
        }
    }

    fun open(item: CareItem) {
        current = item
        homeNotice = null
        screen = Screen.ALERT
        speak(item.alertVoice)
    }

    private fun openGuide(item: CareItem, step: Int) {
        current = item
        guideStep = step
        screen = Screen.GUIDE
        speak(item.steps[step].voice)
    }

    fun demo(item: CareItem) {
        if (item !in demoActive && item !in realActive && item.kind == CareKind.HAND_OFF) {
            record(item, turnedOn = true, demo = true)
        }
        demoActive = demoActive + item
        open(item)
    }

    fun startGuide() = openGuide(current, 0)

    fun nextStep() {
        val now = SystemClock.elapsedRealtime()
        // 연타로 단계를 건너뛰지 않게 한다
        if (now - lastStepChange < STEP_GUARD_MS) return
        lastStepChange = now
        if (guideStep < current.steps.lastIndex) {
            guideStep++
            speak(current.steps[guideStep].voice)
        } else {
            finish(current.doneBody)
        }
    }

    fun previousStep() {
        if (guideStep > 0) {
            guideStep--
            speak(current.steps[guideStep].voice)
        }
    }

    fun repeatStep() = speak(current.steps[guideStep].voice)

    /** 시연 버튼으로 해결했을 때 */
    fun resolveDemo() = finish(current.doneBody)

    private fun finish(message: String) {
        demoActive = demoActive - current
        doneMessage = message
        screen = Screen.DONE
        speak(message)
    }

    fun goHome() {
        tts?.stop()
        screen = Screen.HOME
        pump()
    }

    /** 위험·고장 경고를 확인했을 때. 차에서 온 경고는 꺼질 때까지 홈에 남는다. */
    fun confirm() {
        demoActive = demoActive - current
        goHome()
    }

    fun openRecords() { screen = Screen.RECORDS }

    fun openCatalog() { screen = Screen.CATALOG }

    /** Gleo 요청을 처리하고 Gleo 에 돌려줄 결과를 반환한다. */
    fun onGleoRequest(id: String): Boolean {
        val item = CareItems.guideById(id)
        if (item == null) {
            if (screen == Screen.HOME) homeNotice = "그 안내는 아직 없어요."
            return false
        }
        // 고장 경고를 보고 있으면 덮지 않는다
        if (screen == Screen.ALERT && current.kind == CareKind.HAND_OFF) return false
        // 같은 안내를 다시 부르면 지금 단계를 유지한다
        if (screen == Screen.GUIDE && current == item) {
            repeatStep()
            return true
        }
        if (driving == true) {
            pendingGuide = item
            speak("차를 세운 뒤 이어서 안내할게요.")
            return true
        }
        openGuide(item, 0)
        return true
    }

    override fun onInit(result: Int) {
        ttsReady = result == TextToSpeech.SUCCESS &&
            (tts?.setLanguage(Locale.KOREAN) ?: TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE
        if (!ttsReady) Log.w(TAG, "음성 안내 사용 불가: $result")
        pendingSpeech?.let(::speak)
        pendingSpeech = null
    }

    private fun speak(text: String) {
        if (!ttsReady) {
            pendingSpeech = text
            return
        }
        val code = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, text.hashCode().toString())
        if (code != TextToSpeech.SUCCESS) Log.w(TAG, "음성 재생 실패: $code")
    }

    override fun onCleared() {
        watcher.stop()
        tts?.shutdown()
        tts = null
    }

    private companion object {
        const val TAG = "Chageun"
        /** 매뉴얼상 시동 직후 점등은 3~6초 */
        const val SETTLE_MS = 6_000L
        const val STEP_GUARD_MS = 500L
    }
}
