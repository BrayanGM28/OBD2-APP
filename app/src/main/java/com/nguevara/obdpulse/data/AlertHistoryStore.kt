package com.nguevara.obdpulse.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class SavedAlertRecord(
    val timestamp: Long,
    val metricKey: String,
    val metricShort: String,
    val valueText: String,
    val unit: String,
    val message: String,
    val vehicleName: String,
)

/**
 * Historial persistente de alertas de operación detectadas mientras la app está conectada,
 * sin necesidad de tener un registro de viaje activo.
 */
class AlertHistoryStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _records = MutableStateFlow(load())
    val records: StateFlow<List<SavedAlertRecord>> = _records.asStateFlow()

    private val lastSavedByKey = mutableMapOf<String, Long>()

    @Synchronized
    fun recordIfNeeded(
        metricKey: String,
        metricShort: String,
        valueText: String,
        unit: String,
        message: String,
        vehicleName: String,
    ) {
        val now = System.currentTimeMillis()
        val prev = lastSavedByKey[metricKey] ?: 0L
        if (now - prev < COOLDOWN_MS) return
        lastSavedByKey[metricKey] = now

        val entry = SavedAlertRecord(
            timestamp = now,
            metricKey = metricKey,
            metricShort = metricShort,
            valueText = valueText,
            unit = unit,
            message = message,
            vehicleName = vehicleName,
        )
        val next = (listOf(entry) + _records.value).take(MAX_RECORDS)
        _records.value = next
        save(next)
    }

    @Synchronized
    fun clear() {
        lastSavedByKey.clear()
        _records.value = emptyList()
        prefs.edit().remove(KEY_RECORDS).apply()
    }

    private fun load(): List<SavedAlertRecord> {
        val raw = prefs.getString(KEY_RECORDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        SavedAlertRecord(
                            timestamp = o.optLong("t", 0L),
                            metricKey = o.optString("k", ""),
                            metricShort = o.optString("s", ""),
                            valueText = o.optString("v", ""),
                            unit = o.optString("u", ""),
                            message = o.optString("m", ""),
                            vehicleName = o.optString("car", "Vehículo"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun save(list: List<SavedAlertRecord>) {
        val arr = JSONArray()
        for (r in list) {
            arr.put(
                JSONObject().apply {
                    put("t", r.timestamp)
                    put("k", r.metricKey)
                    put("s", r.metricShort)
                    put("v", r.valueText)
                    put("u", r.unit)
                    put("m", r.message)
                    put("car", r.vehicleName)
                },
            )
        }
        prefs.edit().putString(KEY_RECORDS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "obd_pulse_alerts"
        private const val KEY_RECORDS = "alerts_json"
        private const val MAX_RECORDS = 100
        private const val COOLDOWN_MS = 60_000L
    }
}
