package org.example.backend.prueba.fotos

import java.io.File
import java.time.LocalDateTime

/** Apunta cada resultado real en build/pruebas-tarea-6/resultados.txt para copiarlo a la tabla de Obsidian. */
object RegistroPruebas {
    fun carpeta(): File = File("build/pruebas-tarea-6").also { it.mkdirs() }

    fun anotar(linea: String) {
        File(carpeta(), "resultados.txt").appendText("${LocalDateTime.now()}  $linea\n")
        println(linea)
    }
}
