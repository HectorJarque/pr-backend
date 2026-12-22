package com.ordexa.backend.inventory.infrastructure.outbound.image

import com.ordexa.backend.inventory.application.port.outbound.ProcesadorFotos
import com.ordexa.backend.inventory.domain.exception.CodigosInventario
import com.ordexa.backend.inventory.domain.model.FotoProcesada
import com.ordexa.backend.shared.domain.exception.ServidorOcupado
import jakarta.annotation.PreDestroy
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.stereotype.Component
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** RNF-13: como mucho 2 fotos procesándose y 10 en espera. */
@Component
class PoolProcesadoFotos(private val procesador: ProcesadorFotos) : ProcesadorFotos {
    @Autowired
    constructor() : this(ProcesadorImagenThumbnailator())

    private val registro = LoggerFactory.getLogger(PoolProcesadoFotos::class.java)
    private val pool = ThreadPoolExecutor(HILOS, HILOS, 0, TimeUnit.SECONDS, ArrayBlockingQueue(COLA))

    override fun procesar(original: ByteArray, tipo: String?): FotoProcesada {
        val tarea = try {
            pool.submit(Callable { procesador.procesar(original, tipo) })
        } catch (e: RejectedExecutionException) {
            throw ServidorOcupado(CodigosInventario.SERVIDOR_OCUPADO, "El servidor está ocupado")
        }
        val foto = try {
            tarea.get()
        } catch (e: ExecutionException) {
            throw e.cause ?: e
        }
        if (!foto.dentroDelLimite) registro.warn("Foto guardada por encima del límite: {} bytes", foto.bytes.size)
        return foto
    }

    @PreDestroy
    fun cerrar() {
        pool.shutdown()
    }

    companion object {
        const val HILOS = 2
        const val COLA = 10
    }
}
