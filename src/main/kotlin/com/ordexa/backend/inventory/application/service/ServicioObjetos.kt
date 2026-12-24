package com.ordexa.backend.inventory.application.service

import com.ordexa.backend.inventory.application.command.ComandoCrearObjeto
import com.ordexa.backend.inventory.application.command.ComandoEditarObjeto
import com.ordexa.backend.inventory.application.dto.ResultadoObjeto
import com.ordexa.backend.inventory.application.mapper.aResultado
import com.ordexa.backend.inventory.application.port.inbound.GestionarObjetos
import com.ordexa.backend.inventory.application.port.outbound.FiltroObjetos
import com.ordexa.backend.inventory.application.port.outbound.RepositorioObjetos
import com.ordexa.backend.inventory.domain.exception.CodigosInventario
import com.ordexa.backend.inventory.domain.model.Objeto
import com.ordexa.backend.inventory.domain.service.ReglasObjeto
import com.ordexa.backend.shared.domain.exception.ErrorValidacion
import com.ordexa.backend.shared.domain.model.Pagina
import com.ordexa.backend.shared.domain.model.ReglasPaginacion
import java.math.BigDecimal
import java.time.Clock
import java.util.UUID

class ServicioObjetos(
    private val objetos: RepositorioObjetos,
    private val acceso: AccesoInventario,
    private val reloj: Clock,
) : GestionarObjetos {
    override fun crear(comando: ComandoCrearObjeto): ResultadoObjeto {
        acceso.exigirEdicion(comando.usuarioId, comando.inventarioId)
        val nombre = comando.nombre.trim()
        val descripcion = comando.descripcion?.trim().orEmpty()
        val categoria = comando.categoria?.trim()?.ifEmpty { null }
        val cantidad = ReglasObjeto.enteroEntre(comando.cantidad ?: BigDecimal.ZERO, 0, ReglasObjeto.STOCK_MAXIMO)
        validar(
            buildList {
                if (comando.idRecibido != null) add("id")
                addAll(ReglasObjeto.camposNoValidos(nombre, descripcion, categoria, comando.precio, comando.iva))
                if (cantidad == null) add("cantidad")
            },
        )
        val ahora = reloj.instant()
        val objeto = Objeto(
            id = UUID.randomUUID().toString(),
            inventarioId = comando.inventarioId,
            nombre = nombre,
            nombreNormalizado = ReglasObjeto.normalizar(nombre),
            descripcion = descripcion,
            categoria = categoria,
            categoriaNormalizada = categoria?.let(ReglasObjeto::normalizar),
            cantidad = cantidad!!,
            precio = comando.precio,
            iva = comando.iva,
            fotoId = null,
            creadoEn = ahora,
            actualizadoEn = ahora,
        )
        objetos.crear(objeto)
        return objeto.aResultado()
    }

    override fun editar(comando: ComandoEditarObjeto): ResultadoObjeto {
        acceso.exigirEdicion(comando.usuarioId, comando.inventarioId)
        val actual = acceso.objeto(comando.inventarioId, comando.objetoId)
        fun <T> elegir(campo: String, nuevo: T, anterior: T): T = if (campo in comando.presentes) nuevo else anterior

        val nombre = elegir("nombre", comando.nombre?.trim().orEmpty(), actual.nombre)
        val descripcion = elegir("descripcion", comando.descripcion?.trim().orEmpty(), actual.descripcion)
        val categoria = elegir("categoria", comando.categoria?.trim()?.ifEmpty { null }, actual.categoria)
        val precio = elegir("precio", comando.precio, actual.precio)
        val iva = elegir("iva", comando.iva, actual.iva)
        validar(
            comando.presentes.filter { it == "id" || it == "cantidad" } +
                ReglasObjeto.camposNoValidos(nombre, descripcion, categoria, precio, iva),
        )
        val editado = actual.copy(
            nombre = nombre,
            nombreNormalizado = ReglasObjeto.normalizar(nombre),
            descripcion = descripcion,
            categoria = categoria,
            categoriaNormalizada = categoria?.let(ReglasObjeto::normalizar),
            precio = precio,
            iva = iva,
            actualizadoEn = reloj.instant(),
        )
        objetos.actualizarDatos(editado)
        return editado.aResultado()
    }

    override fun ficha(usuarioId: String, inventarioId: String, objetoId: String): ResultadoObjeto {
        acceso.exigirMiembro(usuarioId, inventarioId)
        return acceso.objeto(inventarioId, objetoId).aResultado()
    }

    override fun buscarEnMisInventarios(usuarioId: String, objetoId: String): ResultadoObjeto {
        ReglasObjeto.exigirUuid(objetoId)
        val objeto = objetos.buscarPorId(objetoId.lowercase()) ?: acceso.noEncontrado()
        runCatching { acceso.exigirMiembro(usuarioId, objeto.inventarioId) }
            .onFailure { acceso.noEncontrado() }
        return objeto.aResultado()
    }

    override fun listar(
        usuarioId: String,
        inventarioId: String,
        texto: String?,
        categoria: String?,
        pagina: Int?,
        tamano: Int?,
    ): Pagina<ResultadoObjeto> {
        acceso.exigirMiembro(usuarioId, inventarioId)
        if ((texto?.length ?: 0) > ReglasObjeto.BUSQUEDA_MAXIMA ||
            (categoria?.length ?: 0) > ReglasObjeto.BUSQUEDA_MAXIMA
        ) {
            throw ErrorValidacion(CodigosInventario.BUSQUEDA_NO_VALIDA, "La búsqueda es demasiado larga", listOf("q"))
        }
        val filtro = FiltroObjetos(
            texto = texto?.let(ReglasObjeto::normalizar)?.ifEmpty { null },
            categoria = categoria?.let(ReglasObjeto::normalizar)?.ifEmpty { null },
        )
        return objetos.buscar(inventarioId, filtro, ReglasPaginacion.crear(pagina, tamano)).mapear { it.aResultado() }
    }

    override fun categorias(usuarioId: String, inventarioId: String): List<String> {
        acceso.exigirMiembro(usuarioId, inventarioId)
        return objetos.categorias(inventarioId)
            .sorted()
            .distinctBy(ReglasObjeto::normalizar)
            .sortedBy(ReglasObjeto::normalizar)
    }

    private fun validar(campos: List<String>) {
        if (campos.isNotEmpty()) {
            throw ErrorValidacion(CodigosInventario.DATOS_NO_VALIDOS, "Hay campos con datos no válidos", campos)
        }
    }
}
