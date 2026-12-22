package com.ordexa.backend.support

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

fun imagenDePrueba(ancho: Int = 1600, alto: Int = 1200, formato: String = "jpg"): ByteArray {
    val imagen = BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB)
    val dibujo = imagen.createGraphics()
    dibujo.color = Color.ORANGE
    dibujo.fillRect(0, 0, ancho / 2, alto)
    dibujo.dispose()
    return ByteArrayOutputStream().also { ImageIO.write(imagen, formato, it) }.toByteArray()
}
