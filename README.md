# Ordexa · Backend

API REST de Ordexa, un sistema de inventario con un código QR por objeto. Proyecto Intermodular de 2.º DAM.

Kotlin, Spring Boot 4, Java 17, MongoDB 8 y arquitectura hexagonal.

Índice: [Qué hace](#qué-hace) · [Requisitos](#requisitos) · [Puesta en marcha](#puesta-en-marcha) · [Recorrido](#recorrido) · [Web y Android](#conectar-la-web-y-android) · [Rutas](#rutas-de-la-api) · [Fallos](#posibles-fallos-y-soluciones) · [Comandos](#comandos-útiles)

## Qué hace

1. **Cuentas.** Cualquiera se registra, pero la cuenta queda PENDIENTE. Un Admin la aprueba si el correo está en la lista autorizada.
2. **Sesión.** El inicio de sesión devuelve un token que dura 60 minutos. Tras 5 fallos se bloquea el correo durante 15 minutos.
3. **Roles por inventario.** Admin (todo), Editor (crear, editar, mover stock y solicitar eliminaciones) y Lector (solo ver).
4. **Objetos.** Crear, editar, listar y buscar por nombre, categoría o UUID, sin distinguir mayúsculas ni tildes.
5. **Fotos.** JPG, PNG o WebP de hasta 10 MB. Se reducen a 1024 px, se convierten a JPEG y se guardan en GridFS. Como mucho 2 a la vez.
6. **Stock.** Entradas y salidas. Nunca queda en negativo, aunque lleguen peticiones a la vez.
7. **Eliminación.** No hay borrado directo: se solicita con un motivo y un Admin aprueba o rechaza.
8. **Historial.** Permanente, también de los objetos eliminados.
9. **QR, expositor y exportación.** QR con `ordexa:<uuid>`, catálogo de solo lectura y CSV.

## Requisitos

| Programa | Windows | Linux (Debian o Ubuntu) |
|---|---|---|
| Git | git-scm.com | `sudo apt install git` |
| JDK 17 | adoptium.net | `sudo apt install openjdk-17-jdk` |
| Docker | Docker Desktop, abierto | `sudo apt install docker.io` |

Sin Docker se puede instalar MongoDB Community 8 (mongodb.com) y omitir el paso 2.

La primera compilación necesita internet.

## Puesta en marcha

Comprobación previa:

```
java -version
git --version
docker --version
```

Cada orden debe mostrar una versión. La de Java tiene que empezar por 17.

### 1. Descargar el proyecto

```
git clone https://github.com/HectorJarque/pr-backend.git
cd pr-backend
```

Todo lo que sigue se ejecuta dentro de esa carpeta.

### 2. Arrancar MongoDB

En Linux, los comandos `docker` llevan `sudo` delante.

```
docker run -d --name ordexa-mongo -p 127.0.0.1:27017:27017 mongo:8
docker ps
```

Debe aparecer `ordexa-mongo` con estado `Up`. No tiene contraseña y solo acepta conexiones del propio equipo: es para pruebas y demostraciones.

### 3. Crear la configuración

Los comandos no sobrescriben archivos existentes. Git ignora ambos.

Windows (PowerShell):

```powershell
New-Item -ItemType Directory -Force config
if (-not (Test-Path config/application-demo.properties)) {
@"
spring.mongodb.uri=mongodb://127.0.0.1:27017/ordexa
ordexa.token.secreto=clave-solo-para-la-demo-0123456789abcdef
ordexa.semilla.administradores[0].correo=admin.test@example.com
ordexa.semilla.administradores[0].contrasena=contrasena-demo-1234
"@ | Set-Content -Encoding ascii config/application-demo.properties
}
if (-not (Test-Path config/application-test.properties)) {
"spring.mongodb.uri=mongodb://127.0.0.1:27017/ordexa_test" | Set-Content -Encoding ascii config/application-test.properties
}
```

Linux:

```bash
mkdir -p config
[ -f config/application-demo.properties ] || cat > config/application-demo.properties <<FIN
spring.mongodb.uri=mongodb://127.0.0.1:27017/ordexa
ordexa.token.secreto=clave-solo-para-la-demo-0123456789abcdef
ordexa.semilla.administradores[0].correo=admin.test@example.com
ordexa.semilla.administradores[0].contrasena=contrasena-demo-1234
FIN
[ -f config/application-test.properties ] || echo "spring.mongodb.uri=mongodb://127.0.0.1:27017/ordexa_test" > config/application-test.properties
```

### 4. Pasar los tests

Windows: `.\gradlew.bat test`

Linux: `chmod +x gradlew` y después `./gradlew test`

Debe terminar en `BUILD SUCCESSFUL`. Informe: `build/reports/tests/test/index.html`. Los tests borran los datos de la base `ordexa_test` y no tocan otras.

### 5. Arrancar

Windows:

```powershell
.\gradlew.bat bootRun --args="--spring.profiles.active=demo"
```

Linux:

```bash
./gradlew bootRun --args="--spring.profiles.active=demo"
```

Debe aparecer `Started BackendApplication`. El porcentaje de Gradle se queda parado: es normal. Esa terminal se deja abierta y se cierra con Ctrl+C.

## Recorrido

Se ejecuta en otra terminal, dentro de la carpeta del proyecto y siempre en la misma, porque cada paso usa variables del anterior.

### A. Iniciar sesión como Admin

Windows:

<!-- ps -->
```powershell
$api = "http://localhost:8080"
$cuerpo = @{ email = "admin.test@example.com"; contrasena = "contrasena-demo-1234" } | ConvertTo-Json
$token = (Invoke-RestMethod "$api/auth/login" -Method Post -ContentType "application/json" -Body $cuerpo).token
$auth = @{ Authorization = "Bearer $token" }
$inv = (Invoke-RestMethod "$api/mis-inventarios" -Headers $auth)[0].inventarioId
$base = "$api/inventarios/$inv"
function Send-Json($url, $datos) {
    Invoke-RestMethod $url -Method Post -Headers $auth -ContentType "application/json" -Body ($datos | ConvertTo-Json)
}
$inv
```

Linux:

<!-- sh -->
```bash
api=http://localhost:8080
campo() { grep -o "\"$1\":\"[^\"]*\"" | head -1 | cut -d'"' -f4; }
enviar() { curl -s "$1" -H "$auth" -H 'Content-Type: application/json' -d "$2"; echo; }
token=$(curl -s $api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"admin.test@example.com","contrasena":"contrasena-demo-1234"}' | campo token)
auth="Authorization: Bearer $token"
inv=$(curl -s $api/mis-inventarios -H "$auth" | campo inventarioId)
base=$api/inventarios/$inv
echo $inv
```

Debe salir: el identificador del inventario.

### B. Crear un objeto, ponerle foto y sacar su QR

Windows:

<!-- ps -->
```powershell
$obj = Send-Json "$base/objetos" @{ nombre = "Taladro"; cantidad = 10; precio = 49.90; iva = 21 }
curl.exe -s -X PUT "$base/objetos/$($obj.id)/foto" -H "Authorization: Bearer $token" -F "foto=@src/test/resources/fotos/foto-movil-1.jpg;type=image/jpeg"
Invoke-RestMethod "$base/objetos/$($obj.id)/qr" -Headers $auth -OutFile qr.png
```

Linux:

<!-- sh -->
```bash
obj=$(enviar $base/objetos '{"nombre":"Taladro","cantidad":10,"precio":49.90,"iva":21}' | campo id)
curl -s -X PUT "$base/objetos/$obj/foto" -H "$auth" -F "foto=@src/test/resources/fotos/foto-movil-1.jpg;type=image/jpeg"; echo
curl -s "$base/objetos/$obj/qr" -H "$auth" -o qr.png
```

Debe salir: el objeto con `"tieneFoto": true` y un archivo `qr.png`.

### C. Mover stock y buscar

Windows:

<!-- ps -->
```powershell
Send-Json "$base/objetos/$($obj.id)/movimientos" @{ tipo = "SALIDA"; cantidad = 3 }
(Invoke-RestMethod "$base/objetos?q=tala" -Headers $auth).elementos | Format-Table nombre, cantidad
Invoke-WebRequest "$base/exportacion" -Headers $auth -OutFile inventario.csv -UseBasicParsing
```

Linux:

<!-- sh -->
```bash
enviar $base/objetos/$obj/movimientos '{"tipo":"SALIDA","cantidad":3}'
curl -s "$base/objetos?q=tala" -H "$auth"; echo
curl -s "$base/exportacion" -H "$auth" -o inventario.csv
```

Debe salir: cantidad 7, la búsqueda lo encuentra y se crea `inventario.csv`.

### D. Eliminar con solicitud y ver el historial

Windows:

<!-- ps -->
```powershell
$sol = Send-Json "$base/objetos/$($obj.id)/solicitudes-eliminacion" @{ motivo = "Averiado" }
Send-Json "$base/solicitudes-eliminacion/$($sol.id)/resolucion" @{ decision = "APROBAR" }
(Invoke-RestMethod "$base/historial" -Headers $auth).elementos | Format-Table tipo, objetoNombre, cantidad, motivo, usuarioEmail
```

Linux:

<!-- sh -->
```bash
sol=$(enviar $base/objetos/$obj/solicitudes-eliminacion '{"motivo":"Averiado"}' | campo id)
enviar $base/solicitudes-eliminacion/$sol/resolucion '{"decision":"APROBAR"}'
curl -s "$base/historial" -H "$auth"; echo
```

Debe salir: la solicitud `APROBADA` y en el historial `SALIDA`, `SOLICITUD_ELIMINACION` y `ELIMINACION`.

### E. Un correo sin aprobar no entra

Windows:

<!-- ps -->
```powershell
$nuevo = @{ email = "test.user@example.com"; contrasena = "contrasena-valida" } | ConvertTo-Json
Invoke-RestMethod "$api/auth/registro" -Method Post -ContentType "application/json" -Body $nuevo
Invoke-RestMethod "$api/auth/login" -Method Post -ContentType "application/json" -Body $nuevo
```

Linux:

<!-- sh -->
```bash
nuevo='{"email":"test.user@example.com","contrasena":"contrasena-valida"}'
curl -s $api/auth/registro -H 'Content-Type: application/json' -d "$nuevo"; echo
curl -s $api/auth/login -H 'Content-Type: application/json' -d "$nuevo"; echo
```

Debe salir: la cuenta `PENDIENTE` y después un error 403 (`CUENTA_PENDIENTE`). Ese error es el resultado correcto.

### F. Autorizar y aprobar la cuenta

Primero se autoriza el correo en la base de datos:

```
docker exec ordexa-mongo mongosh ordexa --eval "db.listaAutorizada.insertOne({email:'test.user@example.com', anadidoEn:new Date()})"
```

Después la aprueba el Admin.

Windows:

<!-- ps -->
```powershell
$cuenta = (Invoke-RestMethod "$api/usuarios/pendientes" -Headers $auth)[0]
Send-Json "$api/usuarios/pendientes/$($cuenta.id)/aprobacion" @{ inventarioId = $inv; rol = "LECTOR" }
```

Linux:

<!-- sh -->
```bash
id=$(curl -s $api/usuarios/pendientes -H "$auth" | campo id)
enviar $api/usuarios/pendientes/$id/aprobacion "{\"inventarioId\":\"$inv\",\"rol\":\"LECTOR\"}"
```

Debe salir: el miembro con rol `LECTOR`. A partir de ahí esa cuenta puede iniciar sesión.

### Terminar

Ctrl+C en la terminal del backend y:

```
docker rm -f ordexa-mongo
```

Esto borra también los datos de la demostración.

## Conectar la web y Android

La web y la app están en desarrollo: estos ajustes todavía no se han probado con ellas.

### Contrato común

1. `POST /auth/login` con `{"email":"...","contrasena":"..."}` devuelve `{"token":"...","expiraEn":"..."}`.
2. El resto de peticiones llevan la cabecera `Authorization: Bearer <token>`.
3. `GET /mis-inventarios` da los inventarios y el rol; con su `inventarioId` se construyen las demás rutas.
4. La foto y el QR también exigen la cabecera, así que se piden desde el código y no como enlace directo.
5. Las listas devuelven `{"elementos":[],"pagina":1,"tamano":20,"total":0}`.
6. Un token caducado devuelve 401: hay que volver a iniciar sesión.

### Angular en desarrollo

`proxy.conf.json` en la raíz del frontend:

```json
{
  "/api": {
    "target": "http://localhost:8080",
    "secure": false,
    "pathRewrite": { "^/api": "" }
  }
}
```

Se arranca con `ng serve --proxy-config proxy.conf.json` y las peticiones van a `/api/...`.

### Android

| Dónde corre la app | URL base |
|---|---|
| Emulador | `http://10.0.2.2:8080` |
| Móvil en la misma wifi | `http://IP_DEL_EQUIPO:8080` |

- Permiso `android.permission.INTERNET`.
- Android bloquea HTTP: en la versión de depuración, `android:usesCleartextTraffic="true"`.
- Con móvil real, abrir el puerto 8080 en el cortafuegos. La IP se ve con `ipconfig` (Windows) o `ip a` (Linux).
- El QR contiene `ordexa:<uuid>`: la app extrae el UUID y llama a `GET /objetos/{uuid}`.

### Servidor publicado tras Cloudflare Access

La app Android añade las cabeceras `CF-Access-Client-Id` y `CF-Access-Client-Secret` de un service token. Esos valores no se suben a Git.

## Base de datos remota por túnel SSH

Alternativa a Docker para usar un MongoDB con autenticación en otra máquina:

```
ssh -N -L 27018:127.0.0.1:27017 -o ServerAliveInterval=60 USUARIO@IP_DEL_SERVIDOR
```

La dirección en `config` pasa a ser `mongodb://USUARIO:CONTRASENA@127.0.0.1:27018/BASE?authSource=BASE`. En el servidor la configuración llega por variables de entorno (ver `.env.example`).

## Sin compilar en el equipo de destino

`.\gradlew.bat bootJar` genera `build/libs/backend-0.0.1-SNAPSHOT.jar`. Con ese archivo y la carpeta `config` al lado, solo hacen falta Java 17 y MongoDB:

```
java -jar backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo
```

## Rutas de la API

| Método y ruta | Qué hace | Quién |
|---|---|---|
| `POST /auth/registro`, `POST /auth/login` | Crear cuenta, iniciar sesión | Cualquiera |
| `GET /mis-inventarios` | Inventarios y rol | Con sesión |
| `GET /usuarios/pendientes`, `POST .../{id}/aprobacion` | Aprobar cuentas | Admin |
| `GET, POST /inventarios/{inv}/miembros`, `PATCH, DELETE .../{id}` | Gestionar miembros | Admin |
| `GET /inventarios/{inv}/objetos?q=&categoria=&pagina=&tamano=` | Listar y buscar | Todos |
| `GET .../categorias` | Categorías en uso, para el filtro | Todos |
| `POST .../objetos`, `PATCH .../objetos/{id}` | Crear y editar | Admin, Editor |
| `PUT .../objetos/{id}/foto` (campo `foto`) | Subir foto | Admin, Editor |
| `GET .../objetos/{id}`, `.../foto`, `.../qr` | Ficha, foto y QR | Todos |
| `POST .../objetos/{id}/movimientos` | Entrada o salida | Admin, Editor |
| `POST .../objetos/{id}/solicitudes-eliminacion` | Solicitar eliminación | Admin, Editor |
| `GET .../solicitudes-eliminacion` | Ver solicitudes | Admin, Editor |
| `POST .../solicitudes-eliminacion/{id}/resolucion` | Aprobar o rechazar | Admin |
| `GET .../historial`, `GET .../expositor` | Historial y catálogo | Todos |
| `GET .../exportacion` | CSV | Admin |
| `GET /objetos/{id}` | Buscar por el UUID del QR | Con sesión |

## Posibles fallos y soluciones

| Qué pasa | Causa | Solución |
|---|---|---|
| `java` no se reconoce, o la versión no es 17 | JDK sin instalar o `JAVA_HOME` mal puesto | Instalar JDK 17, apuntar `JAVA_HOME` a su carpeta y abrir otra terminal |
| `./gradlew: Permission denied` | Falta permiso en Linux | `chmod +x gradlew` |
| `Cannot connect to the Docker daemon` | Docker no está en marcha | Abrir Docker Desktop, o `sudo systemctl start docker` |
| `container name "/ordexa-mongo" is already in use` | El contenedor ya existe | `docker start ordexa-mongo` |
| `port is already allocated` (27017) | Hay otro MongoDB en marcha | Usar ese y omitir el paso 2, o pararlo |
| `Connection refused` o `Timed out` en los tests | MongoDB o el túnel parados | `docker ps`, o volver a abrir el túnel |
| `Exception authenticating` | Usuario o contraseña incorrectos | Revisar la dirección en `config` |
| `ORDEXA_TOKEN_SECRETO debe tener al menos 32 caracteres` | No se ha cargado la configuración | Ejecutar desde la carpeta del proyecto con `--spring.profiles.active=demo` |
| `Port 8080 was already in use` | Puerto ocupado | Añadir `--server.port=8081` y cambiar `$api` |
| El Admin no puede entrar (`CREDENCIALES_INCORRECTAS`) | La base ya tenía ese Admin con otra contraseña | Usar la anterior, o `docker rm -f ordexa-mongo` y repetir desde el paso 2 |
| `CORREO_NO_AUTORIZADO` al aprobar | Falta el paso de la lista autorizada | Ejecutar la orden del apartado F |
| `CORREO_YA_REGISTRADO` | El recorrido ya se hizo antes | Usar otro correo |
| 401 | Token ausente o caducado | Repetir el apartado A |
| 403 | El rol no permite la acción | Usar una cuenta con más permisos |
| 404 en un inventario | La cuenta no es miembro | Revisar `GET /mis-inventarios` |
| 429 `DEMASIADOS_INTENTOS` | 5 fallos de inicio de sesión | Esperar 15 minutos o reiniciar el backend |

Los errores de la aplicación tienen la forma `{"codigo":"...","mensaje":"...","campos":[]}`.

## Comandos útiles

En Linux, `./gradlew` en lugar de `.\gradlew.bat`.

| Para | Comando |
|---|---|
| Compilar y pasar tests | `.\gradlew.bat build` |
| Repetir todos los tests | `.\gradlew.bat test --rerun` |
| Un grupo de tests | `.\gradlew.bat test --tests "*InventarioApiTest"` |
| Generar el `.jar` | `.\gradlew.bat bootJar` |
| Ver los contenedores | `docker ps -a` |
| Entrar en la base de datos | `docker exec -it ordexa-mongo mongosh ordexa` |

## Estructura

```
src/main/kotlin/com/ordexa/backend/{shared,accounts,inventory}
  domain           reglas y modelos, sin Spring
  application      casos de uso y puertos
  infrastructure   API, seguridad, MongoDB, fotos y QR
```

## Licencia

Por definir.
