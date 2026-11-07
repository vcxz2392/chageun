package dev.chageun

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * 안내 단계 그림. 실제 차 사진 대신 쓰는 선 그림이고, 어느 차종에서나 같은 모양인 부분만 그린다.
 * 차종별 사진이 생기면 [GuideStep.art] 대신 사진을 보여 주면 된다.
 */
enum class StepArt { PARK, HOOD_LEVER, HOOD_LATCH, WASHER_CAP, POUR, CLOSE_HOOD, TIRE_CHECK, DOOR_STICKER, AIR_PUMP, INFLATE, VALVE_CAP }

/** 그림 색. 화면 낮·밤 색을 그대로 받는다. */
class ArtColors(val line: Color, val muted: Color, val accent: Color, val accentSoft: Color, val bg: Color)

@Composable
fun StepIllustration(art: StepArt, colors: ArtColors, modifier: Modifier = Modifier) {
    val text = rememberTextMeasurer()
    Canvas(modifier) {
        // 400 x 300 좌표로 그리고 화면 크기에 맞춰 늘린다
        val s = min(size.width / W, size.height / H)
        translate((size.width - W * s) / 2, (size.height - H * s) / 2) {
            withTransform({ scale(s, s, pivot = Offset.Zero) }) {
                Pen(this, colors, text).draw(art)
            }
        }
    }
}

private const val W = 400f
private const val H = 300f

private class Pen(val d: DrawScope, val c: ArtColors, val tm: TextMeasurer) {
    val thick = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val thin = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun draw(art: StepArt) = when (art) {
        StepArt.PARK -> park()
        StepArt.HOOD_LEVER -> hoodLever()
        StepArt.HOOD_LATCH -> hoodLatch()
        StepArt.WASHER_CAP -> washerCap()
        StepArt.POUR -> pour()
        StepArt.CLOSE_HOOD -> closeHood()
        StepArt.TIRE_CHECK -> tireCheck()
        StepArt.DOOR_STICKER -> doorSticker()
        StepArt.AIR_PUMP -> airPump()
        StepArt.INFLATE -> inflate()
        StepArt.VALVE_CAP -> valveCap()
    }

    // ---- 그리기 도구 ----

