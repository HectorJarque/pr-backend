package com.ordexa.backend.accounts.infrastructure.outbound.persistence.repository

import com.ordexa.backend.accounts.application.port.outbound.RepositorioUsuarios
import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.accounts.domain.model.Usuario
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.document.DocumentoUsuario
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.mapper.aDocumento
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.mapper.aDominio
import org.springframework.dao.DuplicateKeyException
import org.springframework.data.domain.Sort
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.Update
import org.springframework.stereotype.Component

@Component
class RepositorioUsuariosMongo(private val mongo: MongoTemplate) : RepositorioUsuarios {

    override fun buscarPorCorreo(correo: String): Usuario? =
        mongo.findOne(Query.query(Criteria.where("email").`is`(correo)), DocumentoUsuario::class.java)?.aDominio()

    override fun buscarPorId(id: String): Usuario? =
        mongo.findById(id, DocumentoUsuario::class.java)?.aDominio()

    override fun crear(usuario: Usuario): Boolean =
        try {
            mongo.insert(usuario.aDocumento())
            true
        } catch (e: DuplicateKeyException) {
            false
        }

    override fun listarPendientes(): List<Usuario> {
        val consulta = Query.query(Criteria.where("estado").`is`(EstadoUsuario.PENDIENTE.name)).with(Sort.by("creadoEn"))
        return mongo.find(consulta, DocumentoUsuario::class.java).map { it.aDominio() }
    }

    override fun activar(id: String): Boolean =
        mongo.updateFirst(
            Query.query(Criteria.where("_id").`is`(id)),
            Update().set("estado", EstadoUsuario.ACTIVA.name),
            DocumentoUsuario::class.java,
        ).matchedCount > 0
}
