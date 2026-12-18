# Batch Engine — Motor de Procesamiento Batch Configurable

Sistema distribuido de procesamiento batch para archivos TXT de gran volumen, basado en Spring Batch. Permite configurar plantillas, campos, transformaciones y destinos sin modificar código.

---

## ¿Qué problema resuelve?

Procesar archivos TXT masivos (millones de registros) de forma configurable, paralela y extensible — sin escribir código nuevo para cada caso de uso. Todo el comportamiento se configura a través de una API REST.

---

## Arquitectura General

```mermaid
graph TB
    subgraph Cliente
        U[Usuario / Sistema externo]
    end

    subgraph config-api[:8081 Config API]
        CA[Gestión de Plantillas]
        CA --> DB1[(PostgreSQL\nbte_template\nbte_template_field\nbte_field_transformation\nbte_destination\nbte_destination_mapping)]
    end

    subgraph job-api[:8082 Job API]
        JA[Orquestador de Jobs]
        JA --> DB2[(PostgreSQL\nbte_job_execution\nbte_job_execution_error)]
    end

    subgraph core[:8083 Core]
        CO[Motor Batch]
        CO --> DB1
        CO --> DB3[(PostgreSQL\nbte_core_execution\nbte_core_error)]
        CO --> DB4[(MongoDB\nColecciones dinámicas)]
    end

    U -->|CRUD plantillas| CA
    U -->|Lanzar job| JA
    JA -->|HTTP POST /api/v1/jobs/run| CO
    JA -->|HTTP GET /api/v1/jobs/status| CO
```

---

## Proyectos

El sistema está compuesto por 3 microservicios independientes:

### 1. `config-api` — Puerto 8081

Administra toda la configuración del motor batch. Permite definir cómo se debe leer, interpretar y escribir cada archivo.

**Responsabilidades:**
- CRUD de plantillas de procesamiento
- Definición de campos por plantilla
- Configuración de cadenas de transformación por campo
- Configuración de destinos de escritura y sus mappings

**Swagger:** `http://localhost:8081/swagger-ui.html`

---

### 2. `engine-core-api` — Puerto 8082 (Job API)

Punto de entrada para lanzar y monitorear ejecuciones. Actúa como orquestador — recibe la solicitud, llama al core y expone el estado al usuario.

**Responsabilidades:**
- Recibir solicitudes de ejecución de jobs
- Delegar el procesamiento al core via Feign
- Persistir el historial de ejecuciones
- Exponer estado, errores y reportes de cada ejecución

**Swagger:** `http://localhost:8082/swagger-ui.html`

---

### 3. `engine-core-job` — Puerto 8083 (Core)

El motor real. Es el único que toca los archivos, transforma datos y escribe en los destinos. No expone endpoints públicos — solo recibe llamadas del job-api.

**Responsabilidades:**
- Leer archivos TXT por streaming (sin cargar en memoria)
- Particionar el archivo para procesamiento paralelo
- Extraer campos (longitud fija o delimitado)
- Aplicar cadenas de transformaciones configurables
- Validar campos obligatorios y tipos
- Escribir en múltiples destinos (PostgreSQL, MongoDB, Kafka, File)
- Registrar errores línea por línea
- Exponer estado de ejecución al job-api

**Swagger:** `http://localhost:8083/swagger-ui.html`

---

## Flujo completo de una ejecución

```mermaid
sequenceDiagram
    actor U as Usuario
    participant JA as Job API :8082
    participant CO as Core :8083
    participant CA as Config API :8081
    participant PG as PostgreSQL
    participant MG as MongoDB

    U->>JA: POST /api/v1/jobs/execute
    Note right of U: { jobName, templateId, filePath }

    JA->>JA: Guarda ejecución PENDING
    JA->>CO: POST /api/v1/jobs/run
    CO->>CO: Genera executionId (UUID)
    CO-->>JA: { executionId, status: RUNNING }
    JA-->>U: { id, status: RUNNING }

    CO->>PG: Carga plantilla (cacheada)
    CO->>CO: Particiona archivo en N rangos

    par Procesamiento paralelo
        CO->>CO: Worker 1: lee → extrae → transforma → valida
        CO->>CO: Worker 2: lee → extrae → transforma → valida
        CO->>CO: Worker N: lee → extrae → transforma → valida
    end

    CO->>PG: Escribe registros (batch insert)
    CO->>MG: Escribe documentos (bulk write)
    CO->>PG: Actualiza estado → COMPLETED

    U->>JA: PATCH /api/v1/jobs/{id}/refresh
    JA->>CO: GET /api/v1/jobs/{executionId}/status
    CO-->>JA: { status: COMPLETED, totalRecords, errors }
    JA-->>U: Reporte actualizado

    U->>JA: GET /api/v1/jobs/{id}/report
    JA-->>U: { total, exitosos, errores, duracion, tasa exito }
```

