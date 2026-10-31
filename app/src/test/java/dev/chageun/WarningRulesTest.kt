package dev.chageun

import ai.pleos.playground.vehicle.constant.telltale.TelltaleColor
import ai.pleos.playground.vehicle.constant.telltale.TelltaleState.BLINK
import ai.pleos.playground.vehicle.constant.telltale.TelltaleState.OFF
import ai.pleos.playground.vehicle.constant.telltale.TelltaleState.ON
import ai.pleos.playground.vehicle.constant.telltale.TelltaleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WarningRulesTest {
    private fun items(vararg s: TelltaleSignal, driving: Boolean? = false) =
        WarningRules.activeItems(s.toList(), driving)

    @Test fun `상태 표시등과 꺼진 경고에는 반응하지 않는다`() {
        assertTrue(items(TelltaleSignal(TelltaleType.HEADLAMP_LOW, ON), TelltaleSignal(TelltaleType.DRIVE_MODE_ECO, ON)).isEmpty())
        assertTrue(items(TelltaleSignal(TelltaleType.ENGINE, OFF)).isEmpty())
    }

    @Test fun `타이어는 켜짐과 깜빡임을 다르게 본다`() {
        assertEquals(listOf(CareItems.tire), items(TelltaleSignal(TelltaleType.TPMS, ON)))
        assertEquals(listOf(CareItems.tpmsFault), items(TelltaleSignal(TelltaleType.TPMS, BLINK)))
        assertEquals(listOf(CareItems.tpmsFault), items(TelltaleSignal(TelltaleType.TPMS, ON, wasBlinking = true)))
    }

    @Test fun `브레이크 경고는 P에서는 정상, 주행 중이면 위험`() {
        val signal = TelltaleSignal(TelltaleType.PARKING_BRAKE, ON)
        assertTrue(items(signal, driving = false).isEmpty())
        assertTrue(items(signal, driving = true).single().urgent)
        assertTrue(items(signal, driving = null).single().urgent)
    }

    @Test fun `ABS와 브레이크가 함께 켜지면 EBD 하나로 묶는다`() {
        val result = items(TelltaleSignal(TelltaleType.ABS, ON), TelltaleSignal(TelltaleType.PARKING_BRAKE, ON), driving = true)
        assertEquals(listOf(CareItems.ebd), result)
    }

    @Test fun `ESC는 작동 중 깜빡임은 정상, 계속 켜지면 고장`() {
        assertTrue(items(TelltaleSignal(TelltaleType.ESC, BLINK)).isEmpty())
        assertEquals(listOf(CareItems.escFault), items(TelltaleSignal(TelltaleType.ESC, ON)))
    }

    @Test fun `색으로 갈리는 경고`() {
        assertTrue(items(TelltaleSignal(TelltaleType.LKA, ON, TelltaleColor.GREEN)).isEmpty())
        assertEquals(listOf(CareItems.lkaFault), items(TelltaleSignal(TelltaleType.LKA, ON, TelltaleColor.YELLOW)))
        assertTrue(items(TelltaleSignal(TelltaleType.FCA, BLINK, TelltaleColor.RED)).isEmpty())
    }

    @Test fun `위험한 경고를 가장 먼저 보여 준다`() {
        val result = items(
            TelltaleSignal(TelltaleType.SEAT_BELT, ON),
            TelltaleSignal(TelltaleType.ENGINE, ON),
            TelltaleSignal(TelltaleType.ENGINE_OIL_PRESSURE, ON),
        )
        assertEquals(TelltaleType.ENGINE_OIL_PRESSURE, result.first().telltale)
        assertEquals(TelltaleType.SEAT_BELT, result.last().telltale)
    }

    @Test fun `대응 항목의 문구는 비어 있지 않고 id가 겹치지 않는다`() {
        assertEquals(CareItems.all.size, CareItems.all.map { it.id }.toSet().size)
        CareItems.all.forEach {
            assertTrue(it.id, it.alertTitle.isNotBlank() && it.alertBody.isNotBlank() && it.alertVoice.isNotBlank())
            if (it.kind == CareKind.SELF_GUIDE) assertTrue(it.id, it.steps.isNotEmpty())
            if (it.kind != CareKind.HAND_OFF) assertTrue(it.id, it.doneBody.isNotBlank())
        }
    }
}
