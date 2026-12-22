package com.ordexa.backend.inventory.application.service

import com.ordexa.backend.inventory.application.dto.ResultadoRegistro
import com.ordexa.backend.inventory.application.mapper.aResultado
import com.ordexa.backend.inventory.application.port.inbound.ConsultarHistorial
import com.ordexa.backend.inventory.application.port.outbound.RepositorioHistorial
import com.ordexa.backend.inventory.domain.service.ReglasObjeto
import com.ordexa.backend.shared.domain.model.Pagina
import com.ordexa.backend.shared.domain.model.ReglasPaginacion

class ServicioHistorial(
    private val historial: RepositorioHistorial,
    private val acceso: AccesoInventario,
) : ConsultarHistorial {
    override fun listar(
        usuarioId: String,
        inventarioId: String,
        objetoId: String?,
        pagina: Int?,
        tamano: Int?,
    ): Pagina<ResultadoRegistro> {
        acceso.exigirMiembro(usuarioId, inventarioId)
        objetoId?.let(ReglasObjeto::exigirUuid)
        return historial.listar(inventarioId, objetoId?.lowercase(), ReglasPaginacion.crear(pagina, tamano))
            .mapear { it.aResultado() }
    }
}
