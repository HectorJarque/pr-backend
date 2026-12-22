package com.ordexa.backend.inventory.infrastructure

import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.client.j2se.BufferedImageLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.ordexa.backend.inventory.application.port.outbound.ProcesadorFotos
import com.ordexa.backend.inventory.domain.model.FotoProcesada
import com.ordexa.backend.inventory.infrastructure.outbound.image.PoolProcesadoFotos
import com.ordexa.backend.inventory.infrastructure.outbound.image.ProcesadorImagenThumbnailator
import com.ordexa.backend.inventory.infrastructure.outbound.qr.GeneradorQrZxing
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import com.ordexa.backend.shared.domain.exception.FormatoNoAdmitido
import com.ordexa.backend.shared.domain.exception.ServidorOcupado
import com.ordexa.backend.support.imagenDePrueba
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FotosYQrTest {
    private val procesador = ProcesadorImagenThumbnailator()

    @Test
    fun `RF-15 una imagen grande se reduce a 1024 px y menos de 300 KB`() {
        val foto = procesador.procesar(imagenDePrueba(2000, 1500, "png"), "image/png")
        assertEquals(1024, foto.ancho)
        assertEquals(768, foto.alto)
        assertTrue(foto.bytes.size < 300 * 1024)
    }

    @Test
    fun `RF-15 un WebP se acepta`() {
        val webp = javaClass.getResourceAsStream("/fotos/ejemplo.webp")!!.readBytes()
        assertTrue(procesador.procesar(webp, "image/webp").bytes.isNotEmpty())
    }

    @Test
    fun `RF-15 un formato no admitido o un contenido falso se rechazan`() {
        assertFailsWith<FormatoNoAdmitido> { procesador.procesar(ByteArray(10), "application/pdf") }
        assertFailsWith<FormatoNoAdmitido> { procesador.procesar(imagenDePrueba(10, 10, "gif"), "image/jpeg") }
        assertFailsWith<ErrorValidacion> { procesador.procesar("%PDF-1.4".toByteArray(), "image/jpeg") }
    }

    @Test
    fun `RF-15 una imagen de 64 millones de pixeles se rechaza`() {
        val imagen = BufferedImage(8000, 8000, BufferedImage.TYPE_BYTE_BINARY)
        val png = ByteArrayOutputStream().also { ImageIO.write(imagen, "png", it) }.toByteArray()
        val error = assertFailsWith<ErrorValidacion> { procesador.procesar(png, "image/png") }
        assertEquals("IMAGEN_DEMASIADO_GRANDE", error.codigo)
    }

    @Test
    fun `RF-19 el QR se decodifica como ordexa y el UUID`() {
        val id = UUID.randomUUID().toString()
        val imagen = ImageIO.read(ByteArrayInputStream(GeneradorQrZxing().generar(id)))
        val texto = MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(BufferedImageLuminanceSource(imagen)))).text
        assertEquals("ordexa:$id", texto)
    }

    @Test
    fun `RNF-13 nunca hay mas de 2 fotos a la vez y con la cola llena se rechaza`() {
        val abrir = CountDownLatch(1)
        val dentro = AtomicInteger()
        val maximo = AtomicInteger()
        val lento = object : ProcesadorFotos {
            override fun procesar(original: ByteArray, tipo: String?): FotoProcesada {
                maximo.accumulateAndGet(dentro.incrementAndGet(), ::maxOf)
                abrir.await()
                dentro.decrementAndGet()
                return FotoProcesada(original, 1, 1, true)
            }
        }
        val pool = PoolProcesadoFotos(lento)
        val clientes = Executors.newFixedThreadPool(13)
        val tareas = (1..13).map { clientes.submit { pool.procesar(ByteArray(1), null) } }
        val limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (tareas.count { it.isDone } < 1 && System.nanoTime() < limite) Thread.sleep(10)
        abrir.countDown()
        val errores = tareas.mapNotNull { runCatching { it.get(10, TimeUnit.SECONDS) }.exceptionOrNull() }
        clientes.shutdown()
        pool.cerrar()

        assertEquals(1, errores.size)
        assertTrue(errores.single().cause is ServidorOcupado)
        assertEquals(2, maximo.get())
    }
}
