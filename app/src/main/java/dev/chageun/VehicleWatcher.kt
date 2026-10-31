package dev.chageun

import ai.pleos.playground.vehicle.Vehicle
import ai.pleos.playground.vehicle.api.model.telltale.Telltales
import ai.pleos.playground.vehicle.constant.control.VehicleGear
import ai.pleos.playground.vehicle.constant.telltale.TelltaleColor
import ai.pleos.playground.vehicle.constant.telltale.TelltaleState
import ai.pleos.playground.vehicle.constant.telltale.TelltaleType
import ai.pleos.playground.vehicle.listener.GearSelectionListener
import ai.pleos.playground.vehicle.listener.LowWasherFluidWaringListener
import ai.pleos.playground.vehicle.listener.TelltaleInfoListener
import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 차에서 받은 상태. null 은 아직 값을 못 받았거나 지원하지 않는 차. */
data class CarStatus(
    val connected: Boolean = false,
    val washerLow: Boolean? = null,
    val telltales: List<TelltaleSignal>? = null,
    /** 기어가 P 가 아니면 true */
    val driving: Boolean? = null,
)

/**
 * Pleos Vehicle SDK 에서 경고등·워셔액·기어를 읽고 변경을 구독한다.
 * SDK 를 못 쓰거나 값이 없으면 null 로 두고 앱은 시연으로만 동작한다.
 */
class VehicleWatcher(context: Context) {

    private val vehicle = Vehicle(context.applicationContext)
    private val _status = MutableStateFlow(CarStatus())
    val status: StateFlow<CarStatus> = _status.asStateFlow()
    private val blinked = mutableSetOf<TelltaleType>()

    private val washerListener = object : LowWasherFluidWaringListener {
        override fun onLowWasherFluidWaringUpdated(low: Boolean?) {
            _status.update { it.copy(washerLow = low) }
        }

        override fun onFailed(e: Exception) = warn("워셔액 상태 구독 실패", e)
    }

    private val telltaleListener = object : TelltaleInfoListener {
        override fun onTelltaleInfoUpdated(info: Telltales?) = updateTelltales(info)

        override fun onFailed(e: Exception) = warn("경고등 구독 실패", e)
    }

    private val gearListener = object : GearSelectionListener {
        override fun onSelected(gear: VehicleGear?) = updateGear(gear)

        override fun onFailed(e: Exception) = warn("기어 구독 실패", e)
    }

    @Synchronized
    private fun updateTelltales(info: Telltales?) {
        val signals = info?.telltales.orEmpty().map { data ->
            val state = data.state
            if (state == TelltaleState.BLINK) blinked += data.type
            if (state == TelltaleState.OFF) blinked -= data.type
            // SDK 의 색 id 는 enum 순서와 같다
            TelltaleSignal(data.type, state, TelltaleColor.entries.getOrNull(data.color), data.type in blinked)
        }
        Log.i(TAG, "telltales: " + signals.filter { it.state != TelltaleState.OFF }.map { "${it.type}/${it.state}/${it.color}" })
        _status.update { it.copy(telltales = signals) }
    }

    private fun updateGear(gear: VehicleGear?) {
        val driving = when (gear) {
            null, VehicleGear.GEAR_UNKNOWN -> null
            else -> gear != VehicleGear.GEAR_PARK
        }
        Log.i(TAG, "gear: $gear")
        _status.update { it.copy(driving = driving) }
    }

    fun start() {
        try {
            vehicle.initialize()
            _status.update { it.copy(connected = true) }
        } catch (e: Exception) {
            warn("차량 서비스 연결 실패", e)
            return
        }
        val safety = vehicle.getSafety()
        safety.checkLowWasherFluidWarningStateCapabilities(
            {
                safety.hasLowWasherFluidWarning({ low -> _status.update { it.copy(washerLow = low) } }, { warn("워셔액 상태 조회 실패", it) })
                safety.registerLowWasherFluidWaringState(washerListener)
            },
            { warn("워셔액 경고 미지원", it) },
        )
        safety.checkTelltalesCapabilities(
            {
                safety.getTelltalesInfo(::updateTelltales) { warn("경고등 조회 실패", it) }
                safety.registerTelltales(telltaleListener)
            },
            { warn("경고등 미지원", it) },
        )
        runCatching {
            val gear = vehicle.getGear()
            gear.getCurrentGearSelectionState(::updateGear) { warn("기어 조회 실패", it) }
            gear.registerGearSelection(gearListener)
        }.onFailure { Log.w(TAG, "기어 사용 불가", it) }
    }

    /** 누적 주행거리(km). 못 읽으면 null. */
    fun readDistance(result: (Float?) -> Unit) {
        runCatching {
            vehicle.getOdometer().getCurrentDistanceDriven({ result(it) }, { result(null) })
        }.onFailure { result(null) }
    }

    fun stop() {
        runCatching { vehicle.getSafety().unregisterLowWasherFluidWaringState(washerListener) }
        runCatching { vehicle.getSafety().unregisterTelltales(telltaleListener) }
        runCatching { vehicle.getGear().unregisterGearSelection(gearListener) }
        runCatching { vehicle.release() }
    }

    private fun warn(what: String, e: Exception) {
        Log.w(TAG, "$what: ${e.message ?: e.javaClass.simpleName}")
    }

    private companion object {
        const val TAG = "Chageun"
    }
}
