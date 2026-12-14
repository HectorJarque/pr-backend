package org.example.backend.prueba.fotos

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework.core.annotation.Order
import org.springframework.data.mongodb.MongoDatabaseFactory
import org.springframework.data.mongodb.core.convert.MongoConverter
import org.springframework.data.mongodb.gridfs.GridFsTemplate
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.web.SecurityFilterChain

@Configuration
@Profile("prueba")
class PruebaConfig {

    /** Crea prueba_fotos.files y prueba_fotos.chunks y no toca el fs por defecto. */
    @Bean
    fun gridFsPrueba(fabrica: MongoDatabaseFactory, convertidor: MongoConverter): GridFsTemplate =
        GridFsTemplate(fabrica, convertidor, "prueba_fotos")

    // Solo las rutas que empiezan por /prueba/ quedan abiertas,
    // porque aun no existe la seguridad real.
    @Bean
    @Order(1)
    fun cadenaPrueba(http: HttpSecurity): SecurityFilterChain = http
        .securityMatcher("/prueba/**")
        .csrf { it.disable() }
        .authorizeHttpRequests { it.anyRequest().permitAll() }
        .build()

    // Lo demas se deniega mientras dure la prueba.
    @Bean
    @Order(2)
    fun cadenaResto(http: HttpSecurity): SecurityFilterChain = http
        .authorizeHttpRequests { it.anyRequest().denyAll() }
        .build()
}