package com.ordexa.backend.inventory.domain.service

import com.ordexa.backend.inventory.domain.exception.CodigosInventario
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import java.math.BigDecimal
import java.text.Normalizer

object ReglasObjeto {
    const val NOMBRE_MAXIMO = 100
    const val DESCRIPCION_MAXIMA = 500
    const val CATEGORIA_MAXIMA = 100
    const val MOTIVO_MAXIMO = 300
    const val BUSQUEDA_MAXIMA = 100
    const val STOCK_MAXIMO = 1_000_000_000
    const val MOVIMIENTO_MAXIMO = 1_000_000
    private val PRECIO_MAXIMO = BigDecimal(1_000_000_000)
    private val IVA_MAXIMO = BigDecimal(100)
    private val marcas = Regex("\\p{M}+")
    private val uuid = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

    fun normalizar(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD).replace(marcas, "").lowercase().trim()

    fun esUuid(texto: String): Boolean = uuid.matches(texto)

    fun exigirUuid(texto: String) {
        if (!esUuid(texto)) {
            throw ErrorValidacion(CodigosInventario.ID_NO_VALIDO, "El identificador no es válido", listOf("id"))
        }
    }

    fun camposNoValidos(
        nombre: String,
        descripcion: String,
        categoria: String?,
        precio: BigDecimal?,
        iva: BigDecimal?,
    ): List<String> = buildList {
        if (nombre.isBlank() || nombre.length > NOMBRE_MAXIMO) add("nombre")
        if (descripcion.length > DESCRIPCION_MAXIMA) add("descripcion")
        if (categoria != null && categoria.length > CATEGORIA_MAXIMA) add("categoria")
        if (precio != null && (precio.signum() < 0 || precio > PRECIO_MAXIMO)) add("precio")
        if (iva != null && (iva.signum() < 0 || iva > IVA_MAXIMO)) add("iva")
    }

    fun enteroEntre(valor: BigDecimal, minimo: Int, maximo: Int): Int? {
        if (valor < BigDecimal(minimo) || valor > BigDecimal(maximo)) return null
        return if (valor.stripTrailingZeros().scale() <= 0) valor.toInt() else null
    }
}
