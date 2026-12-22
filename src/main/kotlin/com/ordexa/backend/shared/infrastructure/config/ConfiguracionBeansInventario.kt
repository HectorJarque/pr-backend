package com.ordexa.backend.shared.infrastructure.config

import com.ordexa.backend.inventory.application.port.outbound.*
import com.ordexa.backend.inventory.application.service.*
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class ConfiguracionBeansInventario {
    @Bean
    fun accesoInventario(permisos: PermisosInventarioExternos, objetos: RepositorioObjetos) =
        AccesoInventario(permisos, objetos)

    @Bean
    fun servicioObjetos(objetos: RepositorioObjetos, acceso: AccesoInventario, reloj: Clock) =
        ServicioObjetos(objetos, acceso, reloj)

    @Bean
    fun servicioFotos(
        objetos: RepositorioObjetos,
        almacen: AlmacenFotos,
        procesador: ProcesadorFotos,
        acceso: AccesoInventario,
    ) = ServicioFotos(objetos, almacen, procesador, acceso)

    @Bean
    fun servicioMovimientos(
        objetos: RepositorioObjetos,
        historial: RepositorioHistorial,
        acceso: AccesoInventario,
        reloj: Clock,
    ) = ServicioMovimientos(objetos, historial, acceso, reloj)

    @Bean
    fun servicioSolicitudes(
        objetos: RepositorioObjetos,
        solicitudes: RepositorioSolicitudes,
        historial: RepositorioHistorial,
        almacen: AlmacenFotos,
        acceso: AccesoInventario,
        reloj: Clock,
    ) = ServicioSolicitudes(objetos, solicitudes, historial, almacen, acceso, reloj)

    @Bean
    fun servicioHistorial(historial: RepositorioHistorial, acceso: AccesoInventario) =
        ServicioHistorial(historial, acceso)

    @Bean
    fun servicioQr(generador: GeneradorQr, acceso: AccesoInventario) = ServicioQr(generador, acceso)

    @Bean
    fun servicioExpositor(objetos: RepositorioObjetos, acceso: AccesoInventario) = ServicioExpositor(objetos, acceso)

    @Bean
    fun servicioExportacion(objetos: RepositorioObjetos, acceso: AccesoInventario) =
        ServicioExportacion(objetos, acceso)
}
