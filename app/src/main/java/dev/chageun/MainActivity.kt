package dev.chageun

import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.mutableIntStateOf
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
import java.util.Locale

private val Ink = Color(0xFF131719)
private val Muted = Color(0xFF58626A)
private val Accent = Color(0xFFC25700)
private val AccentSoft = Color(0xFFFBEFE4)
private val Ok = Color(0xFF1B8A4B)
private val OkSoft = Color(0xFFE6F4EC)
private val Paper = Color(0xFFF7F8F5)

/** 화면 흐름: 홈 → (워셔액 부족) 알림 → 단계 안내 → 완료 */
private enum class Screen { HOME, ALERT, GUIDE, DONE }

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private lateinit var watcher: VehicleWatcher
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    // Gleo 가 안내를 열라고 할 때마다 1씩 올려 화면을 안내로 넘긴다
    private val guideRequest = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        watcher = VehicleWatcher(this).also { it.start() }
        tts = TextToSpeech(this, this)
        handleGleo(intent)
        setContent {
            val status by watcher.status.collectAsStateWithLifecycle()
            App(status = status, guideRequest = guideRequest.intValue, speak = ::speak)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleGleo(intent)
    }

    private fun handleGleo(intent: Intent?) {
        val item = GleoAction.guideItem(intent) ?: return
        if (item == "washer_fluid") {
            guideRequest.intValue++
            GleoAction.respond(this, "success", "Opened the washer fluid refill guide.")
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
private fun App(status: CarStatus, guideRequest: Int, speak: (String) -> Unit) {
    var screen by remember { mutableStateOf(Screen.HOME) }
    var demoLow by remember { mutableStateOf(false) }
    val washerLow = status.washerLow == true || demoLow

    // "글레오, 워셔액 어떻게 넣어?" → 경고 없이도 바로 안내를 연다
    LaunchedEffect(guideRequest) {
        if (guideRequest > 0) screen = Screen.GUIDE
    }

    // 차에서 워셔액 부족 신호가 오면 알림 화면으로 넘어가고 음성으로 알린다
    LaunchedEffect(washerLow) {
        if (washerLow && screen == Screen.HOME) {
            screen = Screen.ALERT
            speak(WasherGuide.ALERT_VOICE)
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
            when (screen) {
                Screen.HOME -> Home(status, washerLow, onDemo = { demoLow = true })
                Screen.ALERT -> Alert(onStart = { screen = Screen.GUIDE }, onLater = { screen = Screen.HOME })
                Screen.GUIDE -> Guide(speak = speak, onDone = {
                    demoLow = false
                    screen = Screen.DONE
                })
                Screen.DONE -> Done(onHome = { screen = Screen.HOME })
            }
        }
    }
}

@Composable
private fun Home(status: CarStatus, washerLow: Boolean, onDemo: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(48.dp)) {
        Text("차근차근", fontSize = 54.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text("차를 몰라도 차근차근", fontSize = 30.sp, color = Accent)
        Spacer(Modifier.height(40.dp))
        StatusRow("차량 연결", if (status.connected) "연결됨" else "연결 안 됨 (시연 모드)", status.connected)
        StatusRow("워셔액", when {
            washerLow -> "부족"
            !status.washerSupported -> "이 차에서는 값을 받을 수 없어요 (시연 모드)"
            status.washerLow == false -> "충분"
            else -> "확인 중"
        }, !washerLow)
        status.message?.let { Text("차량 값을 읽지 못했어요. 시연 모드로 보여 드려요.", fontSize = 27.sp, color = Muted, modifier = Modifier.padding(top = 12.dp)) }
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = onDemo, modifier = Modifier.height(64.dp)) {
            Text("시연: 워셔액 부족 신호 보내기", fontSize = 27.sp)
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String, good: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp).clip(RoundedCornerShape(12.dp))
            .background(if (good) OkSoft else AccentSoft).padding(horizontal = 24.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 32.sp, color = Ink, modifier = Modifier.width(200.dp))
        Text(value, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = if (good) Ok else Accent)
    }
}

@Composable
private fun Alert(onStart: () -> Unit, onLater: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(AccentSoft).padding(48.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("워셔액이 부족해요", fontSize = 59.sp, fontWeight = FontWeight.Bold, color = Accent)
        Spacer(Modifier.height(16.dp))
        Text("지금 바로 멈출 필요는 없어요.\n차를 세운 뒤 5분이면 직접 채울 수 있어요.", fontSize = 35.sp, color = Ink, lineHeight = 51.sp)
        Spacer(Modifier.height(40.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Button(onClick = onStart, modifier = Modifier.height(72.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                Text("직접 채우는 법 보기", fontSize = 32.sp)
            }
            OutlinedButton(onClick = onLater, modifier = Modifier.height(72.dp)) {
                Text("나중에", fontSize = 32.sp)
            }
        }
    }
}

@Composable
private fun Guide(speak: (String) -> Unit, onDone: () -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    val step = WasherGuide.steps[index]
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
            Text("${index + 1} / ${WasherGuide.steps.size}", fontSize = 27.sp, color = Muted)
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
                    onClick = { if (index < WasherGuide.steps.lastIndex) index++ else onDone() },
                    modifier = Modifier.height(72.dp).width(200.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                ) { Text(if (index < WasherGuide.steps.lastIndex) "다음" else "다 했어요", fontSize = 32.sp) }
            }
        }
    }
}

@Composable
private fun Done(onHome: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(OkSoft).padding(48.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("다 됐어요!", fontSize = 59.sp, fontWeight = FontWeight.Bold, color = Ok)
        Spacer(Modifier.height(16.dp))
        Text("워셔액을 직접 채웠어요. 계기판의 워셔액 경고가 꺼졌는지 확인해 보세요.", fontSize = 35.sp, color = Ink, lineHeight = 51.sp)
        Spacer(Modifier.height(40.dp))
        Button(onClick = onHome, modifier = Modifier.height(72.dp).size(width = 240.dp, height = 72.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Ok)) {
            Text("처음으로", fontSize = 32.sp)
        }
    }
}
