package mx.avantcode.control.android.jornada

import android.content.Context
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import mx.avantcode.control.jornada.HOY_ERROR_LECTOR_QR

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
                alFallar(HOY_ERROR_LECTOR_QR)
            }
    }
}
