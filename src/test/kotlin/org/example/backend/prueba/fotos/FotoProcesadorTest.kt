package org.example.backend.prueba.fotos

import org.example.backend.prueba.fotos.FotoInvalidaException
import org.example.backend.prueba.fotos.FotoProcesador
import org.example.backend.prueba.fotos.RegistroPruebas
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Pruebas P1, P3, P4 y P6 de la tarea 6. No necesitan MongoDB ni el tunel SSH. */
class FotoProcesadorTest {
    private val procesador = FotoProcesador()

    private fun recurso(nombre: String): ByteArray {
        val archivo = File("src/test/resources/fotos/$nombre")
        check(archivo.exists()) { "Falta ${archivo.path}. Copia ahi la foto de prueba (ver instrucciones de la tarea 6)." }
        return archivo.readBytes()
    }

    private fun escribir(imagen: BufferedImage, formato: String): ByteArray {
        val salida = ByteArrayOutputStream()
        ImageIO.write(imagen, formato, salida)
        return salida.toByteArray()
    }

    private fun pngConTransparencia(): ByteArray {
        val imagen = BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB) // empieza 100% transparente
        val g = imagen.createGraphics()
        g.color = Color.RED
        g.fillRect(300, 200, 200, 200)
        g.dispose()
        return escribir(imagen, "png")
    }

    @Test
    fun `RF-15 P1 foto real del movil queda por debajo de 300 KB y 1024 px`() {
        val original = recurso("foto-movil.jpg")
        val inicio = System.nanoTime()
        val r = procesador.procesar(original, "image/jpeg")
        val ms = (System.nanoTime() - inicio) / 1_000_000
        File(RegistroPruebas.carpeta(), "foto-movil-salida.jpg").writeBytes(r.bytes)
        RegistroPruebas.anotar(
            "P1 original=${original.size} B, guardada=${r.bytes.size} B, ${r.ancho}x${r.alto}, calidad=${r.calidad}, $ms ms",
        )
        assertTrue(r.bytes.size <= 300 * 1024, "La foto guardada pesa ${r.bytes.size} B y el limite es 307200 B")
        assertTrue(maxOf(r.ancho, r.alto) <= 1024, "El lado mayor es ${maxOf(r.ancho, r.alto)} px")
        assertTrue(r.bytes.size < original.size)
        assertEquals(0xFF.toByte(), r.bytes[0])
        assertEquals(0xD8.toByte(), r.bytes[1]) // empieza como un JPEG
    }

    @Test
    fun `RF-15 P3 PNG con transparencia se aplana sobre fondo blanco`() {
        val r = procesador.procesar(pngConTransparencia(), "image/png")
        val salida = ImageIO.read(ByteArrayInputStream(r.bytes))
        val pixel = Color(salida.getRGB(5, 5))
        RegistroPruebas.anotar("P3 PNG con transparencia: pixel de la esquina = $pixel, guardada=${r.bytes.size} B")
        assertTrue(pixel.red > 200 && pixel.green > 200 && pixel.blue > 200, "El fondo no es blanco: $pixel")
    }

    @Test
    fun `RF-15 P3 WebP se lee y se guarda como JPEG`() {
        val original = recurso("ejemplo.webp")
        val r = procesador.procesar(original, "image/webp")
        RegistroPruebas.anotar("P3 WebP original=${original.size} B, guardada=${r.bytes.size} B, ${r.ancho}x${r.alto}")
        assertTrue(r.ancho > 0 && maxOf(r.ancho, r.alto) <= 1024)
        assertEquals("webp", r.formatoOrigen)
    }

    @Test
    fun `RF-15 P4 un PDF renombrado como JPG se rechaza con 400`() {
        val pdf = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".toByteArray()
        val e = assertFailsWith<FotoInvalidaException> { procesador.procesar(pdf, "image/jpeg") }
        RegistroPruebas.anotar("P4 PDF como JPG: ${e.estado} ${e.codigo}")
        assertEquals(400, e.estado)
    }

    @Test
    fun `RF-15 P4 un PDF declarado como PDF se rechaza con 415`() {
        val pdf = "%PDF-1.4\n".toByteArray()
        val e = assertFailsWith<FotoInvalidaException> { procesador.procesar(pdf, "application/pdf") }
        RegistroPruebas.anotar("P4 PDF como PDF: ${e.estado} ${e.codigo}")
        assertEquals(415, e.estado)
    }

    @Test
    fun `RF-15 P4 un GIF real se rechaza con 415 aunque diga ser JPG`() {
        val gif = escribir(BufferedImage(50, 50, BufferedImage.TYPE_INT_RGB), "gif")
        assertEquals(415, assertFailsWith<FotoInvalidaException> { procesador.procesar(gif, "image/gif") }.estado)
        val e = assertFailsWith<FotoInvalidaException> { procesador.procesar(gif, "image/jpeg") }
        RegistroPruebas.anotar("P4 GIF como JPG: ${e.estado} ${e.codigo}")
        assertEquals(415, e.estado)
    }

    @Test
    fun `RF-15 P4 un JPG truncado se rechaza con 400`() {
        val roto = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()) + ByteArray(50)
        val e = assertFailsWith<FotoInvalidaException> { procesador.procesar(roto, "image/jpeg") }
        RegistroPruebas.anotar("P4 JPG truncado: ${e.estado} ${e.codigo}")
        assertEquals(400, e.estado)
    }

    @Test
    fun `RF-15 P4 una imagen con demasiados pixeles se rechaza con 400`() {
        val enorme = escribir(BufferedImage(8000, 8000, BufferedImage.TYPE_BYTE_GRAY), "png") // 64 millones de pixeles
        val e = assertFailsWith<FotoInvalidaException> { procesador.procesar(enorme, "image/png") }
        RegistroPruebas.anotar("P4 imagen de 64 MP: ${e.estado} ${e.codigo}")
        assertEquals(400, e.estado)
    }

    @Test
    fun `RF-15 P6 cinco fotos seguidas, midiendo el tiempo de cada una`() {
        val original = recurso("foto-movil.jpg")
        repeat(5) { i ->
            val inicio = System.nanoTime()
            val r = procesador.procesar(original, "image/jpeg")
            val ms = (System.nanoTime() - inicio) / 1_000_000
            RegistroPruebas.anotar("P6 foto ${i + 1}: $ms ms, guardada=${r.bytes.size} B")
        }
    }
}
