# Tarea 6 · Prueba técnica

Rama de pruebas. No se mezcla con `main`.

## Qué prueba
- Fotos: validar, reducir y comprimir a JPEG, y guardar en GridFS (P1 a P9).
- QR: generar `ordexa:<uuid>` y validar su contenido (P10 a P12).

## Cómo ejecutarla
1. Abre un túnel SSH hacia MongoDB: `ssh -N -L 27018:127.0.0.1:27017 usuario@servidor`.
2. Copia `config/application-prueba.properties.example` como `config/application-prueba.properties` y pon la contraseña.
3. Copia en `src/test/resources/fotos/` una foto `foto-movil.jpg` de unos 4 MB y un `ejemplo.webp`. No se suben al repositorio.
4. `./gradlew test`. Los resultados quedan en `build/pruebas-tarea-6/resultados.txt`.