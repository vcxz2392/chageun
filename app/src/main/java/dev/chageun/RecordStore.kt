package dev.chageun

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** 정비소에 보여 줄 기록 한 줄. */
data class WarningRecord(
    val time: Long,
    val name: String,
    val turnedOn: Boolean,
    val demo: Boolean,
    val km: Float?,
)

/** 기록을 기기에 저장해 앱을 다시 켜도 남긴다. */
class RecordStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("records", Context.MODE_PRIVATE)

    fun load(): List<WarningRecord> {
        val array = runCatching { JSONArray(prefs.getString(KEY, "[]")) }.getOrDefault(JSONArray())
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            WarningRecord(
                time = o.getLong("time"),
                name = o.getString("name"),
                turnedOn = o.getBoolean("turnedOn"),
                demo = o.getBoolean("demo"),
                km = if (o.has("km")) o.getDouble("km").toFloat() else null,
            )
        }
    }

    fun save(records: List<WarningRecord>) {
        val array = JSONArray()
        records.take(MAX).forEach { r ->
            array.put(
                JSONObject().put("time", r.time).put("name", r.name).put("turnedOn", r.turnedOn).put("demo", r.demo)
                    .apply { r.km?.let { put("km", it.toDouble()) } },
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private companion object {
        const val KEY = "records"
        const val MAX = 50
    }
}