    fun label(t: String, x: Float, y: Float, color: Color = c.line, size: Int = 20, bold: Boolean = false) {
        val r = tm.measure(t, TextStyle(fontSize = size.sp, color = color, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal))
        // 글자 크기를 그림 좌표(400x300) 기준으로 맞춘다: size 1 = 0.62 칸
        val k = 0.62f / (d.density * d.fontScale)
        d.withTransform({ scale(k, k, pivot = Offset(x, y)) }) {
            drawText(r, topLeft = Offset(x - r.size.width / 2f, y - r.size.height / 2f))
        }
    }

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = c.line, st: Stroke = thick) =
        d.drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = st.width, cap = StrokeCap.Round)

    fun box(x: Float, y: Float, w: Float, h: Float, r: Float = 12f, fill: Color? = null, stroke: Color? = c.line, st: Stroke = thick) {
        if (fill != null) d.drawRoundRect(fill, Offset(x, y), Size(w, h), CornerRadius(r))
        if (stroke != null) d.drawRoundRect(stroke, Offset(x, y), Size(w, h), CornerRadius(r), style = st)
    }

    fun circle(x: Float, y: Float, r: Float, fill: Color? = null, stroke: Color? = c.line, st: Stroke = thick) {
        if (fill != null) d.drawCircle(fill, r, Offset(x, y))
        if (stroke != null) d.drawCircle(stroke, r, Offset(x, y), style = st)
    }

    fun path(fill: Color? = null, stroke: Color? = c.line, st: Stroke = thick, build: Path.() -> Unit) {
        val p = Path().apply(build)
        if (fill != null) d.drawPath(p, fill)
        if (stroke != null) d.drawPath(p, stroke, style = st)
    }

    /** 끝에 화살촉이 달린 강조 화살표 */
    fun arrow(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = c.accent) {
        line(x1, y1, x2, y2, color, Stroke(7f))
        val a = kotlin.math.atan2(y2 - y1, x2 - x1)
        val l = 18f
        path(fill = color, stroke = null) {
            moveTo(x2 + cos(a) * 4, y2 + sin(a) * 4)
            lineTo(x2 - cos(a - 0.5f) * l, y2 - sin(a - 0.5f) * l)
            lineTo(x2 - cos(a + 0.5f) * l, y2 - sin(a + 0.5f) * l)
            close()
        }
    }

    /** 앞유리에 물 뿌리는 워셔액 표시 */
    fun washerSymbol(x: Float, y: Float, k: Float, color: Color) {
        path(stroke = color, st = Stroke(4f / k * 0.9f, cap = StrokeCap.Round)) {
            moveTo(x - 18 * k, y + 10 * k)
            quadraticBezierTo(x, y - 14 * k, x + 18 * k, y + 10 * k)
        }
        for (i in -1..1) {
            line(x + i * 8 * k, y + 2 * k, x + i * 12 * k, y - 10 * k, color, Stroke(3f))
        }
    }

    // ---- 장면 ----

    fun park() {
        // 변속 표시: P R N D 중 P 강조
        box(60f, 50f, 110f, 200f, 20f, fill = c.bg)
        listOf("P", "R", "N", "D").forEachIndexed { i, g ->
            val y = 85f + i * 44
            if (g == "P") circle(115f, y, 20f, fill = c.accent, stroke = null)
            label(g, 115f, y, if (g == "P") c.bg else c.muted, 34, bold = true)
        }
        label("P로 바꾸기", 115f, 275f, c.line, 30, bold = true)
        // 전자식 주차 브레이크 표시 (P)
        circle(290f, 140f, 46f, fill = c.accentSoft, stroke = c.accent)
        label("P", 290f, 140f, c.accent, 48, bold = true)
        for (side in listOf(-1f, 1f)) {
            path(stroke = c.accent, st = Stroke(6f, cap = StrokeCap.Round)) {
                arcTo(
                    androidx.compose.ui.geometry.Rect(290f - 66, 140f - 66, 290f + 66, 140f + 66),
                    if (side < 0) 140f else -40f, 80f, true,
                )
            }
        }
        label("주차 브레이크", 290f, 240f, c.line, 30, bold = true)
    }

    fun hoodLever() {
        // 운전석 발밑: 문 쪽 벽, 바닥, 왼쪽 아래 레버
        path(fill = c.bg) {
            moveTo(40f, 40f); lineTo(140f, 70f); lineTo(140f, 270f); lineTo(40f, 270f); close()
        }
        line(40f, 40f, 140f, 70f); line(140f, 70f, 140f, 270f); line(140f, 270f, 380f, 270f)
        label("운전석 문 쪽", 90f, 30f, c.muted, 22)
        // 페달 둘
        box(250f, 170f, 34f, 70f, 8f, stroke = c.muted, st = thin)
        box(300f, 180f, 30f, 60f, 8f, stroke = c.muted, st = thin)
        label("페달", 290f, 258f, c.muted, 22)
        // 레버 (보닛 그림)
        box(150f, 150f, 64f, 40f, 10f, fill = c.accentSoft, stroke = c.accent)
        path(stroke = c.accent, st = Stroke(3f)) {
            moveTo(160f, 178f); lineTo(170f, 162f); lineTo(194f, 162f); lineTo(204f, 178f); close()
        }
        arrow(215f, 120f, 270f, 100f)
        label("당기기", 300f, 88f, c.accent, 30, bold = true)
        label("보닛 그림 레버", 182f, 210f, c.line, 26, bold = true)
    }

    fun hoodLatch() {
        // 차 앞모습: 살짝 뜬 보닛 아래 틈 가운데 레버
        path(fill = c.bg) {
            moveTo(40f, 110f); quadraticBezierTo(200f, 60f, 360f, 110f); lineTo(360f, 130f); lineTo(40f, 130f); close()
        }
        path { moveTo(40f, 110f); quadraticBezierTo(200f, 60f, 360f, 110f) }
        line(40f, 110f, 40f, 130f); line(360f, 110f, 360f, 130f)
        // 차체
        path(stroke = c.muted) {
            moveTo(30f, 160f); lineTo(370f, 160f); lineTo(370f, 250f); lineTo(30f, 250f); close()
        }
        box(130f, 180f, 140f, 50f, 10f, stroke = c.muted, st = thin)
        label("틈", 70f, 145f, c.muted, 22)
        // 틈 사이 가운데 레버
        box(185f, 136f, 30f, 18f, 4f, fill = c.accentSoft, stroke = c.accent, st = thin)
        arrow(200f, 136f, 200f, 70f)
        label("가운데 레버를 위로", 200f, 40f, c.accent, 30, bold = true)
        label("누른 채 보닛 들기", 200f, 275f, c.line, 26)
    }

    fun washerCap() {
        // 엔진룸 위에서 본 모습
        box(30f, 30f, 340f, 240f, 24f, fill = c.bg)
        box(140f, 90f, 140f, 110f, 14f, stroke = c.muted, st = thin)
        label("엔진", 210f, 145f, c.muted, 24)
        // 열지 말 뚜껑 둘
        for ((x, y, t) in listOf(Triple(320f, 80f, "엔진오일"), Triple(320f, 220f, "냉각수"))) {
            circle(x, y, 20f, stroke = c.muted, st = thin)
            line(x - 12, y - 12, x + 12, y + 12, c.muted, thin)
            line(x - 12, y + 12, x + 12, y - 12, c.muted, thin)
            label(t, x, y + 34, c.muted, 20)
        }
        // 워셔액 뚜껑
        circle(80f, 220f, 32f, fill = c.accentSoft, stroke = c.accent)
        washerSymbol(80f, 222f, 1f, c.accent)
        label("워셔액", 80f, 150f, c.accent, 32, bold = true)
        arrow(80f, 165f, 80f, 183f)
    }

    fun pour() {
        // 주입구
        d.drawOval(c.accentSoft, Offset(150f, 220f), Size(100f, 36f))
        d.drawOval(c.accent, Offset(150f, 220f), Size(100f, 36f), style = thick)
        washerSymbol(200f, 238f, 0.7f, c.accent)
        // 기울인 통과 흐름
        d.rotate(-35f, pivot = Offset(270f, 90f)) {
            drawRoundRect(c.bg, Offset(220f, 40f), Size(110f, 140f), CornerRadius(18f))
            drawRoundRect(c.line, Offset(220f, 40f), Size(110f, 140f), CornerRadius(18f), style = thick)
            drawRoundRect(c.line, Offset(240f, 20f), Size(30f, 24f), CornerRadius(6f), style = thick)
        }
        path(stroke = c.accent, st = Stroke(6f, cap = StrokeCap.Round)) {
            moveTo(205f, 75f); quadraticBezierTo(190f, 140f, 200f, 220f)
        }
        label("자동차용 워셔액", 300f, 200f, c.line, 28, bold = true)
        label("냉각수·부동액 X", 300f, 232f, c.accent, 24)
    }

    fun closeHood() {
        // 옆모습: 열린 보닛을 내리는 화살표
        path(stroke = c.muted) {
            moveTo(30f, 220f); lineTo(30f, 180f); lineTo(150f, 170f); lineTo(230f, 110f); lineTo(340f, 110f)
            lineTo(380f, 170f); lineTo(380f, 220f)
        }
        circle(90f, 225f, 26f, stroke = c.line); circle(310f, 225f, 26f, stroke = c.line)
        line(30f, 225f, 64f, 225f, c.muted); line(116f, 225f, 284f, 225f, c.muted)
        // 열린 보닛
        line(150f, 170f, 60f, 70f, c.accent, Stroke(7f, cap = StrokeCap.Round))
        line(60f, 70f, 30f, 175f, c.muted, thin)
        path(stroke = c.accent, st = Stroke(5f, cap = StrokeCap.Round)) {
            moveTo(40f, 55f); quadraticBezierTo(0f, 110f, 22f, 160f)
        }
        arrow(22f, 140f, 26f, 165f)
        label("내려서 아래로 밀기", 260f, 60f, c.accent, 30, bold = true)
        label("살짝 들어 확인", 260f, 92f, c.line, 24)
    }

    fun tireCheck() {
        circle(170f, 160f, 110f, fill = c.bg, stroke = c.line, st = Stroke(10f))
        circle(170f, 160f, 60f, stroke = c.muted)
        for (i in 0 until 5) {
            val a = Math.toRadians(i * 72.0 - 90).toFloat()
            line(170f + cos(a) * 18, 160f + sin(a) * 18, 170f + cos(a) * 56, 160f + sin(a) * 56, c.muted, thin)
        }
        line(40f, 272f, 300f, 272f, c.muted)
        // 돋보기
        circle(320f, 110f, 40f, fill = c.accentSoft, stroke = c.accent)
        line(348f, 138f, 380f, 172f, c.accent, Stroke(10f, cap = StrokeCap.Round))
        label("찢어짐·주저앉음", 320f, 210f, c.accent, 26, bold = true)
        label("있으면 긴급출동", 320f, 240f, c.line, 24)
    }

    fun doorSticker() {
        // 열린 운전석 문틀
        box(60f, 30f, 120f, 250f, 10f, fill = c.bg)
        label("문틀", 120f, 265f, c.muted, 22)
        path(stroke = c.muted) { moveTo(200f, 30f); lineTo(360f, 60f); lineTo(360f, 260f); lineTo(200f, 280f) }
        label("열린 문", 290f, 160f, c.muted, 22)
        // 스티커
        box(80f, 110f, 80f, 90f, 6f, fill = c.accentSoft, stroke = c.accent)
        for (i in 0..3) line(92f, 130f + i * 18, 148f - (i % 2) * 14, 130f + i * 18, c.accent, thin)
        arrow(240f, 130f, 170f, 150f)
        label("적정 공기압 스티커", 290f, 110f, c.accent, 28, bold = true)
    }

    fun airPump() {
        box(130f, 40f, 140f, 220f, 18f, fill = c.bg)
        box(150f, 60f, 100f, 60f, 8f, fill = c.accentSoft, stroke = c.accent)
        label("숫자", 200f, 90f, c.accent, 30, bold = true)
        circle(175f, 150f, 12f, stroke = c.line, st = thin); circle(225f, 150f, 12f, stroke = c.line, st = thin)
        label("−", 175f, 150f, c.line, 22, bold = true); label("+", 225f, 150f, c.line, 22, bold = true)
        // 호스
        path(stroke = c.line) {
            moveTo(270f, 200f); cubicTo(360f, 200f, 360f, 280f, 300f, 270f); lineTo(330f, 250f)
        }
        label("주유소·세차장 공기 주입기", 200f, 285f, c.line, 24)
    }

    fun inflate() {
        // 휠 일부와 밸브
        path(fill = c.bg) { moveTo(30f, 300f); quadraticBezierTo(30f, 120f, 210f, 110f); lineTo(210f, 300f); close() }
        path { moveTo(30f, 300f); quadraticBezierTo(30f, 120f, 210f, 110f) }
        box(150f, 130f, 22f, 60f, 6f, fill = c.accentSoft, stroke = c.accent)
        label("밸브", 120f, 160f, c.accent, 24, bold = true)
        // 주입기 입구
        d.rotate(20f, pivot = Offset(250f, 90f)) {
            drawRoundRect(c.line, Offset(140f, 70f), Size(70f, 34f), CornerRadius(8f), style = thick)
        }
        path(stroke = c.line) { moveTo(215f, 85f); cubicTo(300f, 60f, 330f, 140f, 380f, 120f) }
        arrow(260f, 40f, 190f, 110f)
        label("꾹 눌러 끼우기", 300f, 40f, c.accent, 28, bold = true)
        label("스티커 숫자에 맞춤", 300f, 200f, c.line, 24)
    }

    fun valveCap() {
        box(180f, 150f, 40f, 130f, 8f, fill = c.bg)
        box(170f, 80f, 60f, 70f, 12f, fill = c.accentSoft, stroke = c.accent)
        for (i in 0..3) line(180f + i * 13, 90f, 180f + i * 13, 140f, c.accent, thin)
        path(stroke = c.accent, st = Stroke(6f, cap = StrokeCap.Round)) {
            arcTo(androidx.compose.ui.geometry.Rect(130f, 60f, 270f, 170f), 200f, 140f, true)
        }
        arrow(255f, 80f, 262f, 95f)
        label("고무 캡 돌려 끼우기", 200f, 35f, c.accent, 28, bold = true)
        label("네 바퀴 모두", 300f, 220f, c.line, 24)
    }

}
