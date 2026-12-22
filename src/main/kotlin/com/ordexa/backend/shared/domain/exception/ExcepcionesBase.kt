package com.ordexa.backend.shared.domain.exception

abstract class ExcepcionDominio(val codigo: String, mensaje: String) : RuntimeException(mensaje)

class ErrorValidacion(codigo: String, mensaje: String, val campos: List<String> = emptyList()) :
    ExcepcionDominio(codigo, mensaje)

class NoAutenticado(codigo: String, mensaje: String) : ExcepcionDominio(codigo, mensaje)

class SinPermiso(codigo: String, mensaje: String) : ExcepcionDominio(codigo, mensaje)

class NoEncontrado(codigo: String, mensaje: String) : ExcepcionDominio(codigo, mensaje)

class Conflicto(codigo: String, mensaje: String) : ExcepcionDominio(codigo, mensaje)

class DemasiadasPeticiones(codigo: String, mensaje: String, val segundosEspera: Long) :
    ExcepcionDominio(codigo, mensaje)

class ErrorConfiguracion(mensaje: String) : IllegalStateException(mensaje)


class FormatoNoAdmitido(codigo: String, mensaje: String) : ExcepcionDominio(codigo, mensaje)

class CargaDemasiadoGrande(codigo: String, mensaje: String) : ExcepcionDominio(codigo, mensaje)

class ServidorOcupado(codigo: String, mensaje: String) : ExcepcionDominio(codigo, mensaje)
