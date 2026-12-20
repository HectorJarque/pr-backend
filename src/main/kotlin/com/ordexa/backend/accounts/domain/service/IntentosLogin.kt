package com.ordexa.backend.accounts.domain.service

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/**
 * Cuenta los fallos de login por correo (RNF-05). Seguro entre hilos: cada cambio es una
 * operación atómica sobre el mapa. La ventana empieza en el primer fallo.
 */
class IntentosLogin(
    private val reloj: Clock,
    private val maxFallos: Int = 5,
    private val ventana: Duration = Duration.ofMinutes(15),
    private val maxEntradas: Int = 10_000,
) {
    private data class Estado(val fallos: Int, val inicio: Instant)

    private val estados = ConcurrentHashMap<String, Estado>()

    fun registrarFallo(correo: String) {
        val ahora = reloj.instant()
        estados.compute(correo) { _, actual ->
            if (actual == null || caducado(actual, ahora)) Estado(1, ahora) else actual.copy(fallos = actual.fallos + 1)
        }
        if (estados.size > maxEntradas) purgarCaducados(ahora)
    }

    fun entradasEnMemoria(): Int = estados.size

    fun registrarExito(correo: String) {
        estados.remove(correo)
    }

    fun fallosRegistrados(correo: String): Int {
        val estado = estados[correo] ?: return 0
        return if (caducado(estado, reloj.instant())) 0 else estado.fallos
    }

    fun segundosBloqueado(correo: String): Long {
        val ahora = reloj.instant()
        val estado = estados[correo] ?: return 0L
        if (estado.fallos < maxFallos || caducado(estado, ahora)) return 0L
        return maxOf(1L, Duration.between(ahora, estado.inicio.plus(ventana)).seconds)
    }

    private fun caducado(estado: Estado, ahora: Instant): Boolean = ! ahora.isBefore(estado.inicio.plus(ventana))

    private fun purgarCaducados(ahora: Instant) {
        estados.entries.removeIf { caducado(it.value, ahora) }
    }
}
