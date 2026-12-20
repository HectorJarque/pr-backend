package com.ordexa.backend.accounts.domain.exception

/** Códigos de error del contexto de cuentas. Los usan los servicios y los comprueban los tests. */
object CodigosCuentas {
    const val DATOS_NO_VALIDOS = "DATOS_NO_VALIDOS"
    const val CORREO_YA_REGISTRADO = "CORREO_YA_REGISTRADO"
    const val CREDENCIALES_INCORRECTAS = "CREDENCIALES_INCORRECTAS"
    const val CUENTA_PENDIENTE = "CUENTA_PENDIENTE"
    const val DEMASIADOS_INTENTOS = "DEMASIADOS_INTENTOS"
    const val NO_ES_ADMIN = "NO_ES_ADMIN"
    const val PERMISO_INSUFICIENTE = "PERMISO_INSUFICIENTE"
    const val INVENTARIO_NO_ENCONTRADO = "INVENTARIO_NO_ENCONTRADO"
    const val USUARIO_NO_ENCONTRADO = "USUARIO_NO_ENCONTRADO"
    const val CUENTA_NO_PENDIENTE = "CUENTA_NO_PENDIENTE"
    const val CORREO_NO_AUTORIZADO = "CORREO_NO_AUTORIZADO"
    const val ROL_NO_VALIDO = "ROL_NO_VALIDO"
    const val YA_ES_MIEMBRO = "YA_ES_MIEMBRO"
    const val MIEMBRO_NO_ENCONTRADO = "MIEMBRO_NO_ENCONTRADO"
    const val NO_PUEDE_CAMBIAR_SU_ROL = "NO_PUEDE_CAMBIAR_SU_ROL"
    const val NO_PUEDE_RETIRAR_AL_ADMIN = "NO_PUEDE_RETIRAR_AL_ADMIN"
}
