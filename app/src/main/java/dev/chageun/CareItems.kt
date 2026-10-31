package dev.chageun

import ai.pleos.playground.vehicle.constant.telltale.TelltaleType

/** 안내 한 단계. photo 는 차종별 사진 자리(사진을 받으면 drawable 로 교체). */
data class GuideStep(
    val title: String,
    val body: String,
    val voice: String,
    val photo: String,
)

/** 경고를 받았을 때 운전자가 할 수 있는 대응의 세 갈래. */
enum class CareKind(val label: String) {
    /** 단계별 안내를 따라 직접 끝낸다 */
    SELF_GUIDE("직접 끝낼 수 있어요"),

    /** 한 가지만 하면 바로 해결되고, 경고가 꺼지면 끝난다 */
    QUICK_FIX("지금 바로 해결"),

    /** 직접 조치하지 않고 차량 진단·서비스센터로 넘기고 기록만 남긴다 */
    HAND_OFF("직접 건드리면 안 돼요"),
}

/**
 * 경고 하나에 대한 대응 내용. 항목을 늘릴 때는 [CareItems] 에 데이터만 추가한다.
 * 문구는 GV70 오너스 매뉴얼과 대조했고, 위치·색·시간은 GV70 사진을 찍은 뒤 확정한다.
 */
data class CareItem(
    val id: String,
    val kind: CareKind,
    /** 차 경고등과 연결되는 항목이면 그 종류, 차 값을 받을 수 없으면 null */
    val telltale: TelltaleType?,
    val name: String,
    /** 시연 버튼에 보여 줄 상황 */
    val situation: String,
    val alertTitle: String,
    val alertBody: String,
    val alertVoice: String,
    val startLabel: String = "",
    val steps: List<GuideStep> = emptyList(),
    val demoResolveLabel: String = "",
    val doneBody: String = "",
    /** 계속 달리면 위험해 바로 세워야 하는 경고. 어떤 화면에 있어도 먼저 띄운다. */
    val urgent: Boolean = false,
) {
    /** 동시에 켜졌을 때 먼저 보여 줄 순서. 작을수록 먼저. */
    val priority: Int
        get() = when {
            urgent -> 0
            kind == CareKind.HAND_OFF -> 1
            kind == CareKind.SELF_GUIDE -> 2
            else -> 3
        }
}

object CareItems {
    val washer = CareItem(
        id = "washer_fluid",
        kind = CareKind.SELF_GUIDE,
        telltale = null,
        name = "워셔액 부족",
        situation = "유리를 닦으려는데 워셔액이 안 나와요",
        alertTitle = "워셔액이 부족해요",
        alertBody = "지금 바로 멈출 필요는 없어요.\n차를 세운 뒤 5분이면 직접 채울 수 있어요.",
        alertVoice = "워셔액이 부족해요. 차를 세운 뒤 5분이면 직접 채울 수 있어요.",
        startLabel = "직접 채우는 법 보기",
        doneBody = "워셔액을 직접 채웠어요. 계기판의 워셔액 경고가 꺼졌는지 확인해 보세요.",
        steps = listOf(
            GuideStep(
                title = "차 세우기",
                body = "평평한 곳에 세우고 P로 바꾼 뒤 주차 브레이크를 걸어 주세요. 시동을 끄고, 방금 달렸다면 엔진이 식을 때까지 기다리세요.",
                voice = "평평한 곳에 세우고, P로 바꾼 뒤 주차 브레이크를 걸고 시동을 꺼 주세요.",
                photo = "차 세우기 (GV70 사진 자리)",
            ),
            GuideStep(
                title = "보닛(후드) 레버 당기기",
                body = "운전석 발밑 왼쪽에 보닛 그림이 있는 레버가 있어요. 당기면 보닛이 살짝 올라와요.",
                voice = "운전석 발밑 왼쪽에 있는 보닛 레버를 당겨 주세요.",
                photo = "보닛 레버 (GV70 사진 자리)",
            ),
            GuideStep(
                title = "보닛 열기",
                body = "보닛을 살짝 들고, 가운데 안쪽 레버를 위로 누른 채 들어 올리세요. 중간쯤 올리면 저절로 열려요.",
                voice = "보닛을 살짝 들고, 가운데 안쪽 레버를 위로 누른 채 들어 올려 주세요.",
                photo = "2차 열림 레버 (GV70 사진 자리)",
            ),
            GuideStep(
                title = "워셔액 뚜껑 찾기",
                body = "물 뿌리는 그림이 있는 뚜껑이 워셔액 주입구예요. 다른 뚜껑(엔진오일·냉각수)은 열지 마세요.",
                voice = "물 뿌리는 그림이 있는 뚜껑을 찾아 열어 주세요.",
                photo = "워셔액 뚜껑 (GV70 사진 자리)",
            ),
            GuideStep(
                title = "워셔액 붓기",
                body = "자동차용 워셔액을 부어 주세요. 겨울에는 겨울용을 쓰세요. 냉각수나 부동액을 넣으면 안 돼요.",
                voice = "자동차용 워셔액을 부어 주세요. 냉각수나 부동액을 넣으면 안 돼요.",
                photo = "워셔액 붓는 모습 (GV70 사진 자리)",
            ),
            GuideStep(
                title = "마무리",
                body = "뚜껑을 닫고 장갑·걸레가 없는지 본 뒤 보닛을 내려 아래로 밀어 닫으세요. 살짝 들어 봐서 안 열리면 끝이에요.",
                voice = "뚜껑을 닫고 보닛을 내려 아래로 밀어 닫아 주세요. 살짝 들어 봐서 안 열리면 끝이에요.",
                photo = "보닛 닫기 (GV70 사진 자리)",
            ),
        ),
    )

