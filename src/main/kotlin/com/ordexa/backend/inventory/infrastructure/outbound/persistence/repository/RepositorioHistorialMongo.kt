package com.ordexa.backend.inventory.infrastructure.outbound.persistence.repository

import com.ordexa.backend.inventory.application.port.outbound.RepositorioHistorial
import com.ordexa.backend.inventory.domain.model.RegistroHistorial
import com.ordexa.backend.inventory.infrastructure.outbound.persistence.document.DocumentoHistorial
import com.ordexa.backend.inventory.infrastructure.outbound.persistence.mapper.aDocumento
import com.ordexa.backend.inventory.infrastructure.outbound.persistence.mapper.aDominio
import com.ordexa.backend.shared.domain.model.Pagina
import com.ordexa.backend.shared.domain.model.Paginacion
import org.springframework.data.domain.Sort
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.stereotype.Component

@Component
class RepositorioHistorialMongo(private val mongo: MongoTemplate) : RepositorioHistorial {
    private val tipo = DocumentoHistorial::class.java

    override fun anadir(registro: RegistroHistorial) {
        mongo.insert(registro.aDocumento())
    }

    override fun listar(inventarioId: String, objetoId: String?, paginacion: Paginacion): Pagina<RegistroHistorial> {
        val criterio = Criteria.where("inventarioId").`is`(inventarioId)
        objetoId?.let { criterio.and("objetoId").`is`(it) }
        val consulta = Query.query(criterio)
        val total = mongo.count(consulta, tipo)
        val pagina = consulta.with(Sort.by(Sort.Direction.DESC, "fecha")).skip(paginacion.saltar).limit(paginacion.tamano)
        return Pagina(mongo.find(pagina, tipo).map { it.aDominio() }, paginacion.pagina, paginacion.tamano, total)
    }
}
