package com.ordexa.backend.accounts.domain.service

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/** RNF-05: cada intento se cuenta antes de comprobar la contraseña, en una sola operación atómica. */
class IntentosLogin(
    private val reloj: Clock,
    private val maxFallos: Int = 5,
    private val ventana: Duration = Duration.ofMinutes(15),
    private val maxEntradas: Int = 10_000,
) {
    private data class Estado(val fallos: Int, val inicio: Instant)

    private val estados = ConcurrentHashMap<String, Estado>()

    fun registrarIntento(correo: String): Long {
        val ahora = reloj.instant()
        val nuevo = estados.compute(correo) { _, actual ->
            if (actual == null || caducado(actual, ahora)) Estado(1, ahora) else actual.copy(fallos = actual.fallos + 1)
        }
        if (estados.size > maxEntradas) purgarCaducados(ahora)
        return if (nuevo == null || nuevo.fallos <= maxFallos) 0L else segundosRestantes(nuevo, ahora)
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
        return segundosRestantes(estado, ahora)
    }

    private fun segundosRestantes(estado: Estado, ahora: Instant): Long =
        maxOf(1L, Duration.between(ahora, estado.inicio.plus(ventana)).seconds)

    private fun caducado(estado: Estado, ahora: Instant): Boolean = ! ahora.isBefore(estado.inicio.plus(ventana))

    private fun purgarCaducados(ahora: Instant) {
        estados.entries.removeIf { caducado(it.value, ahora) }
    }
}