    val tire = CareItem(
        id = "tire_pressure",
        kind = CareKind.SELF_GUIDE,
        telltale = TelltaleType.TPMS,
        name = "타이어 공기압 부족",
        situation = "날이 추워진 아침, 출발 전에 경고등이 켜졌어요",
        alertTitle = "타이어 공기압이 낮아요",
        alertBody = "속도를 줄이고 급커브를 피해 안전한 곳에 세우세요.\n타이어가 멀쩡해 보이면 식은 뒤 직접 맞출 수 있어요. 망설여지면 서비스센터로 가세요.",
        alertVoice = "타이어 공기압이 낮아요. 속도를 줄이고 안전한 곳에 세워 주세요.",
        startLabel = "직접 넣는 법 보기",
        doneBody = "네 바퀴 공기압을 맞췄어요. 경고가 계속 켜져 있으면 서비스센터에서 점검받으세요.",
        steps = listOf(
            GuideStep(
                title = "타이어 살펴보기",
                body = "네 바퀴를 눈으로 보세요. 눈에 띄게 주저앉았거나 찢어졌다면 여기서 멈추고 보험사 긴급출동을 부르세요.",
                voice = "네 바퀴를 살펴봐 주세요. 주저앉았거나 찢어졌다면 긴급출동을 불러 주세요.",
                photo = "타이어 살펴보기 (GV70 사진 자리)",
            ),
            GuideStep(
                title = "적정 공기압 확인",
                body = "운전석 문을 열면 문틀에 스티커가 있어요. 타이어가 식었을 때 기준의 적정 공기압이 적혀 있고, 앞뒤 숫자가 다를 수 있어요.",
                voice = "운전석 문틀 스티커에서 적정 공기압 숫자를 확인해 주세요.",
                photo = "운전석 문틀 스티커 (GV70 사진 자리)",
            ),
            GuideStep(
                title = "공기 주입기 찾기",
                body = "가까운 주유소나 세차장에 공기 주입기가 있어요. 주행 직후면 숫자가 높게 나오니, 멀리 달린 뒤라면 서비스센터에 물어보세요.",
                voice = "가까운 주유소나 세차장의 공기 주입기로 가 주세요.",
                photo = "공기 주입기 (사진 자리)",
            ),
            GuideStep(
                title = "공기 넣기",
                body = "타이어의 작은 고무 캡을 돌려 빼고, 주입기에 스티커 숫자를 맞춘 뒤 입구를 꾹 눌러 끼우세요.",
                voice = "고무 캡을 빼고, 스티커 숫자에 맞춰 공기를 넣어 주세요.",
                photo = "공기 넣는 모습 (사진 자리)",
            ),
            GuideStep(
                title = "마무리",
                body = "고무 캡을 다시 돌려 끼우세요. 나머지 바퀴도 각자 스티커 숫자에 맞춰 주세요.",
                voice = "고무 캡을 다시 끼우고, 나머지 바퀴도 똑같이 맞춰 주세요.",
                photo = "고무 캡 닫기 (사진 자리)",
            ),
        ),
    )

    val seatBelt = CareItem(
        id = "seat_belt",
        kind = CareKind.QUICK_FIX,
        telltale = TelltaleType.SEAT_BELT,
        name = "안전벨트 미착용",
        situation = "시동을 걸었는데 벨트 맨 사람 모양 경고등이 켜졌어요",
        alertTitle = "안전벨트를 매 주세요",
        alertBody = "벨트를 맨 사람 모양 경고등은 안전벨트를 안 맸다는 뜻이에요.\n달리는 중이면 안전한 곳에 세운 뒤 매 주세요.",
        alertVoice = "안전벨트를 매 주세요. 달리는 중이면 안전한 곳에 세운 뒤 매 주세요.",
        demoResolveLabel = "시연: 안전벨트 맸어요",
        doneBody = "안전벨트 경고가 꺼졌어요.",
    )

