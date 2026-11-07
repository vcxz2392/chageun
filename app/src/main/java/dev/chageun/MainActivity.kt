package dev.chageun

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 낮·밤 색. 밤에는 눈부시지 않게 어두운 바탕을 쓴다. */
private data class Palette(
    val paper: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val accentSoft: Color,
    val ok: Color,
    val okSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val photo: Color,
)

private val DayPalette = Palette(
    paper = Color.White,
    ink = Color(0xFF131719),
    muted = Color(0xFF58626A),
    accent = Color(0xFFC25700),
    accentSoft = Color(0xFFFBEFE4),
    ok = Color(0xFF1B8A4B),
    okSoft = Color(0xFFE6F4EC),
    danger = Color(0xFFB3261E),
    dangerSoft = Color(0xFFFBE9E7),
    photo = Color(0xFFF7F8F5),
)

private val NightPalette = Palette(
    paper = Color(0xFF101315),
    ink = Color(0xFFECEFF1),
    muted = Color(0xFFA3AEB6),
    accent = Color(0xFFFFA45C),
    accentSoft = Color(0xFF2E2118),
    ok = Color(0xFF6BD49A),
    okSoft = Color(0xFF16291F),
    danger = Color(0xFFFF8A80),
    dangerSoft = Color(0xFF331A18),
    photo = Color(0xFF1B2024),
)

private val LocalPalette = staticCompositionLocalOf { DayPalette }

class MainActivity : ComponentActivity() {

