package com.ordexa.backend.accounts.infrastructure.outbound.persistence.repository

import com.ordexa.backend.accounts.application.port.outbound.RepositorioListaAutorizada
import com.ordexa.backend.accounts.domain.model.CorreoAutorizado
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.document.DocumentoCorreoAutorizado
import com.ordexa.backend.accounts.infrastructure.outbound.persistence.mapper.aDocumento
import org.springframework.dao.DuplicateKeyException
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.stereotype.Component

@Component
class RepositorioListaAutorizadaMongo(private val mongo: MongoTemplate) : RepositorioListaAutorizada {

    override fun contiene(correo: String): Boolean =
        mongo.exists(Query.query(Criteria.where("email").`is`(correo)), DocumentoCorreoAutorizado::class.java)

    override fun agregar(autorizado: CorreoAutorizado): Boolean =
        try {
            mongo.insert(autorizado.aDocumento())
            true
        } catch (e: DuplicateKeyException) {
            false
        }
}
