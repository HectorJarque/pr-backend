package com.ordexa.backend.inventory.infrastructure.outbound.image

import com.ordexa.backend.inventory.application.port.outbound.ProcesadorFotos
import com.ordexa.backend.inventory.domain.exception.CodigosInventario
import com.ordexa.backend.inventory.domain.model.FotoProcesada
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import com.ordexa.backend.shared.domain.exception.FormatoNoAdmitido
import net.coobird.thumbnailator.Thumbnails
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

/** Valida por el contenido real, reduce a 1024 px y devuelve siempre JPEG (RF-15). */
class ProcesadorImagenThumbnailator(
    private val ladoMaximo: Int = 1024,
    private val limiteBytes: Int = 300 * 1024,
    private val pixelesMaximos: Long = 50_000_000L,
) : ProcesadorFotos {
    private data class Cabecera(val formato: String, val ancho: Int, val alto: Int)

    override fun procesar(original: ByteArray, tipo: String?): FotoProcesada {
        if (tipo !in TIPOS) noAdmitido()
        val cabecera = leerCabecera(original)
        if (cabecera.formato !in FORMATOS) noAdmitido()
        if (cabecera.ancho.toLong() * cabecera.alto > pixelesMaximos) {
            invalida(CodigosInventario.IMAGEN_DEMASIADO_GRANDE, "La imagen tiene demasiados píxeles")
        }
        val imagen = try {
            reducir(original, cabecera)
        } catch (e: Exception) {
            noEsImagen()
        }
        var calidad = 85
        var bytes = comprimir(imagen, calidad)
        while (bytes.size > limiteBytes && calidad > 45) {
            calidad -= 10
            bytes = comprimir(imagen, calidad)
        }
        return FotoProcesada(bytes, imagen.width, imagen.height, bytes.size <= limiteBytes)
    }

    private fun leerCabecera(bytes: ByteArray): Cabecera =
        try {
            ImageIO.createImageInputStream(ByteArrayInputStream(bytes))!!.use { flujo ->
                val lector = ImageIO.getImageReaders(flujo).next()
                try {
                    lector.input = flujo
                    Cabecera(lector.formatName.lowercase(), lector.getWidth(0), lector.getHeight(0))
                } finally {
                    lector.dispose()
                }
            }
        } catch (e: Exception) {
            noEsImagen()
        }

    private fun reducir(original: ByteArray, cabecera: Cabecera): BufferedImage {
        val lado = maxOf(cabecera.ancho, cabecera.alto)
        val escala = if (lado <= ladoMaximo) 1.0 else ladoMaximo.toDouble() / lado
        if (cabecera.formato == "jpeg") {
            return Thumbnails.of(ByteArrayInputStream(original)).scale(escala).asBufferedImage()
        }
        val origen = ImageIO.read(ByteArrayInputStream(original))!!
        val lienzo = BufferedImage(origen.width, origen.height, BufferedImage.TYPE_INT_RGB)
        val dibujo = lienzo.createGraphics()
        dibujo.drawImage(origen, 0, 0, Color.WHITE, null)
        dibujo.dispose()
        return Thumbnails.of(lienzo).scale(escala).asBufferedImage()
    }

    private fun comprimir(imagen: BufferedImage, calidad: Int): ByteArray {
        val salida = ByteArrayOutputStream()
        Thumbnails.of(imagen).scale(1.0).outputFormat("jpg").outputQuality(calidad / 100.0).toOutputStream(salida)
        return salida.toByteArray()
    }

    private fun noAdmitido(): Nothing =
        throw FormatoNoAdmitido(CodigosInventario.FORMATO_NO_ADMITIDO, "Formato no admitido. Usa JPG, PNG o WebP")

    private fun noEsImagen(): Nothing =
        invalida(CodigosInventario.NO_ES_UNA_IMAGEN, "El archivo no es una imagen válida")

    private fun invalida(codigo: String, mensaje: String): Nothing =
        throw ErrorValidacion(codigo, mensaje, listOf("foto"))

    private companion object {
        val TIPOS = setOf("image/jpeg", "image/png", "image/webp")
        val FORMATOS = setOf("jpeg", "png", "webp")

        init {
            ImageIO.scanForPlugins()
            ImageIO.setUseCache(false)
        }
    }
}
