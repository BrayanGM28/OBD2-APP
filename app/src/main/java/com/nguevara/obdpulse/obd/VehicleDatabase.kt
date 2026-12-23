package com.nguevara.obdpulse.obd

/**
 * Base de datos de referencia de marcas, modelos, prefijos VIN (WMI) y protocolos OBD-II.
 * Permite sugerir protocolos alternativos cuando ATSP0 (automático) falla —muy común en
 * vehículos con K-Line / KWP2000 como Renault Sandero/Logan K4M 2010–2013— y prellenar
 * cilindrada y zona roja al registrar un vehículo nuevo.
 */
data class VehiclePreset(
    val brand: String,
    val model: String,
    val years: String,
    val displacementL: Double,
    val redlineRpm: Int,
    val diesel: Boolean = false,
    /** Protocolos ELM327 (ATSPx) en orden de probabilidad. */
    val protocols: List<String>,
    val note: String? = null,
)

object VehicleDatabase {

    val brands: List<String> = listOf(
        "Renault",
        "Subaru",
        "Chevrolet",
        "Mazda",
        "Nissan",
        "Toyota",
        "Kia",
        "Hyundai",
        "Ford",
        "Volkswagen",
        "Suzuki",
        "Peugeot",
        "Citroën",
        "Honda",
        "Mitsubishi",
        "Otro",
    )

    val presets: List<VehiclePreset> = listOf(
        // Renault / Dacia (muy común en Colombia/Latam con KWP2000 / ISO 9141-2 antes de 2014)
        VehiclePreset(
            brand = "Renault",
            model = "Sandero / Logan 1.6 16V (K4M)",
            years = "2008–2014",
            displacementL = 1.6,
            redlineRpm = 6200,
            protocols = listOf("5", "4", "3", "6"),
            note = "ECUs Sirius 32 / EMS3132 suelen usar KWP2000 (ATSP5 o ATSP4) o ISO 9141-2 (ATSP3).",
        ),
        VehiclePreset(
            brand = "Renault",
            model = "Sandero / Logan 1.6 8V (K7M)",
            years = "2008–2015",
            displacementL = 1.6,
            redlineRpm = 5800,
            protocols = listOf("5", "4", "3", "6"),
        ),
        VehiclePreset(
            brand = "Renault",
            model = "Sandero / Logan / Duster (2015+)",
            years = "2015–2024",
            displacementL = 1.6,
            redlineRpm = 6200,
            protocols = listOf("6", "5", "4"),
        ),
        VehiclePreset(
            brand = "Renault",
            model = "Duster 2.0 16V (F4R)",
            years = "2012–2021",
            displacementL = 2.0,
            redlineRpm = 6500,
            protocols = listOf("6", "5", "4", "3"),
        ),
        VehiclePreset(
            brand = "Renault",
            model = "Clio / Kangoo / Megane (K4M/K7M)",
            years = "2002–2013",
            displacementL = 1.6,
            redlineRpm = 6200,
            protocols = listOf("5", "4", "3", "6"),
        ),

        // Subaru
        VehiclePreset(
            brand = "Subaru",
            model = "Impreza G4 2.0i (FB20)",
            years = "2012–2016",
            displacementL = 2.0,
            redlineRpm = 6500,
            protocols = listOf("6", "3"),
        ),
        VehiclePreset(
            brand = "Subaru",
            model = "Forester / XV 2.0i (FB20)",
            years = "2011–2020",
            displacementL = 2.0,
            redlineRpm = 6500,
            protocols = listOf("6"),
        ),
        VehiclePreset(
            brand = "Subaru",
            model = "Legacy / Outback 2.5i (EJ25/FB25)",
            years = "2008–2020",
            displacementL = 2.5,
            redlineRpm = 6500,
            protocols = listOf("6", "3"),
        ),

        // Chevrolet
        VehiclePreset(
            brand = "Chevrolet",
            model = "Spark / Sail / Aveo",
            years = "2007–2018",
            displacementL = 1.4,
            redlineRpm = 6200,
            protocols = listOf("6", "5", "3", "2"),
        ),
        VehiclePreset(
            brand = "Chevrolet",
            model = "Onix / Tracker / Cruze",
            years = "2013–2024",
            displacementL = 1.4,
            redlineRpm = 6500,
            protocols = listOf("6", "7"),
        ),

        // Mazda
        VehiclePreset(
            brand = "Mazda",
            model = "Mazda 2 / 3 / CX-5 (Skyactiv)",
            years = "2013–2024",
            displacementL = 2.0,
            redlineRpm = 6500,
            protocols = listOf("6"),
        ),
        VehiclePreset(
            brand = "Mazda",
            model = "Mazda 3 / 6 (anteriores)",
            years = "2004–2013",
            displacementL = 2.0,
            redlineRpm = 6500,
            protocols = listOf("6", "1", "3"),
        ),

        // Nissan
        VehiclePreset(
            brand = "Nissan",
            model = "March / Versa / Sentra",
            years = "2010–2024",
            displacementL = 1.6,
            redlineRpm = 6500,
            protocols = listOf("6", "3", "5"),
        ),

        // Toyota
        VehiclePreset(
            brand = "Toyota",
            model = "Corolla / Yaris / Hilux / Prado",
            years = "2006–2024",
            displacementL = 1.8,
            redlineRpm = 6400,
            protocols = listOf("6", "5", "3"),
        ),

        // Kia / Hyundai
        VehiclePreset(
            brand = "Kia",
            model = "Picanto / Rio / Cerato / Sportage",
            years = "2008–2024",
            displacementL = 1.6,
            redlineRpm = 6500,
            protocols = listOf("6", "5", "3"),
        ),
        VehiclePreset(
            brand = "Hyundai",
            model = "i10 / Accent / Elantra / Tucson",
            years = "2008–2024",
            displacementL = 1.6,
            redlineRpm = 6500,
            protocols = listOf("6", "5", "3"),
        ),

        // Ford / VW / Suzuki / Peugeot
        VehiclePreset(
            brand = "Ford",
            model = "Fiesta / Focus / EcoSport / Ranger",
            years = "2008–2024",
            displacementL = 1.6,
            redlineRpm = 6500,
            protocols = listOf("6", "1", "7"),
        ),
        VehiclePreset(
            brand = "Volkswagen",
            model = "Gol / Jetta / Polo / Tiguan",
            years = "2006–2024",
            displacementL = 1.6,
            redlineRpm = 6500,
            protocols = listOf("6", "5", "3"),
        ),
        VehiclePreset(
            brand = "Suzuki",
            model = "Swift / Vitara / Jimny",
            years = "2008–2024",
            displacementL = 1.6,
            redlineRpm = 6500,
            protocols = listOf("6", "5", "3"),
        ),
        VehiclePreset(
            brand = "Peugeot",
            model = "206 / 207 / 208 / 301 / 3008",
            years = "2004–2024",
            displacementL = 1.6,
            redlineRpm = 6500,
            protocols = listOf("6", "5", "4", "3"),
        ),
    )

