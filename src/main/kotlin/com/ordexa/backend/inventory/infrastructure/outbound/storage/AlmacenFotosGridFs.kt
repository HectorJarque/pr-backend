package com.ordexa.backend.inventory.infrastructure.outbound.storage

import com.ordexa.backend.inventory.application.port.outbound.AlmacenFotos
import org.bson.types.ObjectId
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.gridfs.GridFsTemplate
import org.springframework.stereotype.Component
import java.io.ByteArrayInputStream

@Component
class AlmacenFotosGridFs(private val gridFs: GridFsTemplate) : AlmacenFotos {
    override fun guardar(bytes: ByteArray): String =
        gridFs.store(ByteArrayInputStream(bytes), "foto.jpg", "image/jpeg").toHexString()

    override fun leer(id: String): ByteArray? {
        val archivo = gridFs.findOne(porId(id)) ?: return null
        return gridFs.getResource(archivo).inputStream.use { it.readBytes() }
    }

    override fun borrar(id: String) {
        gridFs.delete(porId(id))
    }

    private fun porId(id: String) = Query.query(Criteria.where("_id").`is`(ObjectId(id)))
}
