package com.ordexa.backend.inventory.application.service

import com.ordexa.backend.inventory.application.command.ComandoResolverSolicitud
import com.ordexa.backend.inventory.application.command.ComandoSolicitarEliminacion
import com.ordexa.backend.inventory.application.dto.ResultadoSolicitud
import com.ordexa.backend.inventory.application.mapper.aResultado
import com.ordexa.backend.inventory.application.port.inbound.GestionarSolicitudes
import com.ordexa.backend.inventory.application.port.outbound.AlmacenFotos
import com.ordexa.backend.inventory.application.port.outbound.RepositorioHistorial
import com.ordexa.backend.inventory.application.port.outbound.RepositorioObjetos
import com.ordexa.backend.inventory.application.port.outbound.RepositorioSolicitudes
import com.ordexa.backend.inventory.domain.exception.CodigosInventario
import com.ordexa.backend.inventory.domain.model.EstadoSolicitud
import com.ordexa.backend.inventory.domain.model.RegistroHistorial
import com.ordexa.backend.inventory.domain.model.SolicitudEliminacion
import com.ordexa.backend.inventory.domain.model.TipoRegistro
import com.ordexa.backend.inventory.domain.service.ReglasObjeto
import com.ordexa.backend.shared.domain.exception.Conflicto
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import com.ordexa.backend.shared.domain.exception.NoEncontrado
import java.time.Clock
import java.util.UUID

/** No hay borrado directo: también el Admin crea la solicitud y después la resuelve (RF-13). */
class ServicioSolicitudes(
    private val objetos: RepositorioObjetos,
    private val solicitudes: RepositorioSolicitudes,
    private val historial: RepositorioHistorial,
    private val almacen: AlmacenFotos,
    private val acceso: AccesoInventario,
    private val reloj: Clock,
) : GestionarSolicitudes {
    override fun solicitar(comando: ComandoSolicitarEliminacion): ResultadoSolicitud {
        acceso.exigirEdicion(comando.usuarioId, comando.inventarioId)
        val objeto = acceso.objeto(comando.inventarioId, comando.objetoId)
        val motivo = comando.motivo?.trim().orEmpty()
        if (motivo.isEmpty() || motivo.length > ReglasObjeto.MOTIVO_MAXIMO) invalido("motivo")
        val solicitud = SolicitudEliminacion(
            id = UUID.randomUUID().toString(),
            objetoId = objeto.id,
            objetoNombre = objeto.nombre,
            inventarioId = objeto.inventarioId,
            solicitadaPor = comando.usuarioId,
            motivo = motivo,
            estado = EstadoSolicitud.PENDIENTE,
            resueltaPor = null,
            motivoResolucion = null,
            solicitadaEn = reloj.instant(),
            resueltaEn = null,
        )
        if (!solicitudes.crear(solicitud)) {
            throw Conflicto(CodigosInventario.SOLICITUD_YA_PENDIENTE, "Ya hay una solicitud pendiente")
        }
        anotar(solicitud, TipoRegistro.SOLICITUD_ELIMINACION, comando.usuarioId, motivo)
        return solicitud.aResultado()
    }

    override fun listar(usuarioId: String, inventarioId: String, estado: String?): List<ResultadoSolicitud> {
        acceso.exigirEdicion(usuarioId, inventarioId)
        val filtro = estado?.let { texto ->
            EstadoSolicitud.entries.firstOrNull { it.name.equals(texto, ignoreCase = true) } ?: invalido("estado")
        }
        return solicitudes.listar(inventarioId, filtro)
            .map { it.aResultado().copy(solicitadaPorCorreo = acceso.correo(it.solicitadaPor)) }
    }

    override fun resolver(comando: ComandoResolverSolicitud): ResultadoSolicitud {
        acceso.exigirAdmin(comando.usuarioId, comando.inventarioId)
        val actual = solicitudes.buscarPorId(comando.solicitudId)?.takeIf { it.inventarioId == comando.inventarioId }
            ?: throw NoEncontrado(CodigosInventario.SOLICITUD_NO_ENCONTRADA, "La solicitud no existe")
        val estado = when (comando.decision?.uppercase()) {
            "APROBAR" -> EstadoSolicitud.APROBADA
            "RECHAZAR" -> EstadoSolicitud.RECHAZADA
            else -> invalido("decision")
        }
        val motivo = comando.motivoResolucion?.trim()?.ifEmpty { null }
        if ((motivo?.length ?: 0) > ReglasObjeto.MOTIVO_MAXIMO) invalido("motivoResolucion")
        val resuelta = actual.copy(
            estado = estado,
            resueltaPor = comando.usuarioId,
            motivoResolucion = motivo,
            resueltaEn = reloj.instant(),
        )
        if (actual.estado != EstadoSolicitud.PENDIENTE || !solicitudes.resolver(resuelta)) {
            throw Conflicto(CodigosInventario.SOLICITUD_YA_RESUELTA, "La solicitud ya está resuelta")
        }
        if (estado == EstadoSolicitud.APROBADA) {
            val objeto = objetos.buscarPorId(actual.objetoId)
            anotar(resuelta, TipoRegistro.ELIMINACION, comando.usuarioId, actual.motivo)
            objetos.eliminar(actual.objetoId)
            objeto?.fotoId?.let(almacen::borrar)
        } else {
            anotar(resuelta, TipoRegistro.RECHAZO_ELIMINACION, comando.usuarioId, motivo)
        }
        return resuelta.aResultado()
    }

    private fun anotar(solicitud: SolicitudEliminacion, tipo: TipoRegistro, usuarioId: String, motivo: String?) {
        historial.anadir(
            RegistroHistorial(
                id = UUID.randomUUID().toString(),
                inventarioId = solicitud.inventarioId,
                tipo = tipo,
                objetoId = solicitud.objetoId,
                objetoNombre = solicitud.objetoNombre,
                cantidad = null,
                stockResultante = null,
                motivo = motivo,
                usuarioId = usuarioId,
                usuarioEmail = acceso.correo(usuarioId),
                fecha = reloj.instant(),
            ),
        )
    }

    private fun invalido(campo: String): Nothing =
        throw ErrorValidacion(CodigosInventario.DATOS_NO_VALIDOS, "Hay campos con datos no válidos", listOf(campo))
}
