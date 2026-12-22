package com.ordexa.backend.shared.infrastructure.inbound.web

/** Formato único de error de la API (tarea 8, apartado 5). `aJson` sirve para las respuestas del filtro de seguridad. */
data class ErrorApi(val codigo: String, val mensaje: String, val campos: List<String> = emptyList()) {

    fun aJson(): String {
        val lista = campos.joinToString(",") { "\"" + escapar(it) + "\"" }
        return "{\"codigo\":\"" + escapar(codigo) + "\",\"mensaje\":\"" + escapar(mensaje) + "\",\"campos\":[" + lista + "]}"
    }

    private fun escapar(texto: String): String = buildString {
        for (c in texto) {
            when {
                c == '"' -> append("\\\"")
                c == '\\' -> append("\\\\")
                c == '\n' -> append("\\n")
                c == '\r' -> append("\\r")
                c == '\t' -> append("\\t")
                c < ' ' -> append("\\u%04x".format(c.code))
                else -> append(c)
            }
        }
    }
}