---

## Endpoints

### Config API — `http://localhost:8081`

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| POST | `/api/v1/templates` | Crear plantilla |
| GET | `/api/v1/templates` | Listar plantillas |
| GET | `/api/v1/templates/{id}` | Obtener plantilla |
| GET | `/api/v1/templates/{id}/complete` | Plantilla con campos y destinos |
| PUT | `/api/v1/templates/{id}` | Actualizar plantilla |
| DELETE | `/api/v1/templates/{id}` | Eliminar plantilla |
| POST | `/api/v1/templates/{id}/fields` | Agregar campo |
| GET | `/api/v1/templates/{id}/fields` | Listar campos |
| PUT | `/api/v1/templates/{id}/fields/{fieldId}` | Actualizar campo |
| DELETE | `/api/v1/templates/{id}/fields/{fieldId}` | Eliminar campo |
| POST | `/api/v1/templates/{id}/fields/{fieldId}/transformations` | Agregar transformación |
| DELETE | `/api/v1/templates/{id}/fields/{fieldId}/transformations/{tid}` | Eliminar transformación |
| PATCH | `/api/v1/templates/{id}/fields/{fieldId}/transformations/reorder` | Reordenar transformaciones |
| POST | `/api/v1/templates/{id}/destinations` | Agregar destino |
| GET | `/api/v1/templates/{id}/destinations` | Listar destinos |
| PUT | `/api/v1/templates/{id}/destinations/{destId}` | Actualizar destino |
| DELETE | `/api/v1/templates/{id}/destinations/{destId}` | Eliminar destino |
| POST | `/api/v1/templates/{id}/destinations/{destId}/mappings` | Agregar mapping |
| DELETE | `/api/v1/templates/{id}/destinations/{destId}/mappings/{mid}` | Eliminar mapping |

---

### Job API — `http://localhost:8082`

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| POST | `/api/v1/jobs/execute` | Lanzar un job |
| GET | `/api/v1/jobs` | Historial de ejecuciones |
| GET | `/api/v1/jobs?status=RUNNING` | Filtrar por estado |
| GET | `/api/v1/jobs/{id}` | Detalle de ejecución |
| PATCH | `/api/v1/jobs/{id}/refresh` | Sincronizar estado con el core |
| GET | `/api/v1/jobs/{id}/errors` | Errores de la ejecución |
| GET | `/api/v1/jobs/{id}/report` | Reporte final |

---

### Core — `http://localhost:8083` (API interna)

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| POST | `/api/v1/jobs/run` | Lanzar job (llamado por job-api) |
| GET | `/api/v1/jobs/{executionId}/status` | Estado de ejecución |
| GET | `/api/v1/jobs/available` | Jobs registrados |
| GET | `/api/v1/jobs` | Todas las ejecuciones |

---

## Transformaciones disponibles

Las transformaciones se configuran por campo desde la plantilla. Se ejecutan en cadena según el `orderIndex`.

| Nombre | Descripción | Parámetros |
|--------|-------------|------------|
| `trim` | Elimina espacios al inicio y fin | — |
| `uppercase` | Convierte a mayúsculas | — |
| `lowercase` | Convierte a minúsculas | — |
| `removeLeadingZeros` | Elimina ceros a la izquierda | — |
| `toInteger` | Convierte a entero | — |
| `toLong` | Convierte a long | — |
| `parseDate` | Parsea fecha con formato de entrada y salida | `inputFormat`, `outputFormat` |
| `formatDate` | Formatea una fecha ISO a otro formato | `outputFormat` |
| `replace` | Reemplaza texto | `target`, `replacement` |
| `regexReplace` | Reemplaza con expresión regular | `pattern`, `replacement` |
| `formatRut` | Formatea RUT chileno | `format`: `POINTS_DASH`, `DASH_ONLY`, `CLEAN` |

---

## Destinos soportados

| Tipo | Descripción | Config requerida |
|------|-------------|------------------|
| `POSTGRESQL` | Tabla con columnas dinámicas | `targetTable` |
| `MONGODB` | Colección con campos dinámicos | `targetCollection` |
| `KAFKA` | Topic configurable | `targetTopic` |
| `FILE` | Archivo de salida delimitado | `targetPath` |
| `REST` | Endpoint HTTP | `targetUrl` |

