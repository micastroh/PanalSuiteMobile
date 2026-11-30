# PanalSuite Mobile

Aplicación móvil de **mesa de ayuda para sucursales de farmacia**: los usuarios crean solicitudes (tickets), los resolutores las atienden y la gerencia las supervisa. La app se conecta a **dos microservicios propios en Spring Boot** y a **una API externa** (feriados de Chile).

> Encargo Parte A · DSY1105 Desarrollo de Aplicaciones Móviles

---

## 1. Nombre del proyecto

**PanalSuite Mobile** (`cl.panalbit.panalsuite`)

## 2. Integrantes

| Integrante | Rol principal | GitHub |
|---|---|---|
| Isidora Carreño | auth-service, conexión app-microservicios, migración a Compose | @usuario-isidora |
| Millaray Castro | tickets-service, repositorios, ViewModels y pantallas |@usuario-millaray |

## 3. Funcionalidades

- **Inicio de sesión** con validaciones (correo y clave), sesión guardada con DataStore y roles: solicitante, resolutor, supervisor, gerencia y administrador.
- **Lista de solicitudes** con búsqueda, filtro por estado, pull-to-refresh, banner de modo sin conexión y cambios pendientes de sincronizar.
- **Crear solicitud** con formulario validado y **ubicación del dispositivo** (recurso nativo: GPS).
- **Detalle de solicitud**: cambiar estado, comentar, historial de cambios, **abrir la ubicación en el mapa** (recurso nativo: app de mapas) y **eliminar** (solo administrador).
- **Plazo estimado de resolución** calculado con la **API externa de feriados** (Nager.Date): salta fines de semana y feriados de Chile.
- **Trabajo sin conexión**: los cambios se guardan en Room y se envían al reconectar.
- **Permisos por rol** validados tanto en la app como en el servidor.
- **Animaciones**: transiciones entre pantallas, aparición de banners, reordenamiento de la lista y cambio animado de colores de estado.

Usuarios de prueba (clave `Demo1234`): `admin@demo.cl`, `isidora@demo.cl` (supervisor), `marta@demo.cl` (resolutor), `gerencia@demo.cl` (solicitante), `millarai@demo.cl` (gerencia).

## 4. Endpoints utilizados

### Microservicios propios

**auth-service** · puerto `8081`

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/login` | Valida correo y clave; devuelve `token` y usuario |
| GET | `/auth/me` | Devuelve el usuario dueño del token (lo usa `tickets-service`) |

**tickets-service** · puerto `8082` · requiere `Authorization: Bearer <token>`

| Método | Ruta | Descripción | Permiso |
|---|---|---|---|
| GET | `/tickets` | Lista (el solicitante solo ve los suyos) | todos |
| GET | `/tickets/{id}` | Detalle | todos |
| POST | `/tickets` | Crea una solicitud | solicitante, admin |
| PATCH | `/tickets/{id}` | Cambia estado o asigna | resolutor/supervisor · supervisor |
| DELETE | `/tickets/{id}` | Elimina la solicitud | admin |
| GET | `/tickets/{id}/comments` | Lista comentarios | todos |
| POST | `/tickets/{id}/comments` | Agrega un comentario | todos menos gerencia |
| GET | `/tickets/{id}/history` | Historial de cambios | todos |

Errores: `{"error": "mensaje"}` con códigos 400, 401, 403, 404 y 503.

### API externa

| Método | URL | Uso |
|---|---|---|
| GET | `https://date.nager.at/api/v3/PublicHolidays/{year}/CL` | Feriados de Chile para calcular el plazo estimado |

Sin clave de API. Se consume con Retrofit usando un cliente aparte que **no envía el token de sesión**.

## 5. Pasos para ejecutar

### Requisitos
JDK 17 o superior · Android Studio (con un emulador, o un celular con depuración USB) · conexión a internet.

### 5.1 Microservicios (primero `auth-service`)

```bash
cd microservices/auth-service
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
# esperar: Tomcat started on port 8081
```