    private val model: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 화면이 다시 만들어질 때 지난 Gleo 요청을 또 처리하지 않는다
        if (savedInstanceState == null) handleGleo(intent)
        setContent {
            val dark = isSystemInDarkTheme()
            val palette = if (dark) NightPalette else DayPalette
            val scheme = if (dark) {
                darkColorScheme(primary = palette.accent, onPrimary = palette.paper)
            } else {
                lightColorScheme(primary = palette.accent)
            }
            MaterialTheme(colorScheme = scheme) {
                CompositionLocalProvider(LocalPalette provides palette) {
                    Surface(modifier = Modifier.fillMaxSize(), color = palette.paper) {
                        App(model, ::dial)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleGleo(intent)
    }

    private fun handleGleo(intent: Intent?) {
        val id = GleoAction.guideItem(intent) ?: return
        if (model.onGleoRequest(id)) {
            GleoAction.respond(this, "success", "Opened the $id guide.")
        } else {
            GleoAction.respond(this, "fail", "No guide is available for this task right now.")
        }
    }

    /** 전화 앱에 번호만 채워 준다. 거는 것은 운전자가 한다. */
    private fun dial(number: String) {
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
        } catch (e: ActivityNotFoundException) {
            Log.w("Chageun", "전화 앱 없음", e)
        }
    }
}

@Composable
private fun App(model: AppViewModel, dial: (String) -> Unit) {
    when (model.screen) {
        Screen.HOME -> Home(model)
        Screen.ALERT -> {
            BackHandler(enabled = !model.current.urgent) { model.goHome() }
            Alert(model, dial)
        }
        Screen.GUIDE -> {
            BackHandler { model.goHome() }
            Guide(model)
        }
        Screen.DONE -> {
            BackHandler { model.goHome() }
            Done(model)
        }
        Screen.RECORDS -> {
            BackHandler { model.goHome() }
            Records(model)
        }
        Screen.CATALOG -> {
            BackHandler { model.goHome() }
            Catalog(model)
        }
    }
}

@Composable
private fun Home(model: AppViewModel) {
    val c = LocalPalette.current
    Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 28.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("차근차근", fontSize = 54.sp, fontWeight = FontWeight.Bold, color = c.ink)
                Text("차를 몰라도 차근차근", fontSize = 30.sp, color = c.accent)
            }
            OutlinedButton(onClick = model::openRecords, modifier = Modifier.height(72.dp)) {
                Text("정비소 기록", fontSize = 30.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        StatusRow("차량 연결", if (model.connected) "연결됨" else "연결 안 됨 (시연 모드)", model.connected)
        val active = model.active
        if (active.isEmpty()) {
            StatusRow("경고", model.homeNotice ?: "지금 확인할 경고가 없어요", true)
        } else {
            active.take(MAX_HOME_WARNINGS).forEach { item ->
                StatusRow("경고", "${item.name} · 눌러서 보기", false, onClick = { model.open(item) })
            }
            if (active.size > MAX_HOME_WARNINGS) {
                Text("그 밖에 ${active.size - MAX_HOME_WARNINGS}개", fontSize = 27.sp, color = c.muted)
            }
            model.homeNotice?.let { Text(it, fontSize = 27.sp, color = c.ok) }
        }
        Spacer(Modifier.weight(1f))
        if (BuildConfig.DEBUG) DemoPanel(model)
    }
}

/** 시연 빌드에서만 보이는 상황 버튼 */
@Composable
private fun DemoPanel(model: AppViewModel) {
    val c = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("상황 시연", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = c.muted, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = model::openCatalog) { Text("전체 경고 시나리오", fontSize = 24.sp) }
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        CareKind.entries.forEach { kind ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(kind.label, fontSize = 27.sp, color = c.accent)
                CareItems.representative.filter { it.kind == kind }.forEach { item ->
                    OutlinedButton(
                        onClick = { model.demo(item) },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(item.situation, fontSize = 24.sp, lineHeight = 32.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String, good: Boolean, onClick: (() -> Unit)? = null) {
    val c = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(if (good) c.okSoft else c.accentSoft).padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 32.sp, color = c.ink, modifier = Modifier.width(200.dp))
        Text(value, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = if (good) c.ok else c.accent)
    }
}

@Composable
private fun Alert(model: AppViewModel, dial: (String) -> Unit) {
    val c = LocalPalette.current
    val item = model.current
    val main = if (item.urgent) c.danger else c.accent
    Column(
        Modifier.fillMaxSize().background(if (item.urgent) c.dangerSoft else c.accentSoft)
            .verticalScroll(rememberScrollState()).padding(48.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        // 상황 문구는 시연용이라 실제 신호에는 경고 이름만 보여 준다
        Text(if (model.isDemo) item.situation else item.name, fontSize = 27.sp, color = c.muted)
        Spacer(Modifier.height(12.dp))
        Text(item.alertTitle, fontSize = 59.sp, lineHeight = 70.sp, fontWeight = FontWeight.Bold, color = main)
        Spacer(Modifier.height(16.dp))
        Text(item.alertBody, fontSize = 35.sp, color = c.ink, lineHeight = 51.sp)
        if (item.urgent) {
            Spacer(Modifier.height(12.dp))
            Text("고속도로에서는 도로공사 1588-2504, 위험하면 119에 연락하세요.", fontSize = 30.sp, color = c.ink)
        }
        if (item.kind == CareKind.HAND_OFF) {
            Spacer(Modifier.height(16.dp))
            Text("정비소 기록에 남겼어요.", fontSize = 27.sp, color = c.muted)
        }
        if (item.kind == CareKind.QUICK_FIX && !model.isDemo) {
            Spacer(Modifier.height(16.dp))
            Text("경고가 꺼지면 이 화면이 완료로 바뀌어요.", fontSize = 27.sp, color = c.muted)
        }
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            when (item.kind) {
                CareKind.SELF_GUIDE -> MainButton(item.startLabel, main, model::startGuide)
                CareKind.QUICK_FIX -> if (model.isDemo) {
                    MainButton(item.demoResolveLabel.ifEmpty { "시연: 해결했어요" }, main, model::resolveDemo)
                }
                CareKind.HAND_OFF -> MainButton("확인했어요", main, model::confirm)
            }
            if (item.urgent) {
                SubButton("119 전화") { dial("119") }
                SubButton("도로공사 전화") { dial("15882504") }
            }
            if (item.kind != CareKind.HAND_OFF) SubButton("나중에", model::goHome)
        }
    }
}

@Composable
private fun MainButton(label: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(onClick = onClick, modifier = modifier.height(72.dp), colors = ButtonDefaults.buttonColors(containerColor = color)) {
        Text(label, fontSize = 32.sp, color = LocalPalette.current.paper)
    }
}

@Composable
private fun SubButton(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.height(72.dp)) { Text(label, fontSize = 32.sp) }
}

@Composable
private fun Guide(model: AppViewModel) {
    val c = LocalPalette.current
    val steps = model.current.steps
    val index = model.guideStep
    val step = steps[index]
    Row(Modifier.fillMaxSize().padding(40.dp), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
        StepIllustration(
            art = step.art,
            colors = ArtColors(line = c.ink, muted = c.muted, accent = c.accent, accentSoft = c.accentSoft, bg = c.paper),
            modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(c.photo).padding(20.dp),
        )
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${index + 1} / ${steps.size}", fontSize = 27.sp, color = c.muted, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = model::goHome) { Text("그만하기", fontSize = 27.sp) }
            }
            Spacer(Modifier.height(8.dp))
            Text(step.title, fontSize = 49.sp, fontWeight = FontWeight.Bold, color = c.ink)
            Spacer(Modifier.height(20.dp))
            Text(step.body, fontSize = 35.sp, color = c.ink, lineHeight = 54.sp)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(
                    onClick = model::previousStep,
                    enabled = index > 0,
                    modifier = Modifier.height(72.dp),
                ) { Text("이전", fontSize = 32.sp) }
                SubButton("다시 듣기", model::repeatStep)
                MainButton(
                    label = if (index < steps.lastIndex) "다음" else "다 했어요",
                    color = c.accent,
                    onClick = model::nextStep,
                    modifier = Modifier.width(200.dp),
                )
            }
        }
    }
}

