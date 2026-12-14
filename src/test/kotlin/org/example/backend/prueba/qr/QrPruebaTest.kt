package org.example.backend.prueba.qr

import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.client.j2se.BufferedImageLuminanceSource
import com.google.zxing.common.HybridBinarizer
import org.example.backend.prueba.fotos.RegistroPruebas
import java.awt.Color
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/** Pruebas P10 a P12 de la tarea 6: generar el QR, validar su contenido y leerlo con una mancha. */
class QrPruebaTest {
    private val generador = QrGenerador()

    private fun decodificar(png: ByteArray): String {
        val imagen = ImageIO.read(ByteArrayInputStream(png))
        val mapa = BinaryBitmap(HybridBinarizer(BufferedImageLuminanceSource(imagen)))
        return MultiFormatReader().decode(mapa).text
    }

    @Test
    fun `RF-19 P10 el QR decodificado devuelve ordexa y el UUID del objeto`() {
        val id = UUID.randomUUID()
        val png = generador.generar(id)
        File(RegistroPruebas.carpeta(), "qr-ejemplo.png").writeBytes(png)
        val texto = decodificar(png)
        RegistroPruebas.anotar("P10 texto decodificado=$texto, PNG=${png.size} B")
        assertEquals("ordexa:$id", texto)
    }

    @Test
    fun `RF-19 P10 dos objetos distintos dan QR distintos`() {
        val a = decodificar(generador.generar(UUID.randomUUID()))
        val b = decodificar(generador.generar(UUID.randomUUID()))
        assertNotEquals(a, b)
    }

    @Test
    fun `RF-20 P11 solo se acepta ordexa seguido de un UUID v4 en minusculas`() {
        val id = UUID.randomUUID()
        assertEquals(id, ContenidoQr.leer("ordexa:$id"))
        val rechazados = listOf(
            "https://ordexa.hjarque.com/objetos/$id",
            "ordexa:esto-no-es-un-uuid",
            "ordexa:${id.toString().uppercase()}",
            " ordexa:$id",
            "ordexa:$id ",
            "ordexa:$id\n",
            "ORDEXA:$id",
            "ordexa:550e8400-e29b-11d4-a716-446655440000",
            "$id",
            "",
        )
        rechazados.forEach { assertNull(ContenidoQr.leer(it), "Debía rechazarse: '$it'") }
        RegistroPruebas.anotar("P11 aceptado 1 formato válido y rechazados ${rechazados.size} casos")
    }

    @Test
    fun `RF-19 P12 el QR se sigue leyendo con una mancha en el centro`() {
        val id = UUID.randomUUID()
        val imagen = ImageIO.read(ByteArrayInputStream(generador.generar(id)))
        val g = imagen.createGraphics()
        g.color = Color.BLACK
        g.fillRect(170, 170, 60, 60)
        g.dispose()
        val salida = ByteArrayOutputStream()
        ImageIO.write(imagen, "png", salida)
        val texto = decodificar(salida.toByteArray())
        RegistroPruebas.anotar("P12 mancha de 60x60 px sobre 400x400: texto=$texto")
        assertEquals("ordexa:$id", texto)
    }
}
