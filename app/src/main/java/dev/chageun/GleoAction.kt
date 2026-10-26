package dev.chageun

import android.content.Context
import android.content.Intent
import org.json.JSONObject

/**
 * Gleo Interface: Gleo AI 가 assets/schema.json 의 함수를 골라 Activity 를 띄우고,
 * 앱은 처리 결과를 APP_ACTION_RESPONSE 브로드캐스트로 돌려준다.
 */
object GleoAction {
    const val OPEN_SELF_GUIDE = "OPEN_SELF_GUIDE"
    private const val PARAM = "ACTION_PARAM"
    private const val RESPONSE = "ai.pleos.playground.intent.action.APP_ACTION_RESPONSE"

    /** Gleo 가 보낸 안내 요청이면 item 값을, 아니면 null 을 돌려준다. */
    fun guideItem(intent: Intent?): String? {
        if (intent?.action != OPEN_SELF_GUIDE) return null
        val param = intent.getStringExtra(PARAM) ?: return ""
        return runCatching { JSONObject(param).optString("item") }.getOrDefault("")
    }

    fun respond(context: Context, status: String, message: String) {
        val response = JSONObject()
            .put("functionName", OPEN_SELF_GUIDE)
            .put("status", status)
            .put("message", message)
        context.sendBroadcast(
            Intent(RESPONSE)
                .putExtra("packageName", context.packageName)
                .putExtra("response", response.toString())
        )
    }
}
