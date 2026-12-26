# Ordexa · Backend

API de Ordexa, un inventario con un código QR por objeto. Proyecto Intermodular de 2.º DAM.
Kotlin, Spring Boot 4 y MongoDB 8.

Las otras partes: [web](https://github.com/HectorJarque/pr-frontend) y [app Android](https://github.com/HectorJarque/pr-android).

## Qué hace

- Cuentas que un Admin aprueba, con roles Admin, Editor y Lector por inventario.
- Objetos con foto, QR, búsqueda, entradas y salidas de stock.
- Eliminación solo mediante solicitud, historial permanente y exportación a CSV.

## Requisitos

- Git
- JDK 17
- Docker (en Windows, Docker Desktop abierto)

## Puesta en marcha

Los comandos son iguales en Windows y Linux salvo donde se indica. En Linux, `docker` lleva `sudo` delante.

1. Descargar:

```
git clone https://github.com/HectorJarque/pr-backend.git
```

```
cd pr-backend
```

2. Arrancar la base de datos:

```
docker run -d --name ordexa-mongo -p 127.0.0.1:27017:27017 mongo:8
```

3. Arrancar el backend.

Windows:

```
.\gradlew.bat bootRun --args="--spring.mongodb.uri=mongodb://127.0.0.1:27017/ordexa --ordexa.token.secreto=clave-solo-para-la-demo-0123456789abcdef --ordexa.semilla.administradores[0].correo=admin.test@example.com --ordexa.semilla.administradores[0].contrasena=contrasena-demo-1234"
```

Linux:

```
sh gradlew bootRun --args="--spring.mongodb.uri=mongodb://127.0.0.1:27017/ordexa --ordexa.token.secreto=clave-solo-para-la-demo-0123456789abcdef --ordexa.semilla.administradores[0].correo=admin.test@example.com --ordexa.semilla.administradores[0].contrasena=contrasena-demo-1234"
```

Está listo cuando aparece `Started BackendApplication`. Esa terminal se deja abierta.

Usuario de demostración: `admin.test@example.com` con contraseña `contrasena-demo-1234`. Esos valores y la clave del token son solo para probar en el propio equipo.

## Otra cuenta

Antes de aprobar una cuenta nueva desde la web, su correo tiene que estar autorizado:

```
docker exec ordexa-mongo mongosh ordexa --eval "db.listaAutorizada.insertOne({email:'test.user@example.com', anadidoEn:new Date()})"
```

## Parar

Ctrl+C en la terminal del backend y después (borra también los datos):

```
docker rm -f ordexa-mongo
```

## Pruebas

Crear `config/application-test.properties` con esta línea y ejecutar `.\gradlew.bat test` (Linux: `sh gradlew test`). Borran la base `ordexa_test`.

```
spring.mongodb.uri=mongodb://127.0.0.1:27017/ordexa_test
```

## Licencia

Por definir.
