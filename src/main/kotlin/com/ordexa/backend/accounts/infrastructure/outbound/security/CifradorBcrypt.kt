package com.ordexa.backend.accounts.infrastructure.outbound.security

import com.ordexa.backend.accounts.application.port.outbound.CifradorContrasenas
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component

@Component
class CifradorBcrypt : CifradorContrasenas {
    private val codificador = BCryptPasswordEncoder()

    override fun cifrar(contrasena: String): String =
        codificador.encode(contrasena) ?: error("BCrypt no devolvió un hash")

    override fun coincide(contrasena: String, hash: String): Boolean = codificador.matches(contrasena, hash)
}
