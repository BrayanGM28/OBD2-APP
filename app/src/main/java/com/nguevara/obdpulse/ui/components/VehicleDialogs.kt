package com.nguevara.obdpulse.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nguevara.obdpulse.VehiclePrompt
import com.nguevara.obdpulse.data.VehicleProfile
import com.nguevara.obdpulse.obd.VehicleDatabase
import com.nguevara.obdpulse.ui.theme.Palette
import java.util.Locale

@Composable
fun VehicleIdentifyDialog(
    prompt: VehiclePrompt,
    existingVehicles: List<VehicleProfile>,
    onSelectExisting: (VehicleProfile) -> Unit,
    onRegisterNew: (
        brand: String,
        model: String,
        year: Int?,
        displacementL: Double,
        diesel: Boolean,
        redlineRpm: Int,
        preferredProtocol: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var brand by remember(prompt) { mutableStateOf(prompt.suggestedBrand ?: "Renault") }
    var model by remember(prompt) { mutableStateOf("") }
    var yearText by remember(prompt) { mutableStateOf("") }
    var displacementL by remember(prompt) { mutableDoubleStateOf(1.6) }
    var redlineRpm by remember(prompt) { mutableIntStateOf(6200) }
    var diesel by remember(prompt) { mutableStateOf(false) }
    var preferredProtocol by remember(prompt) {
        mutableStateOf(prompt.protocolNumber.ifBlank { "0" })
    }

    val presets = remember(brand) { VehicleDatabase.presetsForBrand(brand) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Palette.Cyan,
        unfocusedBorderColor = Palette.Outline,
        focusedTextColor = Palette.TextPrimary,
        unfocusedTextColor = Palette.TextPrimary,
        focusedLabelColor = Palette.Cyan,
        unfocusedLabelColor = Palette.TextSecondary,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.SurfaceHigh,
        title = {
            Column {
                Text("Nuevo vehículo detectado", color = Palette.TextPrimary, fontWeight = FontWeight.Bold)
                if (!prompt.vin.isNullOrBlank()) {
                    Text("VIN: ${prompt.vin}", fontSize = 12.sp, color = Palette.Cyan)
                }
            }
        },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (existingVehicles.isNotEmpty() && prompt.vin.isNullOrBlank()) {
                    Text("¿Ya está registrado?", fontSize = 12.sp, color = Palette.TextSecondary)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        existingVehicles.forEach { v ->
                            FilterChip(
                                selected = false,
                                onClick = { onSelectExisting(v) },
                                label = { Text(v.displayName) },
                                colors = FilterChipDefaults.filterChipColors(labelColor = Palette.Cyan),
                            )
                        }
                    }
                }

                Text("Marca", fontSize = 12.sp, color = Palette.TextSecondary)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    VehicleDatabase.brands.forEach { b ->
                        FilterChip(
                            selected = brand == b,
                            onClick = { brand = b },
                            label = { Text(b) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Palette.Cyan.copy(alpha = 0.20f),
                                selectedLabelColor = Palette.Cyan,
                                labelColor = Palette.TextSecondary,
                            ),
                        )
                    }
                }

                if (presets.isNotEmpty()) {
                    Text("Modelos sugeridos (toca para rellenar)", fontSize = 12.sp, color = Palette.TextSecondary)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Palette.Surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (model == p.model) Palette.Cyan else Palette.Outline,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        model = p.model
                                        displacementL = p.displacementL
                                        redlineRpm = p.redlineRpm
                                        diesel = p.diesel
                                        if (prompt.protocolNumber.isBlank() && p.protocols.isNotEmpty()) {
                                            preferredProtocol = p.protocols.first()
                                        }
                                    },
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(p.model, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Palette.TextPrimary)
                                    Text(
                                        "${p.years} · ${String.format(Locale.US, "%.1f", p.displacementL)} L · Protocolo ${p.protocols.firstOrNull() ?: "Auto"}",
                                        fontSize = 11.sp,
                                        color = Palette.TextMuted,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Modelo / Motor") },
                        placeholder = { Text("Ej. Sandero 1.6") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(2f),
                    )
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) yearText = it },
                        label = { Text("Año") },
                        placeholder = { Text("2012") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Motor diésel", fontSize = 13.sp, color = Palette.TextPrimary, modifier = Modifier.weight(1f))
                    Switch(
                        checked = diesel,
                        onCheckedChange = { diesel = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Palette.Background,
                            checkedTrackColor = Palette.Cyan,
                        ),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onRegisterNew(
                        brand,
                        model.ifBlank { "Estándar" },
                        yearText.toIntOrNull(),
                        displacementL,
                        diesel,
                        redlineRpm,
                        preferredProtocol,
                    )
                },
            ) {
                Text("Guardar vehículo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Luego")
            }
        },
    )
}