**Estado del prototipo:** los writers PostgreSQL y MongoDB están disponibles. FILE, KAFKA y REST todavía no forman parte del flujo funcional y no deben seleccionarse como destinos.

---

## Tipos de archivo soportados

| Tipo | Descripción | Config requerida |
|------|-------------|------------------|
| `FIXED` | Longitud fija por campo | `position` + `length` por campo |
| `DELIMITED` | Separado por delimitador | `separator` en la plantilla |

### Separadores soportados
`|` `\t` `TAB` `;` `,` `/` o cualquier otro configurable

---

## Rendimiento estimado

Procesando un archivo de 15 millones de líneas en hardware modesto (4 cores, SSD, BD local):

| Configuración | Tiempo estimado |
|---------------|-----------------|
| 1 hilo, chunk 500 | ~45-60 min |
| 4 hilos, chunk 1000 | ~12-15 min |
| 8 hilos, chunk 2000 | ~6-8 min |
| 8 hilos, chunk 5000 | ~4-5 min |

Configuración por defecto del core: **8 particiones, chunk de 1000 registros**.

---

## Stack tecnológico

| Capa | Tecnología |
|------|------------|
| Framework batch | Spring Batch 5 |
| Framework web | Spring Boot 3.5 |
| Persistencia relacional | Spring Data JPA + PostgreSQL |
| Persistencia documental | Spring Data MongoDB |
| Comunicación entre servicios | OpenFeign |
| Caché de plantillas | Caffeine |
| Migraciones BD | Liquibase |
| Documentación API | SpringDoc OpenAPI (Swagger) |
| Lenguaje | Java 17 |
| Build | Maven |
| Infraestructura local | Docker + Docker Compose |

---

## Requisitos

- Java 17+
- Maven 3.8+
- Docker + Docker Compose

---

## Levantar el prototipo

### Requisitos

- Docker Desktop con Docker Compose v2.
- Para desarrollo fuera de Docker: Java 17+, Node.js 22+ y npm.

### Ejecutar el sistema completo

Desde la raíz del repositorio:

```bash
docker compose up --build -d
```

La primera ejecución compila las tres APIs Java y Angular. Direcciones por defecto:

| Componente | Dirección |
|---|---|
| Frontend | `http://localhost:4200` |
| Config API Swagger | `http://localhost:8081/swagger-ui.html` |
| Job API Swagger | `http://localhost:8082/swagger-ui.html` |
| Core Swagger | `http://localhost:8083/swagger-ui.html` |
| PostgreSQL | `localhost:5432`, base `batch_engine` |
| MongoDB | `localhost:27017`, base `batch_engine` |

Docker Compose monta `./samples` como `/data` de solo lectura en el core. Las tablas `public.demo_pipe` y `public.demo_fixed` se crean automáticamente solo cuando PostgreSQL inicializa un volumen nuevo. Si ya existe el volumen, créalas manualmente ejecutando `docker/postgres/init/001-demo-tables.sql`.

Para apagar los servicios sin borrar datos: `docker compose down`. Para borrar también los volúmenes de datos se requiere `docker compose down -v` (destructivo).

### Prueba rápida: archivo delimitado

1. En la UI, crea una plantilla `DELIMITED` con separador `|` y `onError=CONTINUE`.
2. Crea estos campos (posición base cero): `id` STRING posición 0, `name` STRING posición 1 y `age` INTEGER posición 2.
3. Crea un destino POSTGRESQL con tabla `public.demo_pipe`; añade mappings `id→id`, `name→name`, `age→age`.
4. En Jobs ejecuta `genericFileJob`, elige la plantilla y usa `/data/delimited-input.txt`.
5. El archivo incluye una edad inválida intencionalmente para revisar el registro de errores.

### Prueba rápida: archivo de ancho fijo

1. Crea una plantilla `FIXED` con `onError=STOP`.
2. Crea `id` STRING posición 0 largo 4; `name` STRING posición 4 largo 10; `age` INTEGER posición 14 largo 3.
3. Crea destino PostgreSQL `public.demo_fixed` y mappings `id→id`, `name→name`, `age→age`.
4. Ejecuta el job con `/data/fixed-input.txt`.

Los datos de salida se pueden consultar en PostgreSQL o MongoDB. El estado del job y los errores se consultan desde Historial.

### Ejecución local de desarrollo

1. `docker compose up -d postgres mongodb`
2. Inicia los módulos Java con sus wrappers Maven (`mvnw.cmd spring-boot:run` en Windows; `./mvnw spring-boot:run` en Linux/macOS), en orden: `config-api`, `engine-core-job`, `engine-core-api`.
3. En `spring-batch-ui`, ejecuta `npm ci` y `npm start`.

