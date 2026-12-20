package com.ordexa.backend.accounts.application.service

import com.ordexa.backend.accounts.application.command.ComandoLogin
import com.ordexa.backend.accounts.application.dto.ResultadoSesion
import com.ordexa.backend.accounts.application.port.inbound.IniciarSesion
import com.ordexa.backend.accounts.application.port.outbound.CifradorContrasenas
import com.ordexa.backend.accounts.application.port.outbound.EmisorToken
import com.ordexa.backend.accounts.application.port.outbound.RepositorioUsuarios
import com.ordexa.backend.accounts.domain.exception.CodigosCuentas
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.accounts.domain.service.IntentosLogin
import com.ordexa.backend.accounts.domain.service.ReglasCredenciales
import com.ordexa.backend.shared.domain.exception.DemasiadasPeticiones
import com.ordexa.backend.shared.domain.exception.NoAutenticado
import com.ordexa.backend.shared.domain.exception.SinPermiso

/**
 * Un correo inexistente y una contraseña incorrecta dan el mismo error y tardan lo mismo, porque en el
 * primer caso se comprueba la contraseña contra un hash ficticio (RF-04).
 */
class ServicioSesion(
    private val usuarios: RepositorioUsuarios,
    private val cifrador: CifradorContrasenas,
    private val emisor: EmisorToken,
    private val intentos: IntentosLogin,
) : IniciarSesion {

    private val hashFicticio: String by lazy { cifrador.cifrar("contrasena-ficticia-para-igualar-tiempos") }

    override fun iniciar(comando: ComandoLogin): ResultadoSesion {
        val correo = ReglasCredenciales.normalizarCorreo(comando.correo)
        val espera = intentos.segundosBloqueado(correo)
        if (espera > 0) {
            throw DemasiadasPeticiones(
                CodigosCuentas.DEMASIADOS_INTENTOS,
                "Demasiados intentos fallidos. Inténtalo más tarde",
                espera,
            )
        }
        val usuario = usuarios.buscarPorCorreo(correo)
        val coincide = ReglasCredenciales.longitudAdmitida(comando.contrasena) &&
                cifrador.coincide(comando.contrasena, usuario?.hashContrasena ?: hashFicticio)
        if (usuario == null || ! coincide) {
            intentos.registrarFallo(correo)
            throw NoAutenticado(CodigosCuentas.CREDENCIALES_INCORRECTAS, "Credenciales incorrectas")
        }
        intentos.registrarExito(correo)
        if (usuario.estado == EstadoUsuario.PENDIENTE) {
            throw SinPermiso(CodigosCuentas.CUENTA_PENDIENTE, "La cuenta está pendiente de aprobación")
        }
        val token = emisor.emitir(usuario.id)
        return ResultadoSesion(usuario.id, token.token, token.expiraEn)
    }
}
