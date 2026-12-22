package com.ordexa.backend.accounts.infrastructure.outbound.persistence.repository

import com.mongodb.client.model.IndexOptions
import org.bson.Document
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.stereotype.Component

/** Crea al arrancar los índices únicos de la tarea 8. Es seguro repetirlo. */
@Component
@Order(1)
class IndicesCuentas(private val mongo: MongoTemplate) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        val unico = IndexOptions().unique(true)
        mongo.getCollection("usuarios").createIndex(Document("email", 1), unico)
        mongo.getCollection("listaAutorizada").createIndex(Document("email", 1), unico)
        mongo.getCollection("inventarios").createIndex(Document("adminId", 1), unico)
        mongo.getCollection("membresias").createIndex(Document("usuarioId", 1).append("inventarioId", 1), unico)
        mongo.getCollection("membresias").createIndex(Document("inventarioId", 1))
    }
}
