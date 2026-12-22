package com.ordexa.backend.accounts.infrastructure.outbound.persistence.repository

import com.ordexa.backend.accounts.application.port.outbound.RepositorioInventarios
import com.ordexa.backend.accounts.domain.model.Inventario
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.document.DocumentoInventario
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.mapper.aDocumento
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.mapper.aDominio
import org.springframework.dao.DuplicateKeyException
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.stereotype.Component

@Component
class RepositorioInventariosMongo(private val mongo: MongoTemplate) : RepositorioInventarios {

    override fun buscarPorId(id: String): Inventario? =
        mongo.findById(id, DocumentoInventario::class.java)?.aDominio()

    override fun buscarPorAdmin(adminId: String): Inventario? =
        mongo.findOne(Query.query(Criteria.where("adminId").`is`(adminId)), DocumentoInventario::class.java)?.aDominio()

    override fun crear(inventario: Inventario): Boolean =
        try {
            mongo.insert(inventario.aDocumento())
            true
        } catch (e: DuplicateKeyException) {
            false
        }
}
