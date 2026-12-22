package com.ordexa.backend.accounts.infrastructure.outbound.security

import com.ordexa.backend.accounts.application.port.outbound.EmisorToken
import com.ordexa.backend.accounts.application.port.outbound.TokenEmitido
import com.ordexa.backend.shared.infrastructure.config.PropiedadesOrdexa
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration

/** El token solo lleva el id del usuario (campo `sub`) y la caducidad. El rol se consulta en cada petición. */
@Component
class EmisorTokenJwt(
    private val codificador: JwtEncoder,
    private val propiedades: PropiedadesOrdexa,
    private val reloj: Clock,
) : EmisorToken {

    override fun emitir(usuarioId: String): TokenEmitido {
        val ahora = reloj.instant()
        val caduca = ahora.plus(Duration.ofMinutes(propiedades.token.duracionMinutos))
        val datos = JwtClaimsSet.builder()
            .issuer(propiedades.token.emisor)
            .subject(usuarioId)
            .issuedAt(ahora)
            .expiresAt(caduca)
            .build()
        val cabecera = JwsHeader.with(MacAlgorithm.HS256).build()
        val token = codificador.encode(JwtEncoderParameters.from(cabecera, datos)).tokenValue
        return TokenEmitido(token, caduca)
    }
}
