package com.nguevara.obdpulse.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nguevara.obdpulse.data.SettingsStore
import com.nguevara.obdpulse.obd.Metric
import com.nguevara.obdpulse.obd.Metrics
import com.nguevara.obdpulse.ui.theme.ObdTheme

class OBDWidgetConfigureActivity : ComponentActivity() {
    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }

        val configured = OBDWidgetProvider.selectedMetrics(this, appWidgetId)
        val defaults = SettingsStore(this).current.dashboardMetricKeys
            .filter { Metrics[it] != null }
            .take(OBDWidgetProvider.DEFAULT_METRICS.size)
            .ifEmpty { OBDWidgetProvider.DEFAULT_METRICS }
        val initial = configured.takeIf { it != OBDWidgetProvider.DEFAULT_METRICS } ?: defaults

        setContent {
            ObdTheme {
                WidgetConfigurationScreen(
                    metrics = Metrics.all,
                    initialSelection = initial.toSet(),
                    onSave = { keys ->
                        OBDWidgetProvider.saveSelectedMetrics(this, appWidgetId, keys)
                        OBDWidgetProvider.updateAll(this)
                        setResult(
                            Activity.RESULT_OK,
                            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                        )
                        finish()
                    },
                    onCancel = {
                        setResult(Activity.RESULT_CANCELED)
                        finish()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetConfigurationScreen(
    metrics: List<Metric>,
    initialSelection: Set<String>,
    onSave: (List<String>) -> Unit,
    onCancel: () -> Unit,
) {
    var selected by remember { mutableStateOf(initialSelection) }
    Scaffold(
        topBar = { TopAppBar(title = { Text("Configurar widget OBD Pulse") }) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                "Elige hasta cuatro variables. El widget se actualiza cuando OBD Pulse recibe lecturas; el launcher debe admitir widgets.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(metrics, key = Metric::key) { metric ->
                    val checked = metric.key in selected
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            enabled = checked || selected.size < OBDWidgetProvider.DEFAULT_METRICS.size,
                            onCheckedChange = { enabled ->
                                selected = if (enabled) selected + metric.key else selected - metric.key
                            },
                        )
                        Column(Modifier.weight(1f)) {
                            Text(metric.name, style = MaterialTheme.typography.bodyLarge)
                            Text("${metric.short} · ${metric.unit}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(onClick = onCancel, modifier = Modifier.weight(1f)) {
                    Text("Cancelar")
                }
                Button(
                    onClick = { onSave(metrics.map { it.key }.filter { it in selected }) },
                    enabled = selected.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Guardar")
                }
            }
        }
    }
}
