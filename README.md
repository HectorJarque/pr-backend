# Ordexa · Backend

API REST de Ordexa, un sistema de inventario con un QR por objeto. Proyecto Intermodular de 2.º DAM.
Kotlin, Spring Boot 4, Java 17 y MongoDB 8, con arquitectura hexagonal.

## Qué hace

- **Cuentas:** registro e inicio de sesión con token (60 minutos). Una cuenta nueva queda pendiente hasta que un Admin la aprueba, y solo si su correo está en la lista autorizada.
- **Roles por inventario:** Admin, Editor y Lector. El servidor los comprueba en cada petición.
- **Objetos:** crear, editar, ver, listar y buscar (sin distinguir mayúsculas ni tildes), con paginación.
- **Fotos:** acepta JPG, PNG y WebP, las reduce y las guarda en MongoDB (GridFS).
- **Stock:** entradas y salidas. Nunca queda en negativo.
- **Eliminación:** no hay borrado directo. Se solicita con un motivo y un Admin la aprueba o la rechaza.
- **Historial:** permanente, incluso de objetos eliminados.
- **QR:** imagen con `ordexa:<uuid>`.
- **Expositor** de solo lectura y **exportación CSV**.
- **Concurrencia:** límite de 5 intentos de login y como mucho 2 fotos procesándose a la vez.

## Estado

| Parte | Estado |
|---|---|
| Backend | Funciona y tiene tests |
| Web (Angular) | Sin pantallas todavía |
| App Android | Sin crear |
| Backend desplegado en el servidor | Pendiente |

## Demo en un ordenador que no es el tuyo

Hace falta internet la primera vez. La base de datos corre en ese mismo ordenador.

### 1. Instalar

| Programa | Windows | Linux (Debian o Ubuntu) |
|---|---|---|
| Git | git-scm.com | `sudo apt install git` |
| JDK 17 | adoptium.net | `sudo apt install openjdk-17-jdk` |
| Docker | Docker Desktop | `sudo apt install docker.io` |

Si no se puede usar Docker, instala MongoDB Community 8 desde mongodb.com y sáltate el paso 3.

### 2. Descargar el proyecto

Windows y Linux:

```
git clone https://github.com/HectorJarque/pr-backend.git
cd pr-backend
```

El resto de comandos se ejecutan dentro de esa carpeta.

### 3. Arrancar MongoDB

Windows y Linux (en Linux, con `sudo` delante):

```
docker run -d --name ordexa-mongo -p 127.0.0.1:27017:27017 mongo:8
```

Este MongoDB no tiene contraseña y solo acepta conexiones del propio ordenador. Es solo para la demo.

### 4. Crear la configuración

Solo en un ordenador nuevo

Windows (PowerShell):

```powershell
New-Item -ItemType Directory -Force config
@"
spring.mongodb.uri=mongodb://127.0.0.1:27017/ordexa
ordexa.token.secreto=clave-solo-para-la-demo-0123456789abcdef
ordexa.semilla.administradores[0].correo=admin.test@example.com
ordexa.semilla.administradores[0].contrasena=contrasena-demo-1234
"@ | Set-Content -Encoding ascii config/application-local.properties
"spring.mongodb.uri=mongodb://127.0.0.1:27017/ordexa_test" | Set-Content -Encoding ascii config/application-test.properties
```

Linux:

```bash
mkdir -p config
cat > config/application-local.properties <<FIN
spring.mongodb.uri=mongodb://127.0.0.1:27017/ordexa
ordexa.token.secreto=clave-solo-para-la-demo-0123456789abcdef
ordexa.semilla.administradores[0].correo=admin.test@example.com
ordexa.semilla.administradores[0].contrasena=contrasena-demo-1234
FIN
echo "spring.mongodb.uri=mongodb://127.0.0.1:27017/ordexa_test" > config/application-test.properties
```

### 5. Pasar los tests

Windows:

```powershell
.\gradlew.bat test
```

Linux:

```bash
chmod +x gradlew
./gradlew test
```

Tiene que terminar en `BUILD SUCCESSFUL`. El informe está en `build/reports/tests/test/index.html`.

### 6. Arrancar el backend

Windows:

```powershell
.\gradlew.bat bootRun --args="--spring.profiles.active=local"
```

Linux:

```bash
./gradlew bootRun --args="--spring.profiles.active=local"
```

Está listo cuando aparece `Started BackendApplication`. Deja esa terminal abierta; se para con Ctrl+C.

### 7. Recorrido de la demo

En **otra** terminal, dentro de la carpeta del proyecto.

Windows (PowerShell):

