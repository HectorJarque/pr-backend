package com.ordexa.backend.inventory.infrastructure.inbound.web.mapper

import com.ordexa.backend.inventory.application.command.ComandoCrearObjeto
import com.ordexa.backend.inventory.application.command.ComandoEditarObjeto
import com.ordexa.backend.inventory.domain.exception.CodigosInventario
import com.ordexa.backend.inventory.infrastructure.inbound.web.dto.PeticionCrearObjeto
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import java.math.BigDecimal

fun PeticionCrearObjeto.aComando(usuarioId: String, inventarioId: String) = ComandoCrearObjeto(
    usuarioId, inventarioId, id, nombre.orEmpty(), descripcion, categoria, cantidad, precio, iva,
)

/** El PATCH llega como mapa para distinguir un campo ausente de uno puesto a null. */
fun Map<String, Any?>.aComandoEdicion(usuarioId: String, inventarioId: String, objetoId: String): ComandoEditarObjeto {
    fun fallo(campo: String): Nothing =
        throw ErrorValidacion(CodigosInventario.DATOS_NO_VALIDOS, "Hay campos con datos no válidos", listOf(campo))

    fun texto(campo: String): String? = this[campo]?.let { it as? String ?: fallo(campo) }
    fun numero(campo: String): BigDecimal? =
        this[campo]?.let { (it as? Number)?.toString()?.toBigDecimalOrNull() ?: fallo(campo) }

    return ComandoEditarObjeto(
        usuarioId, inventarioId, objetoId, keys.toSet(),
        texto("nombre"), texto("descripcion"), texto("categoria"), numero("precio"), numero("iva"),
    )
}
