package mx.avantcode.control.android.jornada

import android.content.Context
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/**
 * Lector de QR de Google (Play Services): abre su propia pantalla de cámara, sin pedir el permiso
 * de cámara a la app y sin guardar imágenes. El módulo se descarga con la app (ver el manifiesto).
 */
object LectorQR {
    fun leer(contexto: Context, alLeer: (String?) -> Unit, alFallar: (String) -> Unit) {
        val opciones = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        GmsBarcodeScanning.getClient(contexto, opciones)
            .startScan()
            .addOnSuccessListener { alLeer(it.rawValue) }
            .addOnFailureListener {
                alFallar("No se pudo abrir el lector de QR. Revisa que Google Play Services esté actualizado o usa tu número y PIN en el kiosco.")
            }
    }
}
