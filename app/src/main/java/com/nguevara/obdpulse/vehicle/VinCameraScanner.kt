package com.nguevara.obdpulse.vehicle

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Extrae el VIN de 17 caracteres desde una foto (por ejemplo de la tarjeta de propiedad
 * o placa del vehículo) usando ML Kit Text Recognition totalmente offline en el dispositivo.
 */
object VinCameraScanner {

    fun createTempPhotoUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "vin_scan_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    suspend fun extractVinFromUri(context: Context, uri: Uri): String? {
        val image = InputImage.fromFilePath(context, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val text = suspendCancellableCoroutine<String> { cont ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.text)
                }
                .addOnFailureListener { ex ->
                    if (cont.isActive) cont.resumeWithException(ex)
                }
        }
        return findVinInText(text)
    }

    /**
     * Busca un VIN válido de 17 caracteres en el texto OCR.
     * Tolera espacios/guiones intercalados y confusiones típicas de OCR (O/Q → 0, I → 1).
     */
    fun findVinInText(rawText: String): String? {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val candidates = mutableListOf<String>()

        // 1. Tokens limpios por línea (eliminando espacios y guiones)
        for (line in lines) {
            val upper = line.uppercase(Locale.US)
            // Si la línea menciona VIN/CHASIS/SERIE, darle prioridad
            val cleaned = upper.replace(Regex("[^A-Z0-9]"), "")
            extractSubstrings17(cleaned, candidates)

            // También por palabras separadas
            for (word in upper.split(Regex("\\s+"))) {
                val w = word.replace(Regex("[^A-Z0-9]"), "")
                extractSubstrings17(w, candidates)
            }
        }

        // Primero buscar coincidencia exacta válida
        candidates.firstOrNull { VinDecoder.isValid(it) }?.let { return it }

        // Segundo intento: corregir confusiones OCR frecuentes (O->0, I->1, Q->0)
        for (c in candidates) {
            val normalized = c.replace('O', '0').replace('Q', '0').replace('I', '1')
            if (VinDecoder.isValid(normalized)) return normalized
        }

        // Fallback: primer candidato de 17 caracteres que parezca VIN (empieza con dígito o letra de país válida)
        return candidates.firstOrNull { it.length == 17 && !it.contains('I') && !it.contains('O') && !it.contains('Q') }
    }

    private fun extractSubstrings17(text: String, out: MutableList<String>) {
        if (text.length < 17) return
        if (text.length == 17) {
            out += text
            return
        }
        for (i in 0..(text.length - 17)) {
            out += text.substring(i, i + 17)
        }
    }
}