Las conexiones aceptan `DB_URL`, `DB_USER`, `DB_PASS`, `MONGO_URI` y `CORE_URL`. Los puertos Docker se pueden sobreescribir con `POSTGRES_PORT`, `MONGODB_PORT`, `CONFIG_API_PORT`, `ENGINE_API_PORT`, `ENGINE_CORE_PORT` y `UI_PORT`. `BATCH_INPUT_DIR` permite cambiar el directorio host montado como `/data`.

---

## Estructura del proyecto

```
Springbatch/
├── docker-compose.yml
├── samples/                    → Archivos delimitados y de ancho fijo para pruebas
├── config-api/               → Puerto 8081 — Administración de plantillas
├── engine-core-job/          → Puerto 8083 — Motor batch (core)
├── engine-core-api/          → Puerto 8082 — Orquestador de jobs
└── spring-batch-ui/          → Puerto 4200 — Frontend Angular
```

---

## Agregar un nuevo Job

Solo crear una clase que implemente `BatchJobDefinition` en el core:

```java
@Component
public class MiNuevoJob implements BatchJobDefinition {

    @Override
    public String getJobName() {
        return "miNuevoJob";
    }

    @Override
    public Job buildJob(JobRunRequest request, String executionId) {
        // definir steps propios
    }
}
```

El `BatchJobRegistry` lo detecta automáticamente. El job-api no necesita cambios.

---

## Agregar una nueva Transformación

Solo crear un bean que implemente `FieldTransformer` en el core:

```java
@Component
public class MiTransformer implements FieldTransformer {

    @Override
    public String getName() {
        return "miTransformacion";
    }

    @Override
    public String transform(String value, Map<String, String> parameters) {
        // lógica de transformación
        return value;
    }
}
```

El `TransformerRegistry` lo detecta automáticamente. No hay que modificar nada más.

---

## Estado operativo verificado — 2026-12-18

El entorno Docker Desktop quedó operativo con Docker 29.9.2 y Compose v5.6.1. Se verificaron:

- Los seis servicios de `docker-compose.yml` levantados.
- PostgreSQL y MongoDB en estado `healthy`.
- Config API en `8081`, Job API en `8082`, Core en `8083` y UI en `4200` respondiendo HTTP 200.
- Las suites Java completas de `config-api`, `engine-core-api` y `engine-core-job` pasando con PostgreSQL/MongoDB disponibles.
- Primera ejecución integrada DELIMITED desde Job API hacia Core y PostgreSQL.

La primera ejecución real mostró un bloqueo de metadatos que ya quedó corregido: el Core inicializa las tablas `BATCH_*` de Spring Batch antes de construir el JobRepository.

Aún pendiente: validar con exactitud los contadores y rangos de partición, completar escrituras MongoDB y FIXED, y ejecutar la demostración completa desde Angular.

### Estado del pack DELIMITED — 2026-12-18

El pack de partición y contadores quedó validado de forma integrada:

- Suite completa de `engine-core-job`: 13 tests, 0 fallos/errores.
- Ejecución Docker real: `COMPLETED`, total=2, éxito=1, error=1.
- PostgreSQL confirmó una fila válida escrita en `public.demo_pipe`.
- Se corrigieron rangos/reinicio fuera de límites y el conteo que incluía el paso master.

Pendiente del siguiente pack: reinicio real de Spring Batch, flujo FIXED, escritura MongoDB y validación desde Angular.

### Estado del pack FIXED y MongoDB — 2026-12-18

También quedó verificado el flujo FIXED con dos destinos:

- Plantilla FIXED id=2 creada con campos `id`, `name`, `age`.
- Ejecución id=4: `COMPLETED`, 2 totales, 2 éxitos, 0 errores.
- PostgreSQL recibió dos filas en `public.demo_fixed`.
- MongoDB recibió dos documentos en la colección `fixed_demo`.
- Suite completa de `engine-core-job`: 14 tests, 0 fallos/errores.

Siguiente frente: ejecutar `onError=CONTINUE/FAIL`, probar reinicio de Spring Batch y validar los flujos desde Angular.

### Estado de onError — 2026-12-18

- `CONTINUE` quedó probado con una ejecución DELIMITED: registró el error y terminó `COMPLETED`.
- `STOP` quedó probado con ejecución id=5: terminó `FAILED` por la edad `TREINTA` en la línea 2.
- El enum real de la API es `STOP`/`CONTINUE`; `FAIL` no es un valor aceptado actualmente.
- Se confirmó un gap: en `STOP`, el detalle se guarda en `error_message` de la ejecución, pero no como fila de `bte_core_error`.