package dev.chageun

import ai.pleos.playground.vehicle.Vehicle
import ai.pleos.playground.vehicle.api.model.telltale.Telltales
import ai.pleos.playground.vehicle.constant.telltale.TelltaleState
import ai.pleos.playground.vehicle.constant.telltale.TelltaleType
import ai.pleos.playground.vehicle.listener.LowWasherFluidWaringListener
import ai.pleos.playground.vehicle.listener.TelltaleInfoListener
import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 차에서 받은 상태. washerLow = null 은 아직 값을 못 받았거나 지원하지 않는 차. */
data class CarStatus(
    val connected: Boolean = false,
    val washerLow: Boolean? = null,
    val message: String? = null,
    /** 이 차(에뮬레이터)가 워셔액 경고를 지원하지 않으면 false */
    val washerSupported: Boolean = true,
    /** 지금 켜져 있는 경고등. null 은 아직 값을 못 받았거나 지원하지 않는 차. */
    val telltales: Set<TelltaleType>? = null,
)

/**
 * Pleos Vehicle SDK 의 Safety 도메인에서 워셔액 부족 경고를 읽고 변경을 구독한다.
 * 에뮬레이터·실차 어디서든 SDK 를 못 쓰면 connected=false 로 두고 앱은 시연 모드로 동작한다.
 */
class VehicleWatcher(context: Context) {

    private val vehicle = Vehicle(context.applicationContext)
    private val _status = MutableStateFlow(CarStatus())
    val status: StateFlow<CarStatus> = _status.asStateFlow()

    private val washerListener = object : LowWasherFluidWaringListener {
        override fun onLowWasherFluidWaringUpdated(low: Boolean?) {
            _status.update { it.copy(washerLow = low) }
        }

        override fun onFailed(e: Exception) = fail("워셔액 상태 구독 실패", e)
    }

    private val telltaleListener = object : TelltaleInfoListener {
        override fun onTelltaleInfoUpdated(info: Telltales?) = updateTelltales(info)

        override fun onFailed(e: Exception) = fail("경고등 구독 실패", e)
    }

    private fun updateTelltales(info: Telltales?) {
        val on = info?.telltales.orEmpty().filter { it.state != TelltaleState.OFF }.map { it.type }.toSet()
        log("telltales on: $on")
        _status.update { it.copy(telltales = on) }
    }

    fun start() {
        try {
            vehicle.initialize()
            _status.update { it.copy(connected = true, message = null) }
        } catch (e: Exception) {
            fail("차량 서비스 연결 실패", e)
            return
        }
        val safety = vehicle.getSafety()
        safety.checkLowWasherFluidWarningStateCapabilities(
            { config ->
                Log.i(TAG, "washer fluid capability: ${config.accessType}")
                safety.hasLowWasherFluidWarning(
                    { low -> _status.update { it.copy(washerLow = low) } },
                    { fail("워셔액 상태 조회 실패", it) },
                )
                safety.registerLowWasherFluidWaringState(washerListener)
            },
            { e ->
                Log.w(TAG, "washer fluid not supported", e)
                _status.update { it.copy(washerSupported = false) }
            },
        )
        safety.checkTelltalesCapabilities(
            {
                safety.getTelltalesInfo(::updateTelltales) { fail("경고등 조회 실패", it) }
                safety.registerTelltales(telltaleListener)
            },
            { Log.w(TAG, "telltales not supported", it) },
        )
        probeSupport()
    }

    /** 기획에 쓸 다른 값들을 이 차가 지원하는지 로그로 남긴다 (Logcat 태그 Chageun) */
    private fun probeSupport() {
        val ok = { name: String -> { _: Any? -> log("SUPPORTED $name") } }
        val no = { name: String -> { e: Exception -> log("NOT SUPPORTED $name: ${e.message}") } }
        val safety = vehicle.getSafety()
        safety.checkTelltalesCapabilities({ ok("telltales")(it) }, no("telltales"))
        safety.checkEngineOilLevelStateCapabilities({ c, _ -> ok("engineOilLevel")(c) }, no("engineOilLevel"))
        vehicle.getTire().checkTirePressureCapabilities({ c, _ -> ok("tirePressure")(c) }, no("tirePressure"))
        vehicle.getOdometer().checkCurrentDistanceDrivenCapabilities({ ok("odometer")(it) }, no("odometer"))
    }

    private fun log(msg: String) {
        Log.i(TAG, msg)
    }

    fun stop() {
        runCatching { vehicle.getSafety().unregisterLowWasherFluidWaringState(washerListener) }
        runCatching { vehicle.getSafety().unregisterTelltales(telltaleListener) }
        runCatching { vehicle.release() }
    }

    private fun fail(what: String, e: Exception) {
        Log.w(TAG, what, e)
        _status.update { it.copy(message = "$what: ${e.message ?: e.javaClass.simpleName}") }
    }

    private companion object {
        const val TAG = "Chageun"
    }
}