    /** Prefijos WMI (3 primeros caracteres del VIN) → Marca. */
    private val wmiBrand: Map<String, String> = mapOf(
        "9FB" to "Renault", // Sofasa Colombia (Sandero, Logan, Duster)
        "VF1" to "Renault",
        "UU1" to "Renault", // Dacia / Renault
        "8A1" to "Renault", // Renault Argentina
        "93Y" to "Renault", // Renault Brasil
        "JF1" to "Subaru",
        "JF2" to "Subaru",
        "4S3" to "Subaru",
        "4S4" to "Subaru",
        "9BW" to "Volkswagen",
        "3VW" to "Volkswagen",
        "WVW" to "Volkswagen",
        "1G1" to "Chevrolet",
        "2G1" to "Chevrolet",
        "9BG" to "Chevrolet",
        "8AG" to "Chevrolet",
        "KL1" to "Chevrolet",
        "3N1" to "Nissan",
        "JN1" to "Nissan",
        "1N4" to "Nissan",
        "JM1" to "Mazda",
        "JMZ" to "Mazda",
        "3MZ" to "Mazda",
        "JTD" to "Toyota",
        "JTE" to "Toyota",
        "JTN" to "Toyota",
        "9BR" to "Toyota",
        "8AJ" to "Toyota",
        "KNA" to "Kia",
        "KND" to "Kia",
        "3KP" to "Kia",
        "KMH" to "Hyundai",
        "KM8" to "Hyundai",
        "9BH" to "Hyundai",
        "1FA" to "Ford",
        "1FM" to "Ford",
        "1FT" to "Ford",
        "3FA" to "Ford",
        "9BF" to "Ford",
        "WF0" to "Ford",
        "JS2" to "Suzuki",
        "TSM" to "Suzuki",
        "MA3" to "Suzuki",
        "VF3" to "Peugeot",
        "8AD" to "Peugeot",
        "VF7" to "Citroën",
        "JHM" to "Honda",
        "1HG" to "Honda",
        "93H" to "Honda",
        "JA3" to "Mitsubishi",
        "JA4" to "Mitsubishi",
    )

    fun brandFromVin(vin: String?): String? {
        if (vin == null || vin.length < 3) return null
        return wmiBrand[vin.take(3).uppercase()]
    }

    fun presetsForBrand(brand: String): List<VehiclePreset> =
        presets.filter { it.brand.equals(brand, ignoreCase = true) }

    /**
     * Orden de protocolos a intentar en fallback cuando ATSP0 no logra conectar.
     * Incluye primero los protocolos típicos de KWP2000 y CAN que suelen fallar en auto-búsqueda.
     */
    val fallbackProtocols: List<Pair<String, String>> = listOf(
        "6" to "CAN 11-bit 500 kbps (ISO 15765-4)",
        "5" to "KWP2000 inicio rápido (ISO 14230-4)",
        "4" to "KWP2000 inicio lento (ISO 14230-4)",
        "3" to "ISO 9141-2 (K-Line)",
        "7" to "CAN 29-bit 500 kbps (ISO 15765-4)",
        "8" to "CAN 11-bit 250 kbps (ISO 15765-4)",
        "9" to "CAN 29-bit 250 kbps (ISO 15765-4)",
    )
}