En otra terminal:

```bash
cd microservices/tickets-service
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
# esperar: Tomcat started on port 8082
```

Cada servicio crea su propia base de datos H2 en `./data` y carga datos de ejemplo la primera vez. Consola de la base de datos: `http://localhost:8081/h2-console` y `http://localhost:8082/h2-console` (JDBC URL `jdbc:h2:file:./data/auth-db` o `./data/tickets-db`, usuario `sa`, sin clave).

Pruebas de los servicios: `./mvnw test` dentro de cada carpeta.

### 5.2 App móvil

1. Abrir la carpeta raíz del repositorio en Android Studio y esperar el *Gradle Sync*.
2. Ejecutar en un emulador (usa `10.0.2.2` para llegar al PC). En un **celular real**, cambiar `HOST` en `app/src/main/java/cl/panalbit/panalsuite/data/remote/ApiClient.kt` por la IP del PC en la red WiFi y permitir los puertos 8081 y 8082 en el firewall.
3. Iniciar sesión con `admin@demo.cl` / `Demo1234`.
4. Para probar la ubicación en el emulador: *Extended controls → Location → Set location*.

### 5.3 Pruebas unitarias de la app

```bash
./gradlew testDebugUnitTest                    # Windows: .\gradlew.bat testDebugUnitTest
./gradlew createDebugUnitTestCoverageReport    # informe de cobertura
```

El informe queda en `app/build/reports/coverage/test/debug/index.html`. La lógica probada está en `domain`, `data.repository` y los `ViewModel` (`ui.login`, `ui.tickets`). También se puede usar *Run with Coverage* en Android Studio.

## 6. APK firmado y llave `.jks`

La llave es **solo de uso académico**; no se debe usar para publicar apps reales.

**Cómo se generó la llave** (desde la raíz del repositorio):

```bash
mkdir release
keytool -genkeypair -v -keystore release/panalsuite-academic.jks -alias panalsuite \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass panalsuite2026 -keypass panalsuite2026 \
  -dname "CN=PanalSuite Academic, O=Uso academico, C=CL"
```

**Cómo se configura la firma**: en `app/build.gradle.kts`, el bloque `signingConfigs { create("release") { ... } }` apunta al `.jks`, y el `buildType` `release` usa esa configuración.

**Cómo se genera el APK firmado:**

```bash
./gradlew assembleRelease                      # Windows: .\gradlew.bat assembleRelease
# resultado: app/build/outputs/apk/release/app-release.apk
cp app/build/outputs/apk/release/app-release.apk release/panalsuite-release.apk
```

Se verifica con `apksigner verify --verbose release/panalsuite-release.apk` (viene en `build-tools` del SDK de Android).

Archivos en el repositorio: `release/panalsuite-academic.jks` y `release/panalsuite-release.apk`.

**Capturas:**

| APK firmado | Llave `.jks` |
|---|---|
| ![APK firmado](docs/img/apk-firmado.png) | ![Llave jks](docs/img/jks.png) |

## 7. Diagramas y tecnologías

### Diagrama de arquitectura

```mermaid
flowchart LR
    subgraph APP["App Android (MVVM)"]
        UI["UI: Jetpack Compose + Material 3"]
        VM["ViewModel + StateFlow"]
        REPO["Repository"]
        ROOM[("Room<br/>datos locales")]
        DS[("DataStore<br/>sesión")]
        UI --> VM --> REPO
        REPO --> ROOM
        REPO --> DS
    end

    subgraph MS["Microservicios Spring Boot"]
        AUTH["auth-service :8081"]
        TICK["tickets-service :8082"]
        DBA[("H2 auth-db")]
        DBT[("H2 tickets-db")]
        AUTH --> DBA
        TICK --> DBT
        TICK -- "GET /auth/me" --> AUTH
    end

    EXT["API externa<br/>Nager.Date (feriados)"]

    REPO -- "Retrofit /login" --> AUTH
    REPO -- "Retrofit CRUD" --> TICK
    REPO -- "Retrofit (sin token)" --> EXT
```