@Composable
private fun Done(model: AppViewModel) {
    val c = LocalPalette.current
    Column(
        Modifier.fillMaxSize().background(c.okSoft).padding(48.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("다 됐어요!", fontSize = 59.sp, fontWeight = FontWeight.Bold, color = c.ok)
        Spacer(Modifier.height(16.dp))
        Text(model.doneMessage, fontSize = 35.sp, color = c.ink, lineHeight = 51.sp)
        Spacer(Modifier.height(40.dp))
        MainButton("처음으로", c.ok, model::goHome, Modifier.width(240.dp))
    }
}

/** 정비소에 보여 줄 기록 */
@Composable
private fun Records(model: AppViewModel) {
    val c = LocalPalette.current
    val format = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.KOREA)
    Column(Modifier.fillMaxSize().padding(48.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("정비소 기록", fontSize = 49.sp, fontWeight = FontWeight.Bold, color = c.ink, modifier = Modifier.weight(1f))
            SubButton("처음으로", model::goHome)
        }
        Text("정비소에 이 화면을 보여 주세요.", fontSize = 30.sp, color = c.muted)
        Spacer(Modifier.height(20.dp))
        if (model.records.isEmpty()) {
            Text("아직 기록이 없어요.", fontSize = 32.sp, color = c.muted)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(model.records) { r ->
                // 값이 0 이면 못 읽은 것으로 보고 적지 않는다
                val km = r.km?.takeIf { it > 0f }?.let { " · 주행거리 %,.0f km".format(it) }.orEmpty()
                val demo = if (r.demo) " (시연)" else ""
                Text(
                    "${format.format(Date(r.time))}  ${r.name} ${if (r.turnedOn) "켜짐" else "꺼짐"}$km$demo",
                    fontSize = 30.sp,
                    color = c.ink,
                )
            }
        }
    }
}

/** 시연 빌드에서 모든 경고 시나리오를 눌러 보는 목록. 사용자용 경고등 사전이 아니다. */
@Composable
private fun Catalog(model: AppViewModel) {
    val c = LocalPalette.current
    Column(Modifier.fillMaxSize().padding(48.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("전체 경고 시나리오 (시연)", fontSize = 42.sp, fontWeight = FontWeight.Bold, color = c.ink, modifier = Modifier.weight(1f))
            SubButton("처음으로", model::goHome)
        }
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CareKind.entries.forEach { kind ->
                item(kind) { Text(kind.label, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = c.accent, modifier = Modifier.padding(top = 14.dp)) }
                items(CareItems.all.filter { it.kind == kind }.sortedBy { it.priority }, key = { it.id }) { item ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { model.demo(item) }
                            .background(if (item.urgent) c.dangerSoft else c.photo).padding(horizontal = 20.dp, vertical = 14.dp),
                    ) {
                        Text(item.name, fontSize = 30.sp, color = if (item.urgent) c.danger else c.ink)
                    }
                }
            }
        }
    }
}

private const val MAX_HOME_WARNINGS = 3
