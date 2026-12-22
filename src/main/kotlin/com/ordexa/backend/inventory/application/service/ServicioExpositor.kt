package com.ordexa.backend.inventory.application.service

import com.ordexa.backend.inventory.application.dto.ResultadoObjeto
import com.ordexa.backend.inventory.application.mapper.aResultado
import com.ordexa.backend.inventory.application.port.inbound.VerExpositor
import com.ordexa.backend.inventory.application.port.outbound.FiltroObjetos
import com.ordexa.backend.inventory.application.port.outbound.RepositorioObjetos
import com.ordexa.backend.shared.domain.model.Pagina
import com.ordexa.backend.shared.domain.model.ReglasPaginacion

class ServicioExpositor(
    private val objetos: RepositorioObjetos,
    private val acceso: AccesoInventario,
) : VerExpositor {
    override fun ver(usuarioId: String, inventarioId: String, pagina: Int?, tamano: Int?): Pagina<ResultadoObjeto> {
        acceso.exigirMiembro(usuarioId, inventarioId)
        return objetos.buscar(inventarioId, FiltroObjetos(), ReglasPaginacion.crear(pagina, tamano))
            .mapear { it.aResultado() }
    }
}
