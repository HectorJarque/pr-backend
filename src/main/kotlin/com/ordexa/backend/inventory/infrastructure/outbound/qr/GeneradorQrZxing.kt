package com.ordexa.backend.inventory.infrastructure.outbound.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.client.j2se.MatrixToImageWriter
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.ordexa.backend.inventory.application.port.outbound.GeneradorQr
import com.ordexa.backend.inventory.domain.model.ContenidoQr
import org.springframework.stereotype.Component
import java.io.ByteArrayOutputStream
import java.util.UUID

@Component
class GeneradorQrZxing : GeneradorQr {
    override fun generar(objetoId: String): ByteArray {
        val pistas = mapOf<EncodeHintType, Any>(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.Q,
            EncodeHintType.MARGIN to 2,
        )
        val texto = ContenidoQr.crear(UUID.fromString(objetoId))
        val matriz = QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, LADO, LADO, pistas)
        val salida = ByteArrayOutputStream()
        MatrixToImageWriter.writeToStream(matriz, "PNG", salida)
        return salida.toByteArray()
    }

    private companion object {
        const val LADO = 400
    }
}
