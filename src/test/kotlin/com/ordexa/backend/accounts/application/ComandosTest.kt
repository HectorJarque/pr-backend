package com.ordexa.backend.accounts.application

import com.ordexa.backend.accounts.application.command.AdminSemilla
import com.ordexa.backend.accounts.application.command.ComandoLogin
import com.ordexa.backend.accounts.application.command.ComandoRegistro
import com.ordexa.backend.accounts.application.dto.ResultadoSesion
import com.ordexa.backend.accounts.application.port.outbound.TokenEmitido
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.accounts.domain.model.Usuario
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertFalse

class ComandosTest {
    private val secreto = "secreto-que-no-debe-salir"

    @Test
    fun `RNF-01 la contrasena no aparece al convertir un comando en texto`() {
        assertFalse(ComandoRegistro("test.user@example.com", secreto).toString().contains(secreto))
        assertFalse(ComandoLogin("test.user@example.com", secreto).toString().contains(secreto))
        assertFalse(AdminSemilla("admin.test@example.com", secreto, "Inventario").toString().contains(secreto))
    }

    @Test
    fun `RNF-01 el token y el hash no aparecen al convertir en texto`() {
        val ahora = Instant.parse("2026-12-20T10:00:00Z")
        assertFalse(ResultadoSesion("u1", secreto, ahora).toString().contains(secreto))
        assertFalse(TokenEmitido(secreto, ahora).toString().contains(secreto))
        assertFalse(
            Usuario("u1", "test.user@example.com", secreto, EstadoUsuario.ACTIVA, ahora).toString().contains(secreto)
        )
    }
}
