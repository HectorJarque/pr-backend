package com.ordexa.backend.support

import com.ordexa.backend.inventory.application.command.ComandoCrearObjeto
import com.ordexa.backend.inventory.application.command.ComandoMovimiento
import com.ordexa.backend.inventory.application.command.ComandoResolverSolicitud
import com.ordexa.backend.inventory.application.command.ComandoSolicitarEliminacion
import com.ordexa.backend.inventory.application.port.outbound.*
import com.ordexa.backend.inventory.application.service.*
import com.ordexa.backend.inventory.domain.model.*
import com.ordexa.backend.shared.domain.model.Pagina
import com.ordexa.backend.shared.domain.model.Paginacion
import java.math.BigDecimal
import java.util.UUID

class ObjetosEnMemoria : RepositorioObjetos {
    private val porId = linkedMapOf<String, Objeto>()

    override fun crear(objeto: Objeto) {
        porId[objeto.id] = objeto
    }

    override fun buscarPorId(id: String) = porId[id]

    override fun buscar(inventarioId: String, filtro: FiltroObjetos, paginacion: Paginacion): Pagina<Objeto> {
        val encontrados = todos(inventarioId).filter { objeto ->
            val texto = filtro.texto
            val categoria = filtro.categoria
            (categoria == null || objeto.categoriaNormalizada?.contains(categoria) == true) &&
                (texto == null || objeto.id == texto || objeto.nombreNormalizado.contains(texto) ||
                    objeto.categoriaNormalizada?.contains(texto) == true)
        }
        val elementos = encontrados.drop(paginacion.saltar.toInt()).take(paginacion.tamano)
        return Pagina(elementos, paginacion.pagina, paginacion.tamano, encontrados.size.toLong())
    }

    override fun todos(inventarioId: String) =
        porId.values.filter { it.inventarioId == inventarioId }.sortedBy { it.nombreNormalizado }

    override fun categorias(inventarioId: String) = todos(inventarioId).mapNotNull { it.categoria }.distinct()

    override fun actualizarDatos(objeto: Objeto) {
        porId[objeto.id] = objeto
    }

    override fun cambiarFoto(id: String, fotoId: String): Boolean {
        porId[id] = porId[id]?.copy(fotoId = fotoId) ?: return false
        return true
    }

    override fun ajustarStock(id: String, delta: Int): Objeto? {
        val actual = porId[id] ?: return null
        val nuevo = actual.cantidad + delta
        if (nuevo < 0 || nuevo > 1_000_000_000) return null
        return actual.copy(cantidad = nuevo).also { porId[id] = it }
    }

    override fun eliminar(id: String) {
        porId.remove(id)
    }
}

class HistorialEnMemoria : RepositorioHistorial {
    val registros = mutableListOf<RegistroHistorial>()

    override fun anadir(registro: RegistroHistorial) {
        registros += registro
    }

    override fun listar(inventarioId: String, objetoId: String?, paginacion: Paginacion): Pagina<RegistroHistorial> {
        val todos = registros.filter { it.inventarioId == inventarioId && (objetoId == null || it.objetoId == objetoId) }
        val elementos = todos.reversed().drop(paginacion.saltar.toInt()).take(paginacion.tamano)
        return Pagina(elementos, paginacion.pagina, paginacion.tamano, todos.size.toLong())
    }
}

class SolicitudesEnMemoria : RepositorioSolicitudes {
    private val porId = linkedMapOf<String, SolicitudEliminacion>()

    override fun crear(solicitud: SolicitudEliminacion): Boolean {
        if (porId.values.any { it.objetoId == solicitud.objetoId && it.estado == EstadoSolicitud.PENDIENTE }) {
            return false
        }
        porId[solicitud.id] = solicitud
        return true
    }

    override fun buscarPorId(id: String) = porId[id]

    override fun listar(inventarioId: String, estado: EstadoSolicitud?) =
        porId.values.filter { it.inventarioId == inventarioId && (estado == null || it.estado == estado) }

    override fun resolver(solicitud: SolicitudEliminacion): Boolean {
        if (porId[solicitud.id]?.estado != EstadoSolicitud.PENDIENTE) return false
        porId[solicitud.id] = solicitud
        return true
    }
}

class AlmacenEnMemoria : AlmacenFotos {
    val fotos = mutableMapOf<String, ByteArray>()

    override fun guardar(bytes: ByteArray) = UUID.randomUUID().toString().also { fotos[it] = bytes }

    override fun leer(id: String) = fotos[id]

    override fun borrar(id: String) {
        fotos.remove(id)
    }
}

class EscenarioInventario {
    val reloj = RelojMutable()
    val objetos = ObjetosEnMemoria()
    val historial = HistorialEnMemoria()
    val almacen = AlmacenEnMemoria()
    private val permisos = object : PermisosInventarioExternos {
        override fun rolDe(usuarioId: String, inventarioId: String): RolInventario? =
            if (inventarioId != INVENTARIO) null else RolInventario.entries.firstOrNull { it.name == usuarioId }

        override fun correoDe(usuarioId: String) = "${usuarioId.lowercase()}.test@example.com"
    }
    private val acceso = AccesoInventario(permisos, objetos)
    private val solicitudesRepo = SolicitudesEnMemoria()

    val servicio = ServicioObjetos(objetos, acceso, reloj)
    val movimientos = ServicioMovimientos(objetos, historial, acceso, reloj)
    val solicitudes = ServicioSolicitudes(objetos, solicitudesRepo, historial, almacen, acceso, reloj)
    val consultaHistorial = ServicioHistorial(historial, acceso)
    val exportacion = ServicioExportacion(objetos, acceso)
    val expositor = ServicioExpositor(objetos, acceso)

    fun crear(nombre: String = "Tornillo", cantidad: Int = 10, categoria: String? = null, usuario: String = ADMIN) =
        servicio.crear(
            ComandoCrearObjeto(
                usuario, INVENTARIO, nombre = nombre, categoria = categoria, cantidad = BigDecimal(cantidad),
            ),
        )

    fun mover(objetoId: String, tipo: String, cantidad: String, usuario: String = EDITOR) =
        movimientos.mover(ComandoMovimiento(usuario, INVENTARIO, objetoId, tipo, BigDecimal(cantidad)))

    fun solicitar(objetoId: String, motivo: String? = "Roto", usuario: String = EDITOR) =
        solicitudes.solicitar(ComandoSolicitarEliminacion(usuario, INVENTARIO, objetoId, motivo))

    fun resolver(solicitudId: String, decision: String, usuario: String = ADMIN) =
        solicitudes.resolver(ComandoResolverSolicitud(usuario, INVENTARIO, solicitudId, decision, null))

    companion object {
        const val INVENTARIO = "inventario-1"
        const val ADMIN = "ADMIN"
        const val EDITOR = "EDITOR"
        const val LECTOR = "LECTOR"
    }
}
