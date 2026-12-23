package com.nguevara.obdpulse.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Perfil persistente de un vehículo registrado por el usuario.
 * Se guarda en SharedPreferences dedicado + copia en filesDir para sobrevivir a
 * actualizaciones de la app sin perder el historial de carros.
 */
data class VehicleProfile(
    val id: String = UUID.randomUUID().toString(),
    val brand: String,
    val model: String,
    val year: Int? = null,
    val vin: String? = null,
    val displacementL: Double = 1.6,
    val diesel: Boolean = false,
    val redlineRpm: Int = 6000,
    val preferredProtocol: String = "0",
    val adapterAddress: String? = null,
    val lastConnectedAt: Long = System.currentTimeMillis(),
) {
    val displayName: String
        get() = buildString {
            append(brand)
            if (model.isNotBlank()) {
                append(' ')
                append(model)
            }
            if (year != null) {
                append(" (")
                append(year)
                append(')')
            }
        }
}

class VehicleRegistry(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val backupFile = File(context.filesDir, BACKUP_FILE)

    private val _vehicles = MutableStateFlow(load())
    val vehicles: StateFlow<List<VehicleProfile>> = _vehicles.asStateFlow()

    private val _activeId = MutableStateFlow(prefs.getString(KEY_ACTIVE_ID, null))
    val activeId: StateFlow<String?> = _activeId.asStateFlow()

    val activeVehicle: VehicleProfile?
        get() = _vehicles.value.firstOrNull { it.id == _activeId.value }

    fun setActive(id: String?) {
        _activeId.value = id
        prefs.edit().putString(KEY_ACTIVE_ID, id).apply()
    }

    fun upsert(profile: VehicleProfile, setAsActive: Boolean = true) {
        val list = _vehicles.value.toMutableList()
        val idx = list.indexOfFirst { it.id == profile.id }
        if (idx >= 0) {
            list[idx] = profile
        } else {
            list.add(0, profile)
        }
        val sorted = list.sortedByDescending { it.lastConnectedAt }
        _vehicles.value = sorted
        save(sorted)
        if (setAsActive) setActive(profile.id)
    }

    fun delete(id: String) {
        val next = _vehicles.value.filterNot { it.id == id }
        _vehicles.value = next
        save(next)
        if (_activeId.value == id) {
            setActive(next.firstOrNull()?.id)
        }
    }

    fun findByVin(vin: String?): VehicleProfile? {
        if (vin.isNullOrBlank()) return null
        return _vehicles.value.firstOrNull { it.vin.equals(vin, ignoreCase = true) }
    }

    /**
     * Determina si la conexión actual corresponde a un vehículo ya conocido.
     * - Si hay VIN: busca coincidencia exacta por VIN.
     * - Si no hay VIN: devuelve el vehículo activo solo si tampoco tenía VIN (mismo carro sin VIN),
     *   de lo contrario devuelve null para preguntar al usuario si cambió de carro.
     */
    fun matchConnection(vin: String?, adapterAddress: String): VehicleProfile? {
        if (!vin.isNullOrBlank()) {
            return findByVin(vin)
        }
        val active = activeVehicle
        if (active != null && active.vin.isNullOrBlank() &&
            (active.adapterAddress == null || active.adapterAddress == adapterAddress)
        ) {
            return active
        }
        return null
    }

    private fun load(): List<VehicleProfile> {
        val raw = prefs.getString(KEY_LIST, null)
            ?: runCatching { if (backupFile.exists()) backupFile.readText() else null }.getOrNull()
            ?: return emptyList()
        return parseJson(raw)
    }

    private fun save(list: List<VehicleProfile>) {
        val json = toJson(list)
        prefs.edit()
            .putInt(KEY_SCHEMA, SCHEMA_VERSION)
            .putString(KEY_LIST, json)
            .apply()
        runCatching {
            backupFile.writeText(json)
        }
    }

    private fun toJson(list: List<VehicleProfile>): String {
        val arr = JSONArray()
        for (v in list) {
            arr.put(
                JSONObject().apply {
                    put("id", v.id)
                    put("brand", v.brand)
                    put("model", v.model)
                    if (v.year != null) put("year", v.year)
                    if (!v.vin.isNullOrBlank()) put("vin", v.vin)
                    put("displacementL", v.displacementL)
                    put("diesel", v.diesel)
                    put("redlineRpm", v.redlineRpm)
                    put("preferredProtocol", v.preferredProtocol)
                    if (!v.adapterAddress.isNullOrBlank()) put("adapterAddress", v.adapterAddress)
                    put("lastConnectedAt", v.lastConnectedAt)
                },
            )
        }
        return arr.toString()
    }

    private fun parseJson(raw: String): List<VehicleProfile> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    VehicleProfile(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        brand = o.optString("brand", "Otro"),
                        model = o.optString("model", ""),
                        year = if (o.has("year") && !o.isNull("year")) o.optInt("year") else null,
                        vin = o.optString("vin", "").ifBlank { null },
                        displacementL = o.optDouble("displacementL", 1.6),
                        diesel = o.optBoolean("diesel", false),
                        redlineRpm = o.optInt("redlineRpm", 6000),
                        preferredProtocol = o.optString("preferredProtocol", "0"),
                        adapterAddress = o.optString("adapterAddress", "").ifBlank { null },
                        lastConnectedAt = o.optLong("lastConnectedAt", System.currentTimeMillis()),
                    ),
                )
            }
        }.sortedByDescending { it.lastConnectedAt }
    }.getOrDefault(emptyList())

    companion object {
        private const val PREFS_NAME = "obd_vehicles"
        private const val BACKUP_FILE = "vehicles_backup.json"
        private const val KEY_SCHEMA = "schema_version"
        private const val KEY_LIST = "vehicles_json"
        private const val KEY_ACTIVE_ID = "active_vehicle_id"
        private const val SCHEMA_VERSION = 1
    }
}
