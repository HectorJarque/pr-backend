package org.example.backend.prueba

import net.coobird.thumbnailator.Thumbnails
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.imageio.ImageIO

/** Error de validacion de una foto. `estado` es el codigo HTTP que le corresponde (RF-15). */
class FotoInvalidaException(val estado: Int, val codigo: String, mensaje: String) : RuntimeException(mensaje)

data class FotoProcesada(
    val bytes: ByteArray,
    val ancho: Int,
    val alto: Int,
    val calidad: Double,
    val formatoOrigen: String,
    val cabeEnLimite: Boolean,
)

private data class Cabecera(val formato: String, val ancho: Int, val alto: Int)

/**
 * Valida, reduce y comprime una foto. Siempre devuelve JPEG.
 * No conoce MongoDB ni HTTP: solo bytes dentro y bytes fuera (por eso es facil de probar).
 */
class FotoProcesador(
    private val ladoMaximo: Int = 1024,          // RF-15 (propuesta)
    private val limiteBytes: Int = 300 * 1024,   // RNF-03 (propuesta)
    private val maxPixeles: Long = 50_000_000L,  // proteccion contra imagenes que revientan la memoria (propuesta)
) {
    fun procesar(original: ByteArray, tipoDeclarado: String?): FotoProcesada {
        if (tipoDeclarado == null || tipoDeclarado !in TIPOS_PERMITIDOS) {
            throw FotoInvalidaException(415, "FORMATO_NO_ADMITIDO", "Formato no admitido. Usa JPG, PNG o WebP.")
        }
        try {
            val cabecera = leerCabecera(original)
            if (cabecera.formato !in FORMATOS_PERMITIDOS) {
                throw FotoInvalidaException(415, "FORMATO_NO_ADMITIDO", "Formato no admitido. Usa JPG, PNG o WebP.")
            }
            if (cabecera.ancho.toLong() * cabecera.alto > maxPixeles) {
                throw FotoInvalidaException(400, "IMAGEN_DEMASIADO_GRANDE", "La imagen tiene demasiados pixeles.")
            }
            return codificar(reducir(original, cabecera), cabecera.formato)
        } catch (e: FotoInvalidaException) {
            throw e
        } catch (e: IOException) {
            throw noEsImagen()
        } catch (e: RuntimeException) {
            throw noEsImagen()
        }
    }

    private fun noEsImagen() = FotoInvalidaException(400, "NO_ES_UNA_IMAGEN", "El archivo no es una imagen valida.")

    /** Lee formato y tamano real mirando el contenido, sin fiarse de la extension ni del tipo declarado. */
    private fun leerCabecera(bytes: ByteArray): Cabecera {
        val flujo = ImageIO.createImageInputStream(ByteArrayInputStream(bytes)) ?: throw noEsImagen()
        flujo.use {
            val lectores = ImageIO.getImageReaders(it)
            if (!lectores.hasNext()) throw noEsImagen()
            val lector = lectores.next()
            try {
                lector.setInput(it)
                return Cabecera(lector.formatName.lowercase(), lector.getWidth(0), lector.getHeight(0))
            } finally {
                lector.dispose()
            }
        }
    }

    private fun reducir(original: ByteArray, cabecera: Cabecera): BufferedImage {
        val lado = maxOf(cabecera.ancho, cabecera.alto)
        val escala = if (lado <= ladoMaximo) 1.0 else ladoMaximo.toDouble() / lado // nunca se agranda
        return if (cabecera.formato == "jpeg") {
            // Se pasa el flujo (no la imagen ya leida) para que Thumbnailator lea la orientacion EXIF del movil
            Thumbnails.of(ByteArrayInputStream(original)).scale(escala).asBufferedImage()
        } else {
            val imagen = ImageIO.read(ByteArrayInputStream(original)) ?: throw noEsImagen()
            Thumbnails.of(aplanar(imagen)).scale(escala).asBufferedImage()
        }
    }

    /** JPEG no admite transparencia: se pinta sobre fondo blanco para que no quede negro. */
    private fun aplanar(origen: BufferedImage): BufferedImage {
        val lienzo = BufferedImage(origen.width, origen.height, BufferedImage.TYPE_INT_RGB)
        val g = lienzo.createGraphics()
        try {
            g.color = Color.WHITE
            g.fillRect(0, 0, origen.width, origen.height)
            g.drawImage(origen, 0, 0, null)
        } finally {
            g.dispose()
        }
        return lienzo
    }

    /** Baja la calidad de 85 a 45 de 10 en 10 hasta cumplir el limite. Si no llega, devuelve la mejor version posible. */
    private fun codificar(imagen: BufferedImage, formatoOrigen: String): FotoProcesada {
        var calidad = 85
        var bytes = comprimir(imagen, calidad / 100.0)
        while (bytes.size > limiteBytes && calidad > 45) {
            calidad -= 10
            bytes = comprimir(imagen, calidad / 100.0)
        }
        return FotoProcesada(bytes, imagen.width, imagen.height, calidad / 100.0, formatoOrigen, bytes.size <= limiteBytes)
    }

    private fun comprimir(imagen: BufferedImage, calidad: Double): ByteArray {
        val salida = ByteArrayOutputStream()
        Thumbnails.of(imagen).scale(1.0).outputFormat("jpg").outputQuality(calidad).toOutputStream(salida)
        return salida.toByteArray()
    }

    private companion object {
        val TIPOS_PERMITIDOS = setOf("image/jpeg", "image/png", "image/webp")
        val FORMATOS_PERMITIDOS = setOf("jpeg", "png", "webp")

        init {
            ImageIO.setUseCache(false) // evita archivos temporales en disco dentro del contenedor
        }
    }
}