<!-- demo-powershell -->
```powershell
$api = "http://localhost:8080"
function Get-Token($correo, $clave) {
    $cuerpo = @{ email = $correo; contrasena = $clave } | ConvertTo-Json
    (Invoke-RestMethod "$api/auth/login" -Method Post -ContentType "application/json" -Body $cuerpo).token
}
$auth = @{ Authorization = "Bearer $(Get-Token 'admin.test@example.com' 'contrasena-demo-1234')" }
$inv = (Invoke-RestMethod "$api/mis-inventarios" -Headers $auth)[0].inventarioId
$base = "$api/inventarios/$inv"
function Send-Json($ruta, $datos) {
    Invoke-RestMethod "$base/$ruta" -Method Post -Headers $auth -ContentType "application/json" -Body ($datos | ConvertTo-Json)
}

$obj = Send-Json "objetos" @{ nombre = "Taladro"; cantidad = 10; precio = 49.90; iva = 21 }
curl.exe -s -X PUT "$base/objetos/$($obj.id)/foto" -H "Authorization: $($auth.Authorization)" -F "foto=@src/test/resources/fotos/foto-movil-1.jpg;type=image/jpeg"
Invoke-RestMethod "$base/objetos/$($obj.id)/qr" -Headers $auth -OutFile qr.png
Send-Json "objetos/$($obj.id)/movimientos" @{ tipo = "SALIDA"; cantidad = 3 }
Invoke-RestMethod "$base/objetos?q=taladro" -Headers $auth
Invoke-WebRequest "$base/exportacion" -Headers $auth -OutFile inventario.csv -UseBasicParsing
$sol = Send-Json "objetos/$($obj.id)/solicitudes-eliminacion" @{ motivo = "Averiado" }
Send-Json "solicitudes-eliminacion/$($sol.id)/resolucion" @{ decision = "APROBAR" }
(Invoke-RestMethod "$base/historial" -Headers $auth).elementos | Format-Table tipo, objetoNombre, cantidad, motivo, usuarioEmail
```

Linux:

<!-- demo-bash -->
```bash
api=http://localhost:8080
campo() { sed -E "s/.*\"$1\":\"([^\"]+)\".*/\1/"; }
token=$(curl -s $api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"admin.test@example.com","contrasena":"contrasena-demo-1234"}' | campo token)
auth="Authorization: Bearer $token"
inv=$(curl -s $api/mis-inventarios -H "$auth" | campo inventarioId)
base=$api/inventarios/$inv
enviar() { curl -s "$base/$1" -H "$auth" -H 'Content-Type: application/json' -d "$2"; echo; }

obj=$(enviar objetos '{"nombre":"Taladro","cantidad":10,"precio":49.90,"iva":21}' | sed -E 's/^\{"id":"([^"]+)".*/\1/')
curl -s -X PUT "$base/objetos/$obj/foto" -H "$auth" -F "foto=@src/test/resources/fotos/foto-movil-1.jpg;type=image/jpeg"; echo
curl -s "$base/objetos/$obj/qr" -H "$auth" -o qr.png
enviar "objetos/$obj/movimientos" '{"tipo":"SALIDA","cantidad":3}'
curl -s "$base/objetos?q=taladro" -H "$auth"; echo
curl -s "$base/exportacion" -H "$auth" -o inventario.csv
sol=$(enviar "objetos/$obj/solicitudes-eliminacion" '{"motivo":"Averiado"}' | sed -E 's/^\{"id":"([^"]+)".*/\1/')
enviar "solicitudes-eliminacion/$sol/resolucion" '{"decision":"APROBAR"}'
curl -s "$base/historial" -H "$auth"; echo
```

Quedan dos archivos para enseñar: `qr.png` e `inventario.csv`.

### 8. Enseñar que un correo no autorizado no entra

Sigue en la misma terminal del paso 7.

Windows:

```powershell
$nuevo = @{ email = "test.user@example.com"; contrasena = "contrasena-valida" } | ConvertTo-Json
$cuenta = Invoke-RestMethod "$api/auth/registro" -Method Post -ContentType "application/json" -Body $nuevo
Get-Token "test.user@example.com" "contrasena-valida"
```

Linux:

```bash
curl -s $api/auth/registro -H 'Content-Type: application/json' -d '{"email":"test.user@example.com","contrasena":"contrasena-valida"}'; echo
curl -s $api/auth/login -H 'Content-Type: application/json' -d '{"email":"test.user@example.com","contrasena":"contrasena-valida"}'; echo
```

El inicio de sesión da error 403: la cuenta está pendiente. Para aprobarla, primero se autoriza el correo (en Linux, con `sudo`):

```
docker exec ordexa-mongo mongosh ordexa --eval "db.listaAutorizada.insertOne({email:'test.user@example.com', anadidoEn:new Date()})"
```

Y luego la aprueba el Admin.

Windows:

```powershell
$datos = @{ inventarioId = $inv; rol = "LECTOR" } | ConvertTo-Json
Invoke-RestMethod "$api/usuarios/pendientes/$($cuenta.id)/aprobacion" -Method Post -Headers $auth -ContentType "application/json" -Body $datos
```

Linux:

