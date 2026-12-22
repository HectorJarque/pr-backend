package com.ordexa.backend.accounts.infrastructure.outbound.persistence.document

import com.ordexa.backend.accounts.domain.model.EstadoUsuario
import com.ordexa.backend.accounts.domain.model.Rol
import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document
import java.time.Instant

@Document("usuarios")
data class DocumentoUsuario(
    @Id val id: String,
    val email: String,
    val passwordHash: String,
    val estado: EstadoUsuario,
    val creadoEn: Instant,
)

/** Para autorizar un correo a mano, ver el README. */
@Document("listaAutorizada")
data class DocumentoCorreoAutorizado(
    @Id val id: String? = null,
    val email: String,
    val anadidoEn: Instant,
)

@Document("inventarios")
data class DocumentoInventario(
    @Id val id: String,
    val adminId: String,
    val nombre: String,
)

@Document("membresias")
data class DocumentoMembresia(
    @Id val id: String,
    val usuarioId: String,
    val inventarioId: String,
    val rol: Rol,
    val creadaPor: String,
    val creadaEn: Instant,
)
