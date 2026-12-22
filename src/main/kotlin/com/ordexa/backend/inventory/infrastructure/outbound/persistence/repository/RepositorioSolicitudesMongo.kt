package com.ordexa.backend.inventory.infrastructure.outbound.persistence.repository

import com.ordexa.backend.inventory.application.port.outbound.RepositorioSolicitudes
import com.ordexa.backend.inventory.domain.model.EstadoSolicitud
import com.ordexa.backend.inventory.domain.model.SolicitudEliminacion
import com.ordexa.backend.inventory.infrastructure.outbound.persistence.document.DocumentoSolicitud
import com.ordexa.backend.inventory.infrastructure.outbound.persistence.mapper.aDocumento
import com.ordexa.backend.inventory.infrastructure.outbound.persistence.mapper.aDominio
import org.springframework.dao.DuplicateKeyException
import org.springframework.data.domain.Sort
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.Update
import org.springframework.stereotype.Component

@Component
class RepositorioSolicitudesMongo(private val mongo: MongoTemplate) : RepositorioSolicitudes {
    private val tipo = DocumentoSolicitud::class.java

    override fun crear(solicitud: SolicitudEliminacion): Boolean =
        try {
            mongo.insert(solicitud.aDocumento())
            true
        } catch (e: DuplicateKeyException) {
            false
        }

    override fun buscarPorId(id: String): SolicitudEliminacion? = mongo.findById(id, tipo)?.aDominio()

    override fun listar(inventarioId: String, estado: EstadoSolicitud?): List<SolicitudEliminacion> {
        val criterio = Criteria.where("inventarioId").`is`(inventarioId)
        estado?.let { criterio.and("estado").`is`(it.name) }
        return mongo.find(Query.query(criterio).with(Sort.by(Sort.Direction.DESC, "solicitadaEn")), tipo)
            .map { it.aDominio() }
    }

    override fun resolver(solicitud: SolicitudEliminacion): Boolean {
        val pendiente = Query.query(
            Criteria.where("_id").`is`(solicitud.id).and("estado").`is`(EstadoSolicitud.PENDIENTE.name),
        )
        val cambios = Update()
            .set("estado", solicitud.estado.name)
            .set("resueltaPor", solicitud.resueltaPor)
            .set("motivoResolucion", solicitud.motivoResolucion)
            .set("resueltaEn", solicitud.resueltaEn)
        return mongo.updateFirst(pendiente, cambios, tipo).matchedCount > 0
    }
}
