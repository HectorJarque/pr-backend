package org.example.backend.prueba.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.client.j2se.MatrixToImageWriter
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.ByteArrayOutputStream
import java.util.UUID

/** Genera el PNG del QR de un objeto con ZXing. Corrección de errores Q, pensada para etiquetas que se ensucian. */
class QrGenerador(private val lado: Int = 400) {

    fun generar(id: UUID): ByteArray {
        val pistas = mapOf<EncodeHintType, Any>(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.Q,
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val matriz = QRCodeWriter().encode(ContenidoQr.crear(id), BarcodeFormat.QR_CODE, lado, lado, pistas)
        val salida = ByteArrayOutputStream()
        MatrixToImageWriter.writeToStream(matriz, "PNG", salida)
        return salida.toByteArray()
    }
}
