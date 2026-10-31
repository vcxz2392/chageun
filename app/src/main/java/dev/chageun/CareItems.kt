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
 * 위치·수치 문구는 대부분의 현대·제네시스 차에 공통인 표현만 쓰고, GV70 사진·오너스 매뉴얼과 대조해 확정한다.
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
)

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
                title = "1. 보닛 레버 당기기",
                body = "운전석 발밑 왼쪽에 보닛 그림이 있는 레버가 있어요. 한 번 당기면 보닛이 살짝 올라와요.",
                voice = "운전석 발밑 왼쪽에 있는 보닛 레버를 한 번 당겨 주세요.",
                photo = "보닛 레버 (GV70 사진 자리)",
            ),
            GuideStep(
                title = "2. 보닛 앞 걸쇠 풀기",
                body = "차 앞으로 가서 살짝 열린 보닛 틈에 손을 넣으면 걸쇠가 있어요. 걸쇠를 밀면서 보닛을 들어 올리세요.",
                voice = "차 앞쪽 보닛 틈에 손을 넣고 걸쇠를 밀면서 보닛을 들어 올려 주세요.",
                photo = "보닛 앞 걸쇠 (GV70 사진 자리)",
            ),
            GuideStep(
                title = "3. 워셔액 주입구 찾기",
                body = "물 뿌리는 그림이 있는 파란 뚜껑이 워셔액 주입구예요. 다른 뚜껑(엔진오일·냉각수)은 열지 마세요.",
                voice = "물 뿌리는 그림이 있는 파란 뚜껑을 찾아 열어 주세요.",
                photo = "워셔액 주입구 (GV70 사진 자리)",
            ),
            GuideStep(
                title = "4. 워셔액 붓기",
                body = "편의점·마트에서 파는 자동차용 워셔액을 주입구 입구 가까이까지 부어 주세요. 겨울에는 겨울용(사계절용)을 쓰세요.",
                voice = "자동차용 워셔액을 주입구 가까이까지 부어 주세요.",
                photo = "워셔액 붓는 모습 (GV70 사진 자리)",
            ),
            GuideStep(
                title = "5. 마무리",
                body = "뚜껑을 닫고 보닛을 30cm 정도 높이에서 놓아 닫으세요. 잘 닫혔는지 가볍게 눌러 확인하세요.",
                voice = "뚜껑을 닫고 보닛을 내려 닫아 주세요. 다 됐어요.",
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
        alertBody = "주행 중이면 속도를 줄이고 안전한 곳에 세우세요.\n타이어가 멀쩡해 보이면 공기만 넣어도 돼요.",
        alertVoice = "타이어 공기압이 낮아요. 안전한 곳에 차를 세운 뒤 확인해 주세요.",
        startLabel = "직접 넣는 법 보기",
        doneBody = "네 바퀴 공기압을 맞췄어요. 조금 달리면 경고등이 꺼져요. 계속 켜져 있으면 서비스센터에서 점검받으세요.",
        steps = listOf(
            GuideStep(
                title = "1. 타이어 살펴보기",
                body = "네 바퀴를 눈으로 보세요. 눈에 띄게 주저앉았거나 찢어졌다면 여기서 멈추고 보험사 긴급출동을 부르세요.",
                voice = "네 바퀴를 살펴봐 주세요. 주저앉았거나 찢어졌다면 긴급출동을 불러 주세요.",
                photo = "타이어 살펴보기 (GV70 사진 자리)",
            ),
            GuideStep(
                title = "2. 적정 공기압 확인",
                body = "운전석 문을 열면 문틀에 스티커가 있어요. 거기 적힌 숫자가 내 차의 적정 공기압이에요.",
                voice = "운전석 문틀 스티커에서 적정 공기압 숫자를 확인해 주세요.",
                photo = "운전석 문틀 스티커 (GV70 사진 자리)",
            ),
            GuideStep(
                title = "3. 공기 주입기 찾기",
                body = "가까운 주유소나 세차장에 공기 주입기가 있어요. 직원에게 물어봐도 괜찮아요.",
                voice = "가까운 주유소나 세차장의 공기 주입기로 가 주세요.",
                photo = "공기 주입기 (사진 자리)",
            ),
            GuideStep(
                title = "4. 공기 넣기",
                body = "타이어의 작은 고무 캡을 돌려 빼고, 주입기에 스티커 숫자를 맞춘 뒤 입구를 꾹 눌러 끼우세요.",
                voice = "고무 캡을 빼고, 스티커 숫자에 맞춰 공기를 넣어 주세요.",
                photo = "공기 넣는 모습 (사진 자리)",
            ),
            GuideStep(
                title = "5. 마무리",
                body = "고무 캡을 다시 돌려 끼우세요. 나머지 바퀴도 똑같이 맞춰 주세요.",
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
        situation = "출발하려는데 사람 모양 경고등이 깜빡여요",
        alertTitle = "안전벨트를 매 주세요",
        alertBody = "빨간 사람 모양 경고등은 안전벨트를 안 맸다는 뜻이에요.\n뒷좌석에 탄 사람도 함께 확인하세요.",
        alertVoice = "안전벨트를 매 주세요. 뒷좌석도 함께 확인해 주세요.",
        demoResolveLabel = "시연: 안전벨트 맸어요",
        doneBody = "안전벨트 경고가 꺼졌어요. 이제 출발해도 돼요.",
    )

    val fuel = CareItem(
        id = "low_fuel",
        kind = CareKind.QUICK_FIX,
        telltale = TelltaleType.LOW_FUEL,
        name = "연료 부족",
        situation = "달리는 중에 주유기 모양 경고등이 켜졌어요",
        alertTitle = "연료가 얼마 안 남았어요",
        alertBody = "주유기 모양 경고등은 곧 연료를 넣으라는 뜻이에요.\n가까운 주유소에 들러 주세요.",
        alertVoice = "연료가 얼마 안 남았어요. 가까운 주유소에 들러 주세요.",
        demoResolveLabel = "시연: 주유했어요",
        doneBody = "연료 경고가 꺼졌어요. 이어서 가셔도 돼요.",
    )

    val engine = CareItem(
        id = "engine",
        kind = CareKind.HAND_OFF,
        telltale = TelltaleType.ENGINE,
        name = "엔진 경고등",
        situation = "달리는 중에 엔진 모양 경고등이 켜졌어요",
        alertTitle = "직접 조치할 일이 아니에요",
        alertBody = "차량 진단에서 확인하고 서비스센터에 문의하세요.\n힘이 빠지거나 이상한 소리·냄새가 나면 안전한 곳에 세우고 연락하세요.",
        alertVoice = "직접 조치할 일이 아니에요. 차량 진단에서 확인하고 서비스센터에 문의해 주세요.",
    )

    val all = listOf(washer, tire, seatBelt, fuel, engine)

    /** Gleo 음성 명령이 부를 수 있는 항목 (schema.json 의 enum 과 맞춘다) */
    fun guideById(id: String): CareItem? = all.find { it.id == id && it.kind == CareKind.SELF_GUIDE }

    fun byTelltale(type: TelltaleType): CareItem? = all.find { it.telltale == type }
}
