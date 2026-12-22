package com.ordexa.backend.accounts.infrastructure.outbound.persistence.repository

import com.ordexa.backend.accounts.application.port.outbound.RepositorioMembresias
import com.ordexa.backend.accounts.domain.model.Membresia
import com.ordexa.backend.accounts.domain.model.Rol
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.document.DocumentoMembresia
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.mapper.aDocumento
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.mapper.aDominio
import org.springframework.dao.DuplicateKeyException
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.Update
import org.springframework.stereotype.Component

@Component
class RepositorioMembresiasMongo(private val mongo: MongoTemplate) : RepositorioMembresias {

    private fun clave(usuarioId: String, inventarioId: String) =
        Query.query(Criteria.where("usuarioId").`is`(usuarioId).and("inventarioId").`is`(inventarioId))

    override fun buscar(usuarioId: String, inventarioId: String): Membresia? =
        mongo.findOne(clave(usuarioId, inventarioId), DocumentoMembresia::class.java)?.aDominio()

    override fun listarPorUsuario(usuarioId: String): List<Membresia> =
        mongo.find(Query.query(Criteria.where("usuarioId").`is`(usuarioId)), DocumentoMembresia::class.java)
            .map { it.aDominio() }

    override fun listarPorInventario(inventarioId: String): List<Membresia> =
        mongo.find(Query.query(Criteria.where("inventarioId").`is`(inventarioId)), DocumentoMembresia::class.java)
            .map { it.aDominio() }

    override fun crear(membresia: Membresia): Boolean =
        try {
            mongo.insert(membresia.aDocumento())
            true
        } catch (e: DuplicateKeyException) {
            false
        }

    override fun cambiarRol(usuarioId: String, inventarioId: String, rol: Rol): Boolean =
        mongo.updateFirst(clave(usuarioId, inventarioId), Update().set("rol", rol.name), DocumentoMembresia::class.java)
            .matchedCount > 0

    override fun eliminar(usuarioId: String, inventarioId: String): Boolean =
        mongo.remove(clave(usuarioId, inventarioId), DocumentoMembresia::class.java).deletedCount > 0
}
