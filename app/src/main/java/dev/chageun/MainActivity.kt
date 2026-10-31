package dev.chageun

import ai.pleos.playground.vehicle.constant.telltale.TelltaleType
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Ink = Color(0xFF131719)
private val Muted = Color(0xFF58626A)
private val Accent = Color(0xFFC25700)
private val AccentSoft = Color(0xFFFBEFE4)
private val Ok = Color(0xFF1B8A4B)
private val OkSoft = Color(0xFFE6F4EC)
private val Paper = Color(0xFFF7F8F5)

/** 화면 흐름: 홈 → 경고 알림 → (직접 끝내는 항목만) 단계 안내 → 완료 */
private enum class Screen { HOME, ALERT, GUIDE, DONE }

/** Gleo 가 안내를 열라고 한 요청. seq 를 올려 같은 항목을 다시 불러도 화면이 넘어가게 한다. */
private data class GuideRequest(val seq: Int, val item: CareItem)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private lateinit var watcher: VehicleWatcher
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val guideRequest = mutableStateOf<GuideRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        watcher = VehicleWatcher(this).also { it.start() }
        tts = TextToSpeech(this, this)
        handleGleo(intent)
        setContent {
            val status by watcher.status.collectAsStateWithLifecycle()
            App(status = status, guideRequest = guideRequest.value, speak = ::speak)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleGleo(intent)
    }

    private fun handleGleo(intent: Intent?) {
        val id = GleoAction.guideItem(intent) ?: return
        val item = CareItems.guideById(id)
        if (item != null) {
            guideRequest.value = GuideRequest((guideRequest.value?.seq ?: 0) + 1, item)
            GleoAction.respond(this, "success", "Opened the ${item.id} guide.")
        } else {
            GleoAction.respond(this, "fail", "No guide is available for this task yet.")
        }
    }

    override fun onInit(result: Int) {
        ttsReady = result == TextToSpeech.SUCCESS &&
            (tts?.setLanguage(Locale.KOREAN) ?: TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE
    }

    private fun speak(text: String) {
        if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, text.hashCode().toString())
    }

    override fun onDestroy() {
        watcher.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun App(status: CarStatus, guideRequest: GuideRequest?, speak: (String) -> Unit) {
    var screen by remember { mutableStateOf(Screen.HOME) }
    var current by remember { mutableStateOf(CareItems.washer) }
    // 시연 버튼으로 켠 경고. 차에서 온 값은 status 에 있다.
    var demoActive by remember { mutableStateOf(emptySet<CareItem>()) }
    val records = remember { mutableStateListOf<String>() }
    var previousTelltales by remember { mutableStateOf<Set<TelltaleType>?>(null) }

    val realActive = buildSet {
        if (status.washerLow == true) add(CareItems.washer)
        status.telltales?.forEach { type -> CareItems.byTelltale(type)?.let(::add) }
    }
    val active = CareItems.all.filter { it in demoActive || it in realActive }

    fun open(item: CareItem) {
        current = item
        screen = Screen.ALERT
        speak(item.alertVoice)
        if (item.kind == CareKind.HAND_OFF) {
            val time = SimpleDateFormat("MM-dd HH:mm", Locale.KOREA).format(Date())
            records.add(0, "$time  ${item.name} 켜짐")
        }
    }

    fun finish(item: CareItem) {
        demoActive = demoActive - item
        screen = Screen.DONE
    }

    // "글레오, 워셔액 어떻게 넣어?" → 경고 없이도 바로 안내를 연다
    LaunchedEffect(guideRequest) {
        guideRequest?.let {
            current = it.item
            screen = Screen.GUIDE
        }
    }

    // 차에서 워셔액 부족 신호가 오면 알림 화면으로 넘어가고 음성으로 알린다
    LaunchedEffect(status.washerLow) {
        if (status.washerLow == true && screen == Screen.HOME) open(CareItems.washer)
    }

    // 경고등이 새로 켜지면 알리고, 보던 경고가 꺼지면 해결된 것으로 넘어간다.
    // 앱을 켰을 때 이미 켜져 있던 경고는 홈에만 보여 주고 갑자기 화면을 넘기지 않는다.
    LaunchedEffect(status.telltales) {
        val now = status.telltales ?: return@LaunchedEffect
        val before = previousTelltales
        previousTelltales = now
        if (before == null) return@LaunchedEffect
        val turnedOn = (now - before).firstNotNullOfOrNull(CareItems::byTelltale)
        val watching = current.telltale
        when {
            screen == Screen.ALERT && current.kind == CareKind.QUICK_FIX &&
                watching in before && watching !in now -> finish(current)
            screen == Screen.HOME && turnedOn != null -> open(turnedOn)
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
            when (screen) {
                Screen.HOME -> Home(
                    status = status,
                    active = active,
                    onOpen = ::open,
                    onDemo = { item ->
                        demoActive = demoActive + item
                        open(item)
                    },
                )
                Screen.ALERT -> Alert(
                    item = current,
                    isDemo = current in demoActive,
                    records = records,
                    onStart = { screen = Screen.GUIDE },
                    onResolved = { finish(current) },
                    onLater = { screen = Screen.HOME },
                    onConfirm = {
                        demoActive = demoActive - current
                        screen = Screen.HOME
                    },
                )
                // 항목이나 Gleo 요청이 바뀌면 1단계부터 다시 시작한다
                Screen.GUIDE -> key(current.id, guideRequest?.seq) {
                    Guide(item = current, speak = speak, onDone = { finish(current) })
                }
                Screen.DONE -> Done(item = current, onHome = { screen = Screen.HOME })
            }
        }
    }
}

@Composable
private fun Home(
    status: CarStatus,
    active: List<CareItem>,
    onOpen: (CareItem) -> Unit,
    onDemo: (CareItem) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 32.dp)) {
        Text("차근차근", fontSize = 54.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text("차를 몰라도 차근차근", fontSize = 30.sp, color = Accent)
        Spacer(Modifier.height(20.dp))
        StatusRow("차량 연결", if (status.connected) "연결됨" else "연결 안 됨 (시연 모드)", status.connected)
        if (active.isEmpty()) {
            StatusRow("경고", "지금 확인할 경고가 없어요", true)
        } else {
            active.forEach { item ->
                StatusRow("경고", "${item.name} · 눌러서 보기", false, onClick = { onOpen(item) })
            }
        }
        status.message?.let { Text("차량 값을 읽지 못했어요. 시연 모드로 보여 드려요.", fontSize = 27.sp, color = Muted, modifier = Modifier.padding(top = 12.dp)) }
        Spacer(Modifier.weight(1f))
        Text("상황 시연", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Muted)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            CareKind.entries.forEach { kind ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(kind.label, fontSize = 27.sp, color = Accent)
                    CareItems.all.filter { it.kind == kind }.forEach { item ->
                        OutlinedButton(
                            onClick = { onDemo(item) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        ) {
                            Text(item.situation, fontSize = 24.sp, lineHeight = 32.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String, good: Boolean, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(if (good) OkSoft else AccentSoft).padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 32.sp, color = Ink, modifier = Modifier.width(200.dp))
        Text(value, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = if (good) Ok else Accent)
    }
}

@Composable
private fun Alert(
    item: CareItem,
    isDemo: Boolean,
    records: List<String>,
    onStart: () -> Unit,
    onResolved: () -> Unit,
    onLater: () -> Unit,
    onConfirm: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(AccentSoft).padding(48.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        // 상황 문구는 시연용이라 차에서 온 실제 신호에는 보여 주지 않는다
        if (isDemo) {
            Text(item.situation, fontSize = 27.sp, color = Muted)
            Spacer(Modifier.height(12.dp))
        }
        Text(item.alertTitle, fontSize = 59.sp, fontWeight = FontWeight.Bold, color = Accent)
        Spacer(Modifier.height(16.dp))
        Text(item.alertBody, fontSize = 35.sp, color = Ink, lineHeight = 51.sp)
        if (item.kind == CareKind.HAND_OFF) {
            Spacer(Modifier.height(24.dp))
            Text("정비소에 보여 줄 기록", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Muted)
            records.take(3).forEach { Text(it, fontSize = 27.sp, color = Ink, lineHeight = 40.sp) }
        }
        if (item.kind == CareKind.QUICK_FIX) {
            Spacer(Modifier.height(24.dp))
            Text("경고가 꺼지면 자동으로 알려 드려요.", fontSize = 27.sp, color = Muted)
        }
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            when (item.kind) {
                CareKind.SELF_GUIDE -> AlertButton(item.startLabel, onStart)
                CareKind.QUICK_FIX -> AlertButton(item.demoResolveLabel, onResolved)
                CareKind.HAND_OFF -> AlertButton("확인했어요", onConfirm)
            }
            if (item.kind != CareKind.HAND_OFF) {
                OutlinedButton(onClick = onLater, modifier = Modifier.height(72.dp)) {
                    Text("나중에", fontSize = 32.sp)
                }
            }
        }
    }
}

@Composable
private fun AlertButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.height(72.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
        Text(label, fontSize = 32.sp)
    }
}

@Composable
private fun Guide(item: CareItem, speak: (String) -> Unit, onDone: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    val step = item.steps[index]
    LaunchedEffect(index) { speak(step.voice) }

    Row(Modifier.fillMaxSize().padding(40.dp), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
        // 사진 자리 (GV70 실제 사진으로 교체 예정)
        Box(
            Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(Paper),
            contentAlignment = Alignment.Center,
        ) {
            Text(step.photo, fontSize = 30.sp, color = Muted, textAlign = TextAlign.Center)
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Text("${index + 1} / ${item.steps.size}", fontSize = 27.sp, color = Muted)
            Spacer(Modifier.height(8.dp))
            Text(step.title, fontSize = 49.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(20.dp))
            Text(step.body, fontSize = 35.sp, color = Ink, lineHeight = 54.sp)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(
                    onClick = { if (index > 0) index-- },
                    enabled = index > 0,
                    modifier = Modifier.height(72.dp),
                    border = BorderStroke(1.dp, Muted),
                ) { Text("이전", fontSize = 32.sp) }
                OutlinedButton(onClick = { speak(step.voice) }, modifier = Modifier.height(72.dp)) {
                    Text("다시 듣기", fontSize = 32.sp)
                }
                Button(
                    onClick = { if (index < item.steps.lastIndex) index++ else onDone() },
                    modifier = Modifier.height(72.dp).width(200.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                ) { Text(if (index < item.steps.lastIndex) "다음" else "다 했어요", fontSize = 32.sp) }
            }
        }
    }
}

@Composable
private fun Done(item: CareItem, onHome: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(OkSoft).padding(48.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("다 됐어요!", fontSize = 59.sp, fontWeight = FontWeight.Bold, color = Ok)
        Spacer(Modifier.height(16.dp))
        Text(item.doneBody, fontSize = 35.sp, color = Ink, lineHeight = 51.sp)
        Spacer(Modifier.height(40.dp))
        Button(onClick = onHome, modifier = Modifier.height(72.dp).size(width = 240.dp, height = 72.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Ok)) {
            Text("처음으로", fontSize = 32.sp)
        }
    }
}