    val fuel = CareItem(
        id = "low_fuel",
        kind = CareKind.QUICK_FIX,
        telltale = TelltaleType.LOW_FUEL,
        name = "연료 부족",
        situation = "차를 세웠는데 주유기 모양 경고등이 켜져 있어요",
        alertTitle = "연료가 얼마 안 남았어요",
        alertBody = "주유기 모양 경고등은 연료를 곧바로 넣으라는 뜻이에요.\n가까운 주유소에 들러 주세요.",
        alertVoice = "연료가 얼마 안 남았어요. 가까운 주유소에 들러 주세요.",
        demoResolveLabel = "시연: 주유했어요",
        doneBody = "연료 경고가 꺼졌어요.",
    )

    val engine = CareItem(
        id = "engine",
        kind = CareKind.HAND_OFF,
        telltale = TelltaleType.ENGINE,
        name = "엔진 경고등",
        situation = "차를 세웠는데 엔진 모양 경고등이 켜져 있어요",
        alertTitle = "직접 조치할 일이 아니에요",
        alertBody = "서비스센터에서 가능한 한 빨리 점검받으세요.\n기록해 둘게요. 시동이 안 걸리면 견인을 부르세요.",
        alertVoice = "직접 조치할 일이 아니에요. 가능한 한 빨리 서비스센터에서 점검받아 주세요.",
    )

    /** 같은 경고등이라도 깜빡임·색·동시 점등에 따라 고장으로 넘기는 경우 */
    private fun fault(id: String, name: String) = CareItem(
        id = id,
        kind = CareKind.HAND_OFF,
        telltale = null,
        name = "$name 이상",
        situation = "$name 이상",
        alertTitle = "직접 조치할 일이 아니에요",
        alertBody = "${name}에 이상이 있을 수 있어요.\n서비스센터에서 점검받으세요. 기록해 둘게요.",
        alertVoice = "$name 점검이 필요할 수 있어요. 서비스센터에 문의해 주세요.",
    )

    val tpmsFault = fault("tpms_fault", "타이어 공기압 감지 장치")
    val escFault = fault("esc_fault", "차체 자세 제어 장치")
    val autoHoldFault = fault("auto_hold_fault", "자동 정차 장치")
    val dbcFault = fault("dbc_fault", "경사로 저속 주행 장치")
    val fcaFault = fault("fca_fault", "전방 안전 장치")
    val lkaFault = fault("lka_fault", "차로 안전 장치")
    val attentionFault = fault("attention_fault", "부주의 운전 경고 장치")
    val preheatFault = fault("preheat_fault", "예열 장치").copy(
        alertBody = "예열 장치에 이상이 있을 수 있어요.\n그대로 두면 위험할 수 있으니 바로 서비스센터에 문의하세요.",
    )
    val ebd = CareItem(
        id = "ebd",
        kind = CareKind.HAND_OFF,
        telltale = null,
        name = "브레이크 배분 장치(EBD) 이상",
        situation = "ABS와 브레이크 경고등이 함께 켜졌어요",
        alertTitle = "브레이크 점검이 바로 필요해요",
        alertBody = "빨리 달리거나 급제동하지 마세요.\n안전한 곳에 세우고 서비스센터에 연락하세요.",
        alertVoice = "브레이크 점검이 바로 필요해요. 급제동을 피해 안전한 곳에 세우고 연락해 주세요.",
        urgent = true,
    )
    private val variants = listOf(tpmsFault, escFault, autoHoldFault, dbcFault, fcaFault, lkaFault, attentionFault, preheatFault, ebd)

    /** 대표 상황 5개 + 경고등별 시나리오 + 상태에 따라 갈리는 경우 */
    val all: List<CareItem> = listOf(washer, tire, seatBelt, fuel, engine) + telltaleScenarios + variants

    /** 홈의 대표 시연 항목 */
    val representative: List<CareItem> = listOf(
        washer,
        tire,
        seatBelt,
        fuel,
        engine,
        all.first { it.telltale == TelltaleType.ENGINE_OIL_PRESSURE }.copy(
            situation = "차를 세웠는데 빨간 오일 경고등이 켜져 있어요",
        ),
    )

    /** Gleo 음성 명령이 부를 수 있는 항목 (schema.json 의 enum 과 맞춘다) */
    fun guideById(id: String): CareItem? = all.find { it.id == id && it.kind == CareKind.SELF_GUIDE }

    fun byTelltale(type: TelltaleType): CareItem? = all.find { it.telltale == type }
}
