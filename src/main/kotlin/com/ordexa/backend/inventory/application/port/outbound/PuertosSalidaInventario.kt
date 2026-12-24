package com.ordexa.backend.inventory.application.port.outbound

import com.ordexa.backend.inventory.domain.model.EstadoSolicitud
import com.ordexa.backend.inventory.domain.model.FotoProcesada
import com.ordexa.backend.inventory.domain.model.Objeto
import com.ordexa.backend.inventory.domain.model.RegistroHistorial
import com.ordexa.backend.inventory.domain.model.RolInventario
import com.ordexa.backend.inventory.domain.model.SolicitudEliminacion
import com.ordexa.backend.shared.domain.model.Pagina
import com.ordexa.backend.shared.domain.model.Paginacion

/** Los textos de búsqueda llegan ya normalizados. */
data class FiltroObjetos(val texto: String? = null, val categoria: String? = null)

interface PermisosInventarioExternos {
    fun rolDe(usuarioId: String, inventarioId: String): RolInventario?
    fun correoDe(usuarioId: String): String?
}

interface RepositorioObjetos {
    fun crear(objeto: Objeto)
    fun buscarPorId(id: String): Objeto?
    fun buscar(inventarioId: String, filtro: FiltroObjetos, paginacion: Paginacion): Pagina<Objeto>
    fun todos(inventarioId: String): List<Objeto>
    fun categorias(inventarioId: String): List<String>
    fun actualizarDatos(objeto: Objeto)
    fun cambiarFoto(id: String, fotoId: String): Boolean

    /** Suma `delta` en una sola operación y solo si el resultado queda entre 0 y el máximo. */
    fun ajustarStock(id: String, delta: Int): Objeto?
    fun eliminar(id: String)
}

interface RepositorioHistorial {
    fun anadir(registro: RegistroHistorial)
    fun listar(inventarioId: String, objetoId: String?, paginacion: Paginacion): Pagina<RegistroHistorial>
}

interface RepositorioSolicitudes {
    fun crear(solicitud: SolicitudEliminacion): Boolean
    fun buscarPorId(id: String): SolicitudEliminacion?
    fun listar(inventarioId: String, estado: EstadoSolicitud?): List<SolicitudEliminacion>

    /** Solo guarda la resolución si la solicitud seguía pendiente. */
    fun resolver(solicitud: SolicitudEliminacion): Boolean
}

interface AlmacenFotos {
    fun guardar(bytes: ByteArray): String
    fun leer(id: String): ByteArray?
    fun borrar(id: String)
}

interface ProcesadorFotos {
    fun procesar(original: ByteArray, tipo: String?): FotoProcesada
}

interface GeneradorQr {
    fun generar(objetoId: String): ByteArray
}