### Diagrama de flujo (de la acción del usuario a la base de datos y de vuelta)

```mermaid
sequenceDiagram
    actor U as Usuario
    participant UI as Pantalla (Compose)
    participant VM as ViewModel
    participant R as Repository
    participant T as tickets-service
    participant A as auth-service
    participant DB as H2 (tickets-db)
    participant L as Room (local)

    U->>UI: Pulsa "Crear solicitud"
    UI->>VM: create(datos, ubicación)
    VM->>VM: valida campos
    VM->>R: createTicket(request)
    R->>T: POST /tickets + token
    T->>A: GET /auth/me (valida token)
    A-->>T: usuario y rol
    T->>T: valida permisos
    T->>DB: INSERT ticket + historial
    DB-->>T: ok
    T-->>R: ticket creado (201)
    R->>L: guarda copia local
    R-->>VM: Result.success
    VM-->>UI: StateFlow (created = true)
    UI-->>U: vuelve a la lista actualizada
```

Para la defensa, los diagramas se exportan como imagen (por ejemplo desde <https://mermaid.live>) y se guardan en `docs/img/`.

### Tecnologías y su función

| Tecnología | Función en la solución |
|---|---|
| Kotlin | Lenguaje de la app móvil |
| Jetpack Compose | Interfaz declarativa de todas las pantallas |
| Material 3 | Sistema de diseño: componentes, colores y tipografía |
| Navigation Compose | Navegación entre login, lista, detalle y crear |
| ViewModel + StateFlow | Estado de la UI (MVVM) que sobrevive a rotaciones |
| Room | Base de datos local: caché y trabajo sin conexión |
| DataStore | Guarda la sesión (token y usuario) |
| Retrofit + OkHttp + Gson | Consumo de los microservicios y de la API externa |
| Corrutinas y Flow | Operaciones asíncronas y datos reactivos |
| API de ubicación del sistema | Recurso nativo: coordenadas del dispositivo |
| JUnit, MockK, coroutines-test | Pruebas unitarias de ViewModels y repositorios |
| Spring Boot (Web, Data JPA, Validation) | Microservicios REST con validaciones |
| H2 | Base de datos de cada microservicio |
| BCrypt (spring-security-crypto) | Cifrado de claves en `auth-service` |
| Maven | Compilación y pruebas de los microservicios |
| Gradle (Kotlin DSL) | Compilación, firma y pruebas de la app |
| keytool / apksigner | Creación de la llave y verificación del APK firmado |
| Git y GitHub | Control de versiones y trabajo colaborativo con ramas |

### Estructura MVVM y paquetes

```
app/src/main/java/cl/panalbit/panalsuite/
├── ui/            Compose: login/, tickets/, navigation/, theme/, common/  (+ ViewModels)
├── domain/        Modelos y reglas sin dependencias de Android (Validators, Permissions, DueCalculator)
├── data/
│   ├── local/     Room (entidades, DAOs) y DataStore (SessionManager)
│   ├── remote/    Retrofit: AuthApi, TicketsApi, HolidaysApi
│   └── repository/ AuthRepository, TicketRepository, HolidayRepository
└── PanalApp.kt    Contenedor de dependencias

microservices/
├── auth-service/     paquetes: config, controller, dto, exception, model, repository
└── tickets-service/  paquetes: config, controller, domain, dto, exception, model, repository, security, service
```

La UI nunca habla con la red ni con la base de datos: solo observa el estado del ViewModel, y el ViewModel delega en los repositorios.

## Convención de código

Clases, funciones, variables y paquetes están en **inglés**; solo los textos visibles para el usuario están en español.

## Trabajo en equipo

Cada integrante trabaja en ramas propias (`feature/...`) y las une a `main` mediante Pull Request. El historial de commits de ambos integrantes se puede ver en la pestaña *Commits* del repositorio.
