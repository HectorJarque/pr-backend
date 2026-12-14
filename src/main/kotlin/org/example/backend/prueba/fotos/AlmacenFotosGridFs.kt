package org.example.backend.prueba.fotos

import org.bson.Document
import org.bson.types.ObjectId
import org.springframework.context.annotation.Profile
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.gridfs.GridFsTemplate
import org.springframework.stereotype.Component
import java.io.ByteArrayInputStream

/** Adaptador de GridFS: guarda, lee y borra fotos. Usa el bucket `prueba_fotos` (ver PruebaConfig). */
@Component
@Profile("prueba")
class AlmacenFotosGridFs(private val gridFs: GridFsTemplate) {

    fun guardar(bytes: ByteArray, metadatos: Map<String, Any>): ObjectId =
        gridFs.store(ByteArrayInputStream(bytes), "foto.jpg", "image/jpeg", Document(metadatos))

    fun leer(id: ObjectId): ByteArray? {
        val archivo = gridFs.findOne(Query.query(Criteria.where("_id").`is`(id))) ?: return null
        return gridFs.getResource(archivo).inputStream.use { it.readBytes() }
    }

    fun borrar(id: ObjectId): Boolean {
        val consulta = Query.query(Criteria.where("_id").`is`(id))
        if (gridFs.findOne(consulta) == null) return false
        gridFs.delete(consulta)
        return true
    }
}
