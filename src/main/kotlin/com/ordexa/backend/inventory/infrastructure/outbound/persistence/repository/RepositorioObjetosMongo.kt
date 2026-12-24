package com.ordexa.backend.inventory.infrastructure.outbound.persistence.repository

import com.ordexa.backend.inventory.application.port.outbound.FiltroObjetos
import com.ordexa.backend.inventory.application.port.outbound.RepositorioObjetos
import com.ordexa.backend.inventory.domain.model.Objeto
import com.ordexa.backend.inventory.domain.service.ReglasObjeto
import com.ordexa.backend.inventory.infrastructure.outbound.persistence.document.DocumentoObjeto
import com.ordexa.backend.inventory.infrastructure.outbound.persistence.mapper.aDocumento
import com.ordexa.backend.inventory.infrastructure.outbound.persistence.mapper.aDominio
import com.ordexa.backend.shared.domain.model.Pagina
import com.ordexa.backend.shared.domain.model.Paginacion
import org.springframework.data.domain.Sort
import org.springframework.data.mongodb.core.FindAndModifyOptions
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.Update
import org.springframework.stereotype.Component

@Component
class RepositorioObjetosMongo(private val mongo: MongoTemplate) : RepositorioObjetos {
    private val tipo = DocumentoObjeto::class.java
    private val orden = Sort.by("nombreNormalizado", "_id")

    override fun crear(objeto: Objeto) {
        mongo.insert(objeto.aDocumento())
    }

    override fun buscarPorId(id: String): Objeto? = mongo.findById(id, tipo)?.aDominio()

    override fun buscar(inventarioId: String, filtro: FiltroObjetos, paginacion: Paginacion): Pagina<Objeto> {
        val condiciones = mutableListOf(Criteria.where("inventarioId").`is`(inventarioId))
        filtro.categoria?.let { condiciones += Criteria.where("categoriaNormalizada").regex(literal(it)) }
        filtro.texto?.let {
            val alternativas = mutableListOf(
                Criteria.where("nombreNormalizado").regex(literal(it)),
                Criteria.where("categoriaNormalizada").regex(literal(it)),
            )
            if (ReglasObjeto.esUuid(it)) alternativas += Criteria.where("_id").`is`(it)
            condiciones += Criteria().orOperator(alternativas)
        }
        val consulta = Query.query(Criteria().andOperator(condiciones))
        val total = mongo.count(consulta, tipo)
        val elementos = mongo.find(consulta.with(orden).skip(paginacion.saltar).limit(paginacion.tamano), tipo)
        return Pagina(elementos.map { it.aDominio() }, paginacion.pagina, paginacion.tamano, total)
    }

    override fun todos(inventarioId: String): List<Objeto> =
        mongo.find(Query.query(Criteria.where("inventarioId").`is`(inventarioId)).with(orden), tipo)
            .map { it.aDominio() }

    override fun categorias(inventarioId: String): List<String> {
        val consulta = Query.query(Criteria.where("inventarioId").`is`(inventarioId).and("categoria").ne(null))
        return mongo.findDistinct(consulta, "categoria", tipo, String::class.java)
    }

    override fun actualizarDatos(objeto: Objeto) {
        val documento = objeto.aDocumento()
        val cambios = Update()
            .set("nombre", documento.nombre)
            .set("nombreNormalizado", documento.nombreNormalizado)
            .set("descripcion", documento.descripcion)
            .set("categoria", documento.categoria)
            .set("categoriaNormalizada", documento.categoriaNormalizada)
            .set("precio", documento.precio)
            .set("iva", documento.iva)
            .set("actualizadoEn", documento.actualizadoEn)
        mongo.updateFirst(porId(objeto.id), cambios, tipo)
    }

    override fun cambiarFoto(id: String, fotoId: String): Boolean =
        mongo.updateFirst(porId(id), Update().set("fotoId", fotoId), tipo).matchedCount > 0

    override fun ajustarStock(id: String, delta: Int): Objeto? {
        val margen = Criteria.where("cantidad").gte(maxOf(0, -delta)).lte(ReglasObjeto.STOCK_MAXIMO - maxOf(0, delta))
        val consulta = Query.query(Criteria().andOperator(Criteria.where("_id").`is`(id), margen))
        return mongo.findAndModify(consulta, Update().inc("cantidad", delta), FindAndModifyOptions().returnNew(true), tipo)
            ?.aDominio()
    }

    override fun eliminar(id: String) {
        mongo.remove(porId(id), tipo)
    }

    private fun porId(id: String) = Query.query(Criteria.where("_id").`is`(id))

    private fun literal(texto: String): String =
        texto.map { if (it.isLetterOrDigit() || it == ' ') it.toString() else "\\$it" }.joinToString("")
}
