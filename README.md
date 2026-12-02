# 차근차근 — 차를 몰라도 차근차근

차가 "워셔액 부족", "타이어 공기압 낮음" 같은 신호를 보내면, 운전자가 직접 끝낼 수 있는 일은 그림과 음성으로 끝까지 함께하고 위험한 경고는 분명히 서비스센터로 넘기는 Pleos Connect 차량용 앱입니다. "글레오, 워셔액 어떻게 넣어?" 한마디로도 안내가 열립니다.

현대자동차그룹 차량용 앱 개발 공모전(2026) 출품작입니다.

- 시연 영상(가로, 2분 55초): [docs/demo.mp4](docs/demo.mp4)
- 설치 파일: [Releases](../../releases)의 `chageun-0.1.0.apk`

## 경고를 세 갈래로 나눕니다

| 갈래 | 앱이 하는 일 | 예 |
|---|---|---|
| 직접 끝낼 수 있어요 (2) | 단계별 그림·큰 글씨·음성으로 끝까지 안내하고 완료 기록 | 워셔액 6단계, 타이어 공기압 5단계 |
| 지금 바로 해결 (7) | 할 일 하나를 알려 주고, 차 경고등이 꺼지면 스스로 완료 | 안전벨트, 연료, 문 열림 |
| 직접 건드리면 안 돼요 (29) | 조치는 안내하지 않고 서비스센터로 넘기며 기록 | 엔진, ABS, 에어백. 그중 7개는 즉시 정차 경고 |

상태 표시등(전조등, 방향지시등 등)에는 반응하지 않고, 시동 직후 잠깐 켜지는 점등은 거릅니다. 같은 경고등이라도 깜빡임·색·동시 점등에 따라 갈래가 바뀝니다(예: 타이어 경고등이 깜빡이면 공기압 부족이 아니라 감지 장치 이상).

## 운전 상황에 맞춥니다

- **주행 중**(기어가 P가 아닐 때)에는 화면을 띄우지 않고 음성으로만 알리고, P로 바꾸면 안내를 보여 줍니다.
- **위험 경고**(오일 압력, 브레이크 등)는 어떤 화면에서든 먼저 띄우고, 확인하면 하던 안내로 돌아갑니다. 119·도로공사 번호는 채워 주기만 하고 전화는 운전자가 겁니다.
- **동시에 여러 경고**가 오면 대기열에 쌓아 위험한 것부터 보여 줍니다.
- **정비소 기록**: 켜지고 꺼진 시각과 주행거리를 저장해, 정비소에서 화면을 그대로 보여 주면 됩니다.
- **Gleo 연동**: Gleo Interface에 `OPEN_SELF_GUIDE`를 등록해 음성으로 안내를 바로 엽니다([schema.json](app/src/main/assets/schema.json)).

## 화면

**워셔액 부족 알림: 직접 채울 수 있다고 알려 줌**

![워셔액 부족 알림: 직접 채울 수 있다고 알려 줌](docs/screens/01_washer_alert.jpg)

**안내 2단계: 보닛 레버 당기기**

![안내 2단계: 보닛 레버 당기기](docs/screens/02_washer_lever.jpg)

**안내 4단계: 워셔액 뚜껑 찾기**

![안내 4단계: 워셔액 뚜껑 찾기](docs/screens/03_washer_cap.jpg)

**안전벨트 경고: 매면 스스로 완료**

![안전벨트 경고: 매면 스스로 완료](docs/screens/04_seatbelt.jpg)

**주행 중: 화면 대신 음성으로만 알림**

![주행 중: 화면 대신 음성으로만 알림](docs/screens/05_driving.jpg)

**엔진 경고: 직접 조치하지 않고 서비스센터로 넘김**

![엔진 경고: 직접 조치하지 않고 서비스센터로 넘김](docs/screens/06_engine_handoff.jpg)

**위험 경고: 어떤 화면에서든 먼저 띄움**

![위험 경고: 어떤 화면에서든 먼저 띄움](docs/screens/07_urgent_oil.jpg)

**정비소 기록: 켜지고 꺼진 시각**

![정비소 기록: 켜지고 꺼진 시각](docs/screens/08_records.jpg)

안내 그림은 실제 차 사진 대신 쓰는 선 그림으로, 어느 차에서나 같은 부분만 그렸습니다. 문구는 GV70 오너스 매뉴얼과 대조했습니다.

## 구조

| 파일 | 역할 |
|---|---|
| `VehicleWatcher.kt` | Vehicle SDK 구독: 경고등(Safety Telltales), 기어, 주행거리 |
| `WarningRules.kt` | 경고등 종류·상태·색·기어로 대응 항목을 고르는 순수 규칙 |
| `CareItems.kt`, `TelltaleScenarios.kt` | 경고 항목 38개와 안내 단계(데이터만 추가해 늘림) |
| `AppViewModel.kt` | 화면 흐름, 경고 대기열, 위험 경고 끼어들기, 주행 중 보류, 음성 |
| `RecordStore.kt` | 정비소 기록 저장 |
| `Illustrations.kt` | 안내 단계 선 그림 11장 (낮·밤 색 대응) |
| `GleoAction.kt` | Gleo `OPEN_SELF_GUIDE` 요청 받기와 응답 |
| `WarningRulesTest.kt` | 분류 규칙 단위 테스트 |

사용 SDK: Pleos Vehicle SDK 2.3.2 (Safety, Gear, Odometer), Gleo Interface, Android TextToSpeech. Kotlin, Jetpack Compose, minSdk 28.

## 빌드와 실행

```bash
# JDK 17 필요
JAVA_HOME=$(/usr/libexec/java_home -v 17) ./gradlew assembleDebug testDebugUnitTest
adb install -r -g --user current app/build/outputs/apk/debug/app-debug.apk
adb shell am start --user current -n dev.chageun/.MainActivity
```

Pleos Connect 에뮬레이터에서 실행합니다. 디버그 빌드는 홈에 "상황 시연"과 "전체 경고 시나리오"가 있어 차 신호 없이도 모든 흐름을 볼 수 있습니다.

**실제 경고등 신호로 시험하기** (에뮬레이터 Virtual Console)

```bash
adb forward tcp:18088 tcp:8088
# 콘솔 세션 유지: 브라우저로 http://localhost:18088 을 열어 두거나 1초마다 아래를 보냄
curl -X POST "localhost:18088/browser/session?client=me"
curl -X PUT "localhost:18088/vehicle/telltales/simulator?type=SeatBelt&state=On&color=Red"
curl -X PUT "localhost:18088/vehicle/gear?gear=Drive"
```

**Gleo 호출 재현**

```bash
adb shell am start --user current -a OPEN_SELF_GUIDE -n dev.chageun/.MainActivity \
  --es ACTION_PARAM '{"item":"washer_fluid"}'
```

## 시연 환경

Pleos Connect 에뮬레이터와 Virtual Console 시험 신호로 동작을 확인했습니다. 에뮬레이터가 값을 주지 않는 항목(워셔액 부족 등)과 Gleo 호출은 같은 신호를 직접 보내 재현합니다.

## 다음 단계

차대번호(VIN)로 차종을 식별해 내 차 사진으로 안내, 와이퍼 교체 안내, 정비소 기록 휴대폰 전송, 서비스센터 길 안내(NaviHelper), 가족 공유.
