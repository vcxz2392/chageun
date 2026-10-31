package dev.chageun

import ai.pleos.playground.vehicle.constant.telltale.TelltaleColor
import ai.pleos.playground.vehicle.constant.telltale.TelltaleState
import ai.pleos.playground.vehicle.constant.telltale.TelltaleType

/** 차에서 받은 경고등 하나. wasBlinking 은 켜져 있는 동안 한 번이라도 깜빡였는지. */
data class TelltaleSignal(
    val type: TelltaleType,
    val state: TelltaleState,
    val color: TelltaleColor? = null,
    val wasBlinking: Boolean = state == TelltaleState.BLINK,
)

/** 앱이 대응할 경고로 판단하는 규칙. 상태 표시등은 어디에도 걸리지 않아 반응하지 않는다. */
object WarningRules {
    /**
     * @param driving 기어가 P 가 아니면 true, 알 수 없으면 null
     * @return 먼저 보여 줄 순서로 정렬한 대응 항목
     */
    fun activeItems(signals: Collection<TelltaleSignal>, driving: Boolean?): List<CareItem> {
        val on = signals.filter { it.state != TelltaleState.OFF }
        val types = on.map { it.type }.toSet()
        val ebd = TelltaleType.ABS in types && TelltaleType.PARKING_BRAKE in types && driving != false
        return on.mapNotNull { itemFor(it, driving, ebd) }.distinct().sortedBy { it.priority }
    }

    private fun itemFor(signal: TelltaleSignal, driving: Boolean?, ebd: Boolean): CareItem? {
        val steady = signal.state == TelltaleState.ON
        val yellow = signal.color == TelltaleColor.YELLOW
        return when (signal.type) {
            TelltaleType.ABS -> if (ebd) CareItems.ebd else CareItems.byTelltale(signal.type)
            // 주차 브레이크를 건 채 세워 둔 상태에서는 켜져 있는 게 정상이다
            TelltaleType.PARKING_BRAKE -> when {
                driving == false -> null
                ebd -> CareItems.ebd
                else -> CareItems.byTelltale(signal.type)
            }
            TelltaleType.TPMS -> if (signal.wasBlinking) CareItems.tpmsFault else CareItems.tire
            TelltaleType.ESC -> if (steady) CareItems.escFault else null
            TelltaleType.AUTO_HOLD -> if (yellow) CareItems.autoHoldFault else null
            TelltaleType.DBC -> if (yellow) CareItems.dbcFault else null
            TelltaleType.LKA -> if (yellow) CareItems.lkaFault else null
            TelltaleType.FCA -> if (steady && yellow) CareItems.fcaFault else null
            TelltaleType.DRIVER_ATTENTION -> if (steady && yellow) CareItems.attentionFault else null
            TelltaleType.PREHEAT -> if (signal.state == TelltaleState.BLINK) CareItems.preheatFault else null
            else -> CareItems.byTelltale(signal.type)
        }
    }
}
