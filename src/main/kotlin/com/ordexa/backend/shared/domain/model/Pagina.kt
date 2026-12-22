package com.ordexa.backend.shared.domain.model

import com.ordexa.backend.shared.domain.exception.ErrorValidacion

data class Pagina<T>(val elementos: List<T>, val pagina: Int, val tamano: Int, val total: Long) {
    fun <R> mapear(funcion: (T) -> R) = Pagina(elementos.map(funcion), pagina, tamano, total)
}

data class Paginacion(val pagina: Int, val tamano: Int) {
    val saltar: Long get() = (pagina - 1L) * tamano
}

object ReglasPaginacion {
    const val TAMANO_POR_DEFECTO = 20
    const val TAMANO_MAXIMO = 50

    fun crear(pagina: Int?, tamano: Int?): Paginacion {
        val numero = pagina ?: 1
        val cuantos = tamano ?: TAMANO_POR_DEFECTO
        if (numero < 1 || cuantos < 1 || cuantos > TAMANO_MAXIMO) {
            throw ErrorValidacion("PAGINACION_NO_VALIDA", "La paginación no es válida", listOf("pagina", "tamano"))
        }
        return Paginacion(numero, cuantos)
    }
}
