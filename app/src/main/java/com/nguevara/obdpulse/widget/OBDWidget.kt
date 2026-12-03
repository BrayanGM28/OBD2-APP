package com.nguevara.obdpulse.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import com.nguevara.obdpulse.MainActivity
import com.nguevara.obdpulse.R
import com.nguevara.obdpulse.data.SettingsStore
import com.nguevara.obdpulse.data.Units
import com.nguevara.obdpulse.obd.Metrics
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.ConcurrentHashMap

class OBDWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, manager, it) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
        appWidgetIds.forEach { preferences.remove(metricsPreferenceKey(it)) }
        preferences.apply()
        configuredMetricCache.set(null)
    }

    companion object {
        internal const val PREFERENCES = "obd_widgets"
        internal val DEFAULT_METRICS = listOf(Metrics.RPM, Metrics.SPEED, Metrics.COOLANT, Metrics.VOLTAGE)
        private val lastRefresh = AtomicLong(0L)
        private val configuredMetricCache = AtomicReference<Set<String>?>(null)
        private val lastMetricWrite = ConcurrentHashMap<String, Long>()

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, OBDWidgetProvider::class.java)
            manager.getAppWidgetIds(component).forEach { updateWidget(context, manager, it) }
        }

        fun updateMetric(context: Context, key: String, value: Double) {
            if (key !in configuredMetricKeys(context)) return

            val now = SystemClock.elapsedRealtime()
            var shouldWrite = false
            lastMetricWrite.compute(key) { _, previous ->
                if (previous == null || now - previous >= METRIC_WRITE_INTERVAL_MS) {
                    shouldWrite = true
                    now
                } else {
                    previous
                }
            }
            if (!shouldWrite) return

            val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            preferences.edit().putString(valuePreferenceKey(key), value.toString()).apply()

            val previous = lastRefresh.get()
            if (now - previous < WIDGET_REFRESH_INTERVAL_MS || !lastRefresh.compareAndSet(previous, now)) return
            updateAll(context)
        }

        fun updateConnection(context: Context, connected: Boolean, vehicle: String? = null) {
            val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            val editor = preferences.edit()
                .putBoolean(CONNECTED_KEY, connected)
                .putString(VEHICLE_KEY, vehicle)
            if (connected) {
                preferences.all.keys.filter { it.startsWith(VALUE_PREFIX) }.forEach(editor::remove)
            }
            editor.apply()
            updateAll(context)
        }

        fun selectedMetrics(context: Context, appWidgetId: Int): List<String> =
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(metricsPreferenceKey(appWidgetId), null)
                ?.split(',')
                ?.filter(String::isNotBlank)
                ?.take(MAX_METRICS)
                ?: DEFAULT_METRICS

        fun configuredMetricKeys(context: Context): Set<String> {
            configuredMetricCache.get()?.let { return it }
            val component = ComponentName(context, OBDWidgetProvider::class.java)
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(component)
            val keys = ids.flatMap { selectedMetrics(context, it) }.toSet()
            configuredMetricCache.compareAndSet(null, keys)
            return configuredMetricCache.get() ?: keys
        }

        fun saveSelectedMetrics(context: Context, appWidgetId: Int, metrics: List<String>) {
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
                .putString(metricsPreferenceKey(appWidgetId), metrics.distinct().take(MAX_METRICS).joinToString(","))
                .apply()
            configuredMetricCache.set(null)
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.obd_widget)
            val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            val connected = preferences.getBoolean(CONNECTED_KEY, false)
            val vehicle = preferences.getString(VEHICLE_KEY, null)
            val settings = SettingsStore(context).current
            val keys = selectedMetrics(context, appWidgetId)

            views.setTextViewText(R.id.widget_title, vehicle?.takeIf { connected } ?: "OBD Pulse")
            views.setTextViewText(R.id.widget_status, if (connected) "Conectado · lecturas en vivo" else "Abre la app para conectar")

            repeat(MAX_METRICS) { index ->
                val labelId = rowLabelId(index)
                val valueId = rowValueId(index)
                val metric = keys.getOrNull(index)?.let { Metrics[it] }
                if (metric == null) {
                    views.setViewVisibility(labelId, android.view.View.GONE)
                    views.setViewVisibility(valueId, android.view.View.GONE)
                } else {
                    val rawValue = preferences.getString(valuePreferenceKey(metric.key), null)?.toDoubleOrNull()
                    val valueText = if (connected && rawValue != null) {
                        "${Units.display(metric, rawValue, settings)} ${Units.unit(metric, settings)}"
                    } else {
                        "—"
                    }
                    views.setViewVisibility(labelId, android.view.View.VISIBLE)
                    views.setViewVisibility(valueId, android.view.View.VISIBLE)
                    views.setTextViewText(labelId, metric.short)
                    views.setTextViewText(valueId, valueText)
                }
            }

            val openApp = PendingIntent.getActivity(
                context,
                appWidgetId,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            manager.updateAppWidget(appWidgetId, views)
        }

        private fun rowLabelId(index: Int): Int = when (index) {
            0 -> R.id.widget_metric_0_label
            1 -> R.id.widget_metric_1_label
            2 -> R.id.widget_metric_2_label
            else -> R.id.widget_metric_3_label
        }

        private fun rowValueId(index: Int): Int = when (index) {
            0 -> R.id.widget_metric_0_value
            1 -> R.id.widget_metric_1_value
            2 -> R.id.widget_metric_2_value
            else -> R.id.widget_metric_3_value
        }

        private fun metricsPreferenceKey(appWidgetId: Int) = "metrics_$appWidgetId"
        private fun valuePreferenceKey(key: String) = "$VALUE_PREFIX$key"
        private const val VALUE_PREFIX = "value_"
        private const val CONNECTED_KEY = "connected"
        private const val VEHICLE_KEY = "vehicle"
        private const val MAX_METRICS = 4
        private const val METRIC_WRITE_INTERVAL_MS = 250L
        private const val WIDGET_REFRESH_INTERVAL_MS = 1_000L
    }
}
