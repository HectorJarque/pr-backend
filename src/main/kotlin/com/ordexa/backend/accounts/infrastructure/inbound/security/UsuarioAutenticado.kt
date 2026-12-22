package com.ordexa.backend.accounts.infrastructure.inbound.security

import org.springframework.security.core.Authentication

/** El token JWT lleva el id del usuario como `sub`, y Spring lo expone como el nombre de la autenticación. */
fun Authentication.usuarioId(): String = name
