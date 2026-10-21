package dev.chageun

/** 안내 한 단계. photo 는 차종별 사진 자리(사진을 받으면 drawable 로 교체). */
data class GuideStep(
    val title: String,
    val body: String,
    val voice: String,
    val photo: String,
)

/**
 * 워셔액 보충 안내 (시연 차종 GV70).
 * 위치 문구는 실제 차 사진을 찍은 뒤 사진에 맞춰 확정한다. 지금은 대부분의 현대·제네시스 차에 공통인 표현만 쓴다.
 */
object WasherGuide {
    const val ALERT_VOICE = "워셔액이 부족해요. 차를 세운 뒤 5분이면 직접 채울 수 있어요."

    val steps = listOf(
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
    )
}
