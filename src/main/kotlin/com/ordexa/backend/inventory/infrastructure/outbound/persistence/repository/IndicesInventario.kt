package com.ordexa.backend.inventory.infrastructure.outbound.persistence.repository

import com.mongodb.client.model.IndexOptions
import org.bson.Document
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.stereotype.Component

@Component
@Order(1)
class IndicesInventario(private val mongo: MongoTemplate) : ApplicationRunner {
    override fun run(args: ApplicationArguments) {
        val objetos = mongo.getCollection("objetos")
        objetos.createIndex(Document("inventarioId", 1).append("nombreNormalizado", 1))
        objetos.createIndex(Document("inventarioId", 1).append("categoria", 1))
        val historial = mongo.getCollection("historial")
        historial.createIndex(Document("inventarioId", 1).append("fecha", -1))
        historial.createIndex(Document("objetoId", 1).append("fecha", -1))
        mongo.getCollection("solicitudesEliminacion").createIndex(
            Document("objetoId", 1),
            IndexOptions().unique(true).partialFilterExpression(Document("estado", "PENDIENTE")),
        )
    }
}
