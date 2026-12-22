package com.ordexa.backend.accounts.infrastructure.inbound.security

import com.ordexa.backend.shared.infrastructure.inbound.web.ErrorApi
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.access.AccessDeniedHandler

/** Solo el registro y el login son públicos. El resto exige un token válido y devuelve errores con el formato común. */
@Configuration
class ConfiguracionSeguridad {

    @Bean
    fun cadenaApi(http: HttpSecurity, decodificador: JwtDecoder): SecurityFilterChain {
        val sinSesion = AuthenticationEntryPoint { _, respuesta, _ ->
            escribir(respuesta, 401, ErrorApi("NO_AUTENTICADO", "Hace falta iniciar sesión"))
        }
        val sinPermiso = AccessDeniedHandler { _, respuesta, _ ->
            escribir(respuesta, 403, ErrorApi("PERMISO_INSUFICIENTE", "No tienes permiso para esta acción"))
        }
        return http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests {
                it.requestMatchers(HttpMethod.POST, "/auth/registro", "/auth/login").permitAll()
                    .anyRequest().authenticated()
            }
            .oauth2ResourceServer { recurso ->
                recurso.jwt { jwt -> jwt.decoder(decodificador) }
                recurso.authenticationEntryPoint(sinSesion)
                recurso.accessDeniedHandler(sinPermiso)
            }
            .exceptionHandling { it.authenticationEntryPoint(sinSesion).accessDeniedHandler(sinPermiso) }
            .build()
    }

    private fun escribir(respuesta: HttpServletResponse, estado: Int, error: ErrorApi) {
        respuesta.status = estado
        respuesta.contentType = "application/json;charset=UTF-8"
        respuesta.writer.write(error.aJson())
    }
}
