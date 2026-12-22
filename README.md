# Ordexa · Backend

API REST de Ordexa, un sistema de inventario con QR por objeto. Proyecto Intermodular de 2.º DAM.

## Estado

Esqueleto generado con Spring Initializr. El desarrollo funcional empieza tras el hito H2. La prueba técnica de la tarea 6 está en la rama `prueba/tarea-6-gridfs`.

## Requisitos

- JDK 17
- MongoDB 8 con la autenticación activada y un usuario con permiso `readWrite` sobre la base `ordexa`

## Configuración

1. Copia `.env.example` como `.env`. El archivo `.env` está en `.gitignore` y no se sube al repositorio.
2. Sustituye `CAMBIAR` por los valores reales.
3. Carga las variables antes de arrancar:
   - IntelliJ: Run > Edit Configurations > Environment variables.
   - Servidor: `EnvironmentFile=` en la unidad de systemd.

Las variables nuevas se añaden a `.env.example` a medida que aparecen en el código.

## Autorizar un correo

Se hace a mano en `mongosh`, sobre la base `ordexa`, con el correo en minúsculas:

```
db.listaAutorizada.insertOne({ email: "test.user@example.com", anadidoEn: new Date() })
```

## Comandos

En Windows, `gradlew.bat` en lugar de `./gradlew`.

```
./gradlew test
./gradlew bootRun
./gradlew bootJar
```

## Estructura

```
src/main/kotlin/com/ordexa/backend   código de la aplicación
src/test/kotlin/com/ordexa/backend   pruebas
```

## Licencia

Por definir.