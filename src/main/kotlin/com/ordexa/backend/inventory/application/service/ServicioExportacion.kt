package com.ordexa.backend.inventory.application.service

import com.ordexa.backend.inventory.application.port.inbound.ExportarInventario
import com.ordexa.backend.inventory.application.port.outbound.RepositorioObjetos

/** RF-28: las celdas que una hoja de cálculo ejecutaría como fórmula llevan un apóstrofo delante. */
class ServicioExportacion(
    private val objetos: RepositorioObjetos,
    private val acceso: AccesoInventario,
) : ExportarInventario {
    override fun exportarCsv(usuarioId: String, inventarioId: String): String {
        acceso.exigirAdmin(usuarioId, inventarioId)
        val filas = objetos.todos(inventarioId).map {
            listOf(
                it.id, it.nombre, it.descripcion, it.categoria.orEmpty(), it.cantidad.toString(),
                it.precio?.toPlainString().orEmpty(), it.iva?.toPlainString().orEmpty(),
            )
        }
        return (listOf(CABECERA) + filas).joinToString("") { fila -> fila.joinToString(",", postfix = "\r\n", transform = ::celda) }
    }

    private fun celda(valor: String): String {
        val seguro = if (valor.firstOrNull() in INICIOS_DE_FORMULA) "'$valor" else valor
        return if (seguro.any { it in ",\"\r\n" }) "\"" + seguro.replace("\"", "\"\"") + "\"" else seguro
    }

    private companion object {
        val CABECERA = listOf("id", "nombre", "descripcion", "categoria", "cantidad", "precio", "iva")
        val INICIOS_DE_FORMULA = setOf('=', '+', '-', '@', '\t', '\r')
    }
}
