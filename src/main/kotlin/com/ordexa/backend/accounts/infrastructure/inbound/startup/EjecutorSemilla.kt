package com.ordexa.backend.accounts.infrastructure.inbound.startup

import com.ordexa.backend.accounts.application.command.AdminSemilla
import com.ordexa.backend.accounts.application.port.inbound.SembrarAdministradores
import com.ordexa.backend.shared.infrastructure.config.PropiedadesOrdexa
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component

/** Al arrancar crea los Admin configurados (RF-08). Si falta una contraseña, el arranque falla. */
@Component
@Order(2)
class EjecutorSemilla(
    private val sembrar: SembrarAdministradores,
    private val propiedades: PropiedadesOrdexa,
) : ApplicationRunner {

    private val registro = LoggerFactory.getLogger(EjecutorSemilla::class.java)

    override fun run(args: ApplicationArguments) {
        val admins = propiedades.semilla.administradores.map { AdminSemilla(it.correo, it.contrasena, it.nombreInventario) }
        if (admins.isEmpty()) {
            registro.warn("No hay administradores iniciales configurados")
            return
        }
        val resultado = sembrar.sembrar(admins)
        registro.info("Semilla de administradores: {} creados, {} existentes", resultado.creados, resultado.existentes)
    }
}
