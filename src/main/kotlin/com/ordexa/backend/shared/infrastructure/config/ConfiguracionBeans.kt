package com.ordexa.backend.shared.infrastructure.config

import com.nimbusds.jose.jwk.source.ImmutableSecret
import com.nimbusds.jose.proc.SecurityContext
import com.ordexa.backend.accounts.application.port.outbound.CifradorContrasenas
import com.ordexa.backend.accounts.application.port.outbound.EmisorToken
import com.ordexa.backend.accounts.application.port.outbound.RepositorioInventarios
import com.ordexa.backend.accounts.application.port.outbound.RepositorioListaAutorizada
import com.ordexa.backend.accounts.application.port.outbound.RepositorioMembresias
import com.ordexa.backend.accounts.application.port.outbound.RepositorioUsuarios
import com.ordexa.backend.accounts.application.service.ServicioAprobacion
import com.ordexa.backend.accounts.application.service.ServicioConsultaUsuario
import com.ordexa.backend.accounts.application.service.ServicioMembresia
import com.ordexa.backend.accounts.application.service.ServicioMiembros
import com.ordexa.backend.accounts.application.service.ServicioMisInventarios
import com.ordexa.backend.accounts.application.service.ServicioRegistro
import com.ordexa.backend.accounts.application.service.ServicioSemilla
import com.ordexa.backend.accounts.application.service.ServicioSesion
import com.ordexa.backend.accounts.domain.service.IntentosLogin
import com.ordexa.backend.shared.domain.exception.ErrorConfiguracion
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import java.time.Clock
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

/** Aquí se conectan los servicios de la capa de aplicación, que no conocen Spring, con sus adaptadores. */
@Configuration
@EnableConfigurationProperties(PropiedadesOrdexa::class)
class ConfiguracionBeans {

    @Bean
    fun reloj(): Clock = Clock.systemUTC()

    @Bean
    fun claveToken(propiedades: PropiedadesOrdexa): SecretKey {
        val bytes = propiedades.token.secreto.toByteArray(Charsets.UTF_8)
        if (bytes.size < 32) {
            throw ErrorConfiguracion("ORDEXA_TOKEN_SECRETO debe tener al menos 32 caracteres")
        }
        return SecretKeySpec(bytes, "HmacSHA256")
    }

    @Bean
    fun codificadorJwt(clave: SecretKey): JwtEncoder = NimbusJwtEncoder(ImmutableSecret<SecurityContext>(clave))

    @Bean
    fun decodificadorJwt(clave: SecretKey, propiedades: PropiedadesOrdexa): JwtDecoder {
        val decodificador = NimbusJwtDecoder.withSecretKey(clave).macAlgorithm(MacAlgorithm.HS256).build()
        decodificador.setJwtValidator(JwtValidators.createDefaultWithIssuer(propiedades.token.emisor))
        return decodificador
    }

    @Bean
    fun intentosLogin(reloj: Clock) = IntentosLogin(reloj)

    @Bean
    fun servicioRegistro(usuarios: RepositorioUsuarios, cifrador: CifradorContrasenas, reloj: Clock) =
        ServicioRegistro(usuarios, cifrador, reloj)

    @Bean
    fun servicioSesion(
        usuarios: RepositorioUsuarios,
        cifrador: CifradorContrasenas,
        emisor: EmisorToken,
        intentos: IntentosLogin,
    ) = ServicioSesion(usuarios, cifrador, emisor, intentos)

    @Bean
    fun servicioAprobacion(
        usuarios: RepositorioUsuarios,
        autorizados: RepositorioListaAutorizada,
        membresias: RepositorioMembresias,
        reloj: Clock,
    ) = ServicioAprobacion(usuarios, autorizados, membresias, reloj)

    @Bean
    fun servicioMiembros(usuarios: RepositorioUsuarios, membresias: RepositorioMembresias, reloj: Clock) =
        ServicioMiembros(usuarios, membresias, reloj)

    @Bean
    fun servicioMisInventarios(membresias: RepositorioMembresias, inventarios: RepositorioInventarios) =
        ServicioMisInventarios(membresias, inventarios)

    @Bean
    fun servicioMembresia(membresias: RepositorioMembresias) = ServicioMembresia(membresias)

    @Bean
    fun servicioConsultaUsuario(usuarios: RepositorioUsuarios) = ServicioConsultaUsuario(usuarios)

    @Bean
    fun servicioSemilla(
        usuarios: RepositorioUsuarios,
        autorizados: RepositorioListaAutorizada,
        inventarios: RepositorioInventarios,
        membresias: RepositorioMembresias,
        cifrador: CifradorContrasenas,
        reloj: Clock,
    ) = ServicioSemilla(usuarios, autorizados, inventarios, membresias, cifrador, reloj)
}