```bash
id=$(curl -s $api/usuarios/pendientes -H "$auth" | campo id)
curl -s $api/usuarios/pendientes/$id/aprobacion -H "$auth" -H 'Content-Type: application/json' -d "{\"inventarioId\":\"$inv\",\"rol\":\"LECTOR\"}"; echo
```

### 9. Apagar

```
docker rm -f ordexa-mongo
```

## Plan B: llevar el programa ya compilado

En tu ordenador, `.\gradlew.bat bootJar` genera `build/libs/backend-0.0.1-SNAPSHOT.jar`. Copiándolo a una memoria USB, en el otro ordenador solo hacen falta Java 17 y MongoDB:

```
java -jar backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

La carpeta `config` del paso 4 tiene que estar junto al `.jar`.

## Usar la base de datos de tu servidor

Abre el túnel en una terminal y déjala abierta:

```
ssh -N -L 27018:127.0.0.1:27017 -o ServerAliveInterval=60 USUARIO@IP_DEL_SERVIDOR
```

En los archivos de `config`, la dirección es `mongodb://USUARIO:CONTRASENA@127.0.0.1:27018/BASE?authSource=BASE`, con `ordexa` para la aplicación y `ordexa_test` para los tests. En el servidor las variables van como en `.env.example`.

Los tests borran los datos de `ordexa_test`. No tocan ninguna otra base.

## Conectar la web y la app Android

Todavía no existen, así que esto no está probado. El backend escucha en el puerto 8080.

| Cliente | Dirección de la API | Pendiente |
|---|---|---|
| Angular en el mismo ordenador | `http://localhost:8080` mediante el proxy de desarrollo | Crear `proxy.conf.json` en el frontend |
| Emulador de Android | `http://10.0.2.2:8080` | Permitir HTTP en la app de pruebas |
| Móvil en la misma wifi | `http://IP_DEL_ORDENADOR:8080` | Lo anterior y abrir el puerto en el cortafuegos |

Todas las rutas, salvo registro e inicio de sesión, llevan la cabecera `Authorization: Bearer <token>`.

## Rutas de la API

| Método y ruta | Qué hace |
|---|---|
| `POST /auth/registro`, `POST /auth/login` | Crear cuenta e iniciar sesión |
| `GET /mis-inventarios` | Inventarios y rol en cada uno |
| `GET /usuarios/pendientes`, `POST /usuarios/pendientes/{id}/aprobacion` | Aprobar cuentas |
| `GET, POST /inventarios/{inv}/miembros`, `PATCH, DELETE .../miembros/{id}` | Gestionar miembros |
| `GET, POST /inventarios/{inv}/objetos` | Listar, buscar y crear |
| `GET, PATCH .../objetos/{id}` | Ficha y edición |
| `PUT, GET .../objetos/{id}/foto` | Subir y ver la foto |
| `GET .../objetos/{id}/qr` | QR en PNG |
| `POST .../objetos/{id}/movimientos` | Entrada o salida |
| `POST .../objetos/{id}/solicitudes-eliminacion` | Solicitar eliminación |
| `GET .../solicitudes-eliminacion`, `POST .../solicitudes-eliminacion/{id}/resolucion` | Ver y resolver solicitudes |
| `GET .../historial`, `GET .../expositor`, `GET .../exportacion` | Historial, expositor y CSV |
| `GET /objetos/{id}` | Buscar un objeto por el UUID de su QR |

Los errores tienen la forma `{"codigo":"...","mensaje":"...","campos":[]}`.

## Autorizar un correo

Se hace a mano en `mongosh`, sobre la base `ordexa`, con el correo en minúsculas:

```
db.listaAutorizada.insertOne({ email: "test.user@example.com", anadidoEn: new Date() })
```

## Comandos útiles

En Linux, `./gradlew` en lugar de `.\gradlew.bat`.

| Para | Comando |
|---|---|
| Compilar y pasar tests | `.\gradlew.bat build` |
| Repetir todos los tests | `.\gradlew.bat test --rerun` |
| Un solo grupo de tests | `.\gradlew.bat test --tests "*InventarioApiTest"` |
| Generar el `.jar` | `.\gradlew.bat bootJar` |
| Ver si MongoDB está en marcha | `docker ps` |

## Si algo falla

| Mensaje | Qué hacer |
|---|---|
| `Connection refused` en los tests | MongoDB o el túnel no están en marcha |
| `Exception authenticating` | Usuario o contraseña de `config` incorrectos |
| `ORDEXA_TOKEN_SECRETO debe tener al menos 32 caracteres` | Falta el perfil `local` o su archivo |
| `Port 8080 was already in use` | Cierra el otro programa o añade `--server.port=8081` |

## Estructura

```
src/main/kotlin/com/ordexa/backend/{shared,accounts,inventory}
  domain           reglas y modelos, sin Spring
  application      casos de uso y puertos
  infrastructure   API, MongoDB, fotos y QR
```

## Licencia

Por definir.
