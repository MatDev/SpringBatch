# Progreso de auditoría técnica — SpringBatch

> Documento de continuidad reconstruido a partir del progreso disponible de la sesión anterior. No sustituye una nueva verificación del estado actual del repositorio. La auditoría inicial fue de solo análisis; después se autorizaron e implementaron cambios para un MVP en una rama aparte, por lo que algunos hallazgos pueden haber cambiado.

## 1. Objetivo original de la auditoría

Realizar una auditoría técnica completa del proyecto actual, contrastando documentación e implementación y evaluando arquitectura, calidad, seguridad, configuración y pruebas. La solicitud original prohibía modificar archivos, implementar soluciones, instalar dependencias o ejecutar comandos que alterasen el proyecto durante esa auditoría. Los hallazgos debían estar sustentados por evidencia del repositorio, sin asumir que lo documentado funcionaba.

La auditoría se planteó en estas áreas: comprensión del proyecto; validación README frente al código; arquitectura; configuración; y revisión de implementación y pruebas. En la continuación, el usuario pidió un plan para llegar a un prototipo funcional. Más tarde autorizó trabajar en una rama independiente; esos cambios posteriores no forman parte de la auditoría de solo lectura.

## 2. Arquitectura identificada

El repositorio contiene una solución de procesamiento batch de archivos de texto, organizada en tres servicios Java y una aplicación Angular:

- **`config-api`**: API de configuración para plantillas, campos y destinos/mappings.
- **`engine-core-api`**: servicio/API del motor y componentes de ejecución/estado.
- **`engine-core-job`**: servicio de jobs Spring Batch, lectura y particionado de archivos, procesamiento, errores y writers.
- **`spring-batch-ui`**: frontend Angular para configuración y ejecución.
- **Persistencia/infraestructura**: PostgreSQL aparece en la configuración y en el Compose; MongoDB se incorporó como destino del MVP posterior. Hay archivos Liquibase y un SQL de inicialización de demostración.
- **Módulos/procesamiento**: formatos DELIMITED y FIXED; campos, transformaciones, validación, particionado y writers por destino.

Puertos observados/documentados en el trabajo posterior: config API 8081, Job API 8082, Core 8083, UI 4200, PostgreSQL 5432 y MongoDB 27017. Estos valores corresponden a la configuración del MVP y pueden parametrizarse en Compose; deben verificarse contra el estado actual antes de considerarlos definitivos.

La revisión inicial identificó una integración prevista entre Job API y Core mediante Feign, pero el Core no exponía el controlador REST correspondiente en ese momento. Tras la auditoría se añadió un controlador en `engine-core-job`; por tanto, ese hallazgo histórico debe volver a comprobarse en el código actual.

## 3. Archivos analizados

La información recuperada no contiene un inventario exacto de cada lectura ni líneas de evidencia. La lista siguiente recoge los archivos y grupos de archivos mencionados explícitamente como revisados; no debe interpretarse como una certificación exhaustiva de todas sus líneas.

### Documentación, infraestructura y configuración

- `Readme.md`
- `docker-compose.yml`
- `config-api/pom.xml`
- `engine-core-api/pom.xml`
- `engine-core-job/pom.xml`
- `config-api/src/main/resources/application.yaml`
- `engine-core-api/src/main/resources/application.yaml`
- `engine-core-job/src/main/resources/application.yaml`
- Changelogs y archivos master de Liquibase de `config-api`, `engine-core-api` y `engine-core-job`
- `spring-batch-ui/package.json`
- `spring-batch-ui/angular.json`
- `spring-batch-ui/README.md`
- `spring-batch-ui/proxy.conf.json`
- `AsyncConfig.java`, `BatchConfig.java`, `CorsConfig.java`, `EngineCoreJobApplication.java`

### Backend Java — APIs y dominio

- `TemplateController.java`
- `TemplateFieldController.java`
- `DestinationController.java`
- `JobExecutionController.java`
- `JobExecutionServiceImpl.java`
- `BatchEngineCoreClient.java`
- `JobRunRequest.java`, `JobRunResponse.java`, `JobStatusResponse.java`
- `CoreExecution.java`, `CoreError.java`
- `CoreExecutionRepository.java`, `CoreErrorRepository.java`

### Backend Java — procesamiento batch

- `GenericFileJob.java`
- `JobFactory.java`
- `BatchJobRegistry.java`
- `FilePartitioner.java`
- `RangedFlatFileItemReader.java`
- `TemplateAwareReader.java`
- `DelimitedLineMapper.java`, `FixedLengthLineMapper.java`
- `RecordProcessor.java`
- `FieldExtractor.java`, `DefaultRecordValidator.java`
- `TemplateLoader.java`
- `JobErrorHandler.java`
- `WriterRegistry.java`, `DestinationWriter.java`, `CompositeDestinationWriter.java`
- `DynamicJdbcWriter.java`, `DynamicMongoWriter.java`, `FlatFileDestinationWriter.java`, `KafkaDestinationWriter.java`

### Frontend Angular

- `api.service.ts`, `template.service.ts`, `job.service.ts`, `template-field.service.ts`, `destination.service.ts`
- Modelos `template.model.ts`, `template-field.model.ts`, `destination.model.ts`, `job.model.ts`
- `app.routes.ts`, `app.config.ts`
- Componentes de listas y formularios de plantillas, campos y destinos
- Componentes de historial y ejecución de jobs
- `app.component.ts`, `app.component.html`, `app.component.spec.ts`

### Pruebas que se revisaron o ejecutaron

- `ConfigApiApplicationTests.java`
- `EngineCoreApplicationTests.java`
- `EngineCoreJobApplicationTests.java`
- Después de la auditoría inicial se añadieron `FilePartitionerTest.java`, `PartitionedFileItemReaderTest.java` y `CoreJobControllerTest.java`. Las dos primeras tuvieron ejecución enfocada reportada como correcta; la última quedó pendiente de verificación en el resumen de continuidad.

## 4. Fases completadas

- **Comprensión del proyecto y documentación:** se leyó el README principal y se revisaron estructura, tecnologías, dependencias, configuración y patrones usados.
- **Comparación documentación/implementación:** se identificaron diferencias entre lo que se describía y lo que existía en el código. No se conserva en el resumen una matriz completa por cada funcionalidad.
- **Revisión arquitectónica:** se evaluaron separación de responsabilidades, acoplamiento, flujo entre servicios, procesamiento, manejo de errores y escalabilidad.
- **Revisión de configuración y pruebas:** se inspeccionaron archivos Maven, YAML, Liquibase, configuración Angular y pruebas. Se reportaron limitaciones de configuración de producción y cobertura.
- **Plan posterior de MVP:** se recomendó un vertical slice, priorizando API del Core → Job API → Spring Batch → PostgreSQL → estado/reportes → Angular.
- **Cambios posteriores a la auditoría:** en la rama `feature/springbatch-mvp` se implementaron correcciones y funcionalidades del MVP. El changelist `SpringBatch MVP` fue creado. No se reportó commit ni push.

## 5. Hallazgos confirmados con evidencia recuperada

Los hallazgos siguientes son los registrados en la auditoría previa. La evidencia disponible identifica los componentes/archivos relacionados, pero no conserva citas con número de línea ni extractos completos; una sesión nueva debe reabrir los archivos para renovar y precisar la evidencia.

1. **Faltaba la entrada REST que esperaba la integración con el Core.** La revisión de `BatchEngineCoreClient.java` y de los controladores de `engine-core-job` encontró que el Core no tenía el controlador correspondiente. Posteriormente se creó `engine-core-job/src/main/java/com/xanxs/engine_core_job/api/controller/CoreJobController.java`, por lo que es un hallazgo histórico, no una afirmación del estado presente.
2. **El particionador calculaba rangos que no llegaban al reader.** Se identificó en `FilePartitioner.java`, `RangedFlatFileItemReader.java` y `GenericFileJob.java`. Después se añadieron `PartitionedFileItemReader.java` y `FileLine.java`, y se modificó el flujo para pasar los rangos; verificar la solución actual.
3. **La llamada asíncrona de `JobFactory` era auto-invocada.** La auditoría observó `@Async` en un flujo donde el método se invocaba desde la misma clase, por lo que el proxy de Spring no interceptaría esa llamada. Más tarde se cambió a ejecución con un `TaskExecutor`; confirmar código y configuración vigentes.
4. **El writer FILE no tenía un ciclo completo de inicialización/cierre.** Hallazgo relacionado con `FlatFileDestinationWriter.java` y el registro/uso de writers (`WriterRegistry.java`, `CompositeDestinationWriter.java`). El resumen no indica que se haya corregido; comprobar antes de concluir.
5. **Kafka y REST estaban declarados, pero no implementados de extremo a extremo.** La evidencia señalada fue el registro de writers y la implementación disponible, incluyendo `KafkaDestinationWriter.java`; el MVP posterior limitó el flujo UI a PostgreSQL y MongoDB y documentó que FILE/KAFKA/REST quedaban fuera. Verificar el código y README actuales.
6. **Configuración de seguridad insuficiente para producción.** Se reportó ausencia de autenticación/seguridad y CORS abierto, con `CorsConfig.java` como archivo relevante. No se informa que esto se haya resuelto.
7. **Configuración de producción incompleta y pruebas escasas.** Se observaron pruebas de contexto y cobertura limitada frente a los flujos funcionales. El resumen no conserva detalles completos de perfiles, secretos ni conteo de tests; hacer una revisión actual antes de asignar severidad.
8. **El frontend tenía CRUD parcial y faltaban flujos de configuración/operación.** Se identificaron brechas en transformaciones, mappings, polling/seguimiento de ejecuciones, manejo de errores, edición y configuración de producción. Más tarde se agregaron servicios y paneles para transformaciones/mappings, interceptor HTTP y polling; validar cada flujo en UI y con APIs.

## 6. Riesgos pendientes de verificar

- **Pruebas de contexto con bases de datos:** la ejecución completa Maven reportada terminó en fallo al iniciar `EngineCoreJobApplicationTests.contextLoads` por falta de PostgreSQL accesible. Cuatro pruebas de particionador/reader sí pasaron. No se debe presentar la suite completa como verde ni atribuir el fallo a una regresión sin repetirla con la dependencia disponible.
- **`CoreJobControllerTest.java`:** se añadió después de la última compilación/prueba reportada. El resumen advierte que el literal JSON del test de request inválido podría tener comillas Java mal escapadas. Revisarlo y ejecutar el test enfocado.
- **Docker/Compose:** no se validó porque `docker` no estaba disponible en PATH. Dockerfiles, `docker-compose.yml`, Nginx, health checks, dependencias, puertos y volúmenes no están confirmados mediante `docker compose config` ni ejecución real.
- **Flujo end-to-end:** no hay evidencia de ejecución completa de DELIMITED ni FIXED con persistencia, mappings, estado final y reporte de errores.
- **MongoDB como destino:** se añadieron configuración y servicio del MVP, pero no se reporta prueba real de conexión/escritura.
- **Reinicio/particionado concurrente:** se añadieron persistencia de progreso y aislamiento por hilo; además de tests unitarios reportados, faltan pruebas con reinicios reales y varios workers en un job real.
- **Errores `onError`:** se conserva configuración `CONTINUE`/`FAIL` en el diseño del MVP, pero no se documenta una validación end-to-end para errores de lectura, transformación y escritura.
- **Seguridad:** autenticación, autorización, secretos, exposición de servicios y CORS continúan como riesgos hasta que una revisión del estado actual demuestre lo contrario.
- **Dependencias Angular:** `npm ci` reportó 73 vulnerabilidades (2 low, 37 moderate, 27 high, 7 critical). No se ejecutó `npm audit fix`; revisar avisos y versiones antes de desplegar.
- **Tamaño del bundle Angular:** se reportó build exitoso con warning del chunk inicial de 876.65 kB, por encima del presupuesto de 500 kB. No consta un build posterior explícito tras los últimos ajustes.
- **Datos de inicialización:** las tablas demo SQL se ejecutan al crear un volumen PostgreSQL nuevo; no se ha probado el caso de volumen ya existente.
- **Cambios preexistentes a preservar:** `.idea/compiler.xml` aparecía modificado antes de los cambios del MVP y tres artefactos `.codebase-memory/*` estaban sin seguimiento. Se indicó no alterarlos. Confirmar Git status antes de cualquier intervención.

## 7. Gaps identificados

### Funcionales y de integración

- Completar y validar el contrato entre Job API y Core en ejecución real.
- Demostrar el recorrido de archivos DELIMITED y FIXED hasta PostgreSQL y MongoDB.
- Probar mappings y transformaciones configurables, y verificar su orden/semántica.
- Confirmar que el estado y los contadores de éxitos/errores reflejan registros y errores de escritura.
- Aclarar y verificar el comportamiento de reinicio de jobs y la asignación de líneas físicas a particiones.
- Los destinos FILE, Kafka y REST no están dentro del MVP funcional reportado; los writers presentes no equivalen a integración verificada.

### Frontend

- Validar desde navegador las operaciones de plantillas, campos, transformaciones, destinos/mappings y ejecuciones.
- Confirmar manejo de errores de servidor, actualización/polling de ejecuciones activas y estados terminales.
- Revisar accesibilidad/UX, edición completa y configuración de entornos; el resumen solo recoge cambios parciales, no una validación sistemática.

### Operación y calidad

- Validar Compose y los cuatro Dockerfiles, el proxy Nginx, puertos y disponibilidad de bases de datos.
- Completar pruebas de integración y end-to-end; separar claramente pruebas unitarias de pruebas que requieren infraestructura.
- Resolver o aceptar explícitamente las vulnerabilidades reportadas por npm y el warning de tamaño del bundle.
- Evaluar autenticación/autorización, CORS y gestión de secretos antes de exponer servicios.

## 8. Análisis pendientes

1. Releer el estado actual de `Readme.md`, `docker-compose.yml`, los tres `application.yaml`, los POM y los changelogs Liquibase; distinguir cambios del MVP de las condiciones originales auditadas.
2. Inspeccionar `CoreJobControllerTest.java`, verificar su sintaxis y ejecutar los tests enfocados de `engine-core-job`.
3. Ejecutar pruebas de cada módulo y registrar cuáles requieren PostgreSQL/MongoDB. Repetir pruebas de contexto cuando la infraestructura esté disponible.
4. Revisar `DynamicJdbcWriter`, `DynamicMongoWriter`, `CompositeDestinationWriter` y `FlatFileDestinationWriter`, incluyendo validación de nombres/valores, transacciones, errores parciales y ciclo de vida.
5. Comprobar si el procesamiento `onError` es coherente en lectura, extracción, validación, transformación y escritura.
6. Revisar controladores y configuración de CORS/seguridad; determinar la exposición real de cada API y el tratamiento de credenciales.
7. Ejecutar `npm run build` y las pruebas Angular en el estado actual; registrar advertencias y validar llamadas reales a endpoints.
8. Cuando Docker esté disponible: `docker compose config`, levantar el stack limpio, revisar logs/health y ejecutar pruebas de ambos formatos, incluyendo un volumen nuevo y uno preexistente.
9. Actualizar los hallazgos con rutas y líneas precisas, clasificar cada uno por severidad y estado (`IMPLEMENTADO`, `PARCIALMENTE IMPLEMENTADO`, `NO IMPLEMENTADO` o `NO VERIFICABLE`) y adjuntar comandos/resultados reproducibles.

## 9. Próximos pasos recomendados

1. **Preservar el estado de trabajo:** consultar Git status, rama y changelist. La rama informada es `feature/springbatch-mvp`; no tocar `.idea/compiler.xml` ni los artefactos de `.codebase-memory` preexistentes.
2. **Cerrar el test pendiente:** leer `engine-core-job/src/test/java/com/xanxs/engine_core_job/api/controller/CoreJobControllerTest.java`, corregirlo solo si procede y ejecutar la prueba enfocada; registrar resultado.
3. **Validar sin infraestructura:** ejecutar compilación, tests unitarios Java y build/tests Angular disponibles; no declarar como fallidas por código las pruebas de contexto que no pueden acceder a la base de datos.
4. **Validar infraestructura:** con Docker y servicios disponibles, comprobar Compose y ejecutar el stack. Probar primero DELIMITED → PostgreSQL y luego FIXED; después probar MongoDB y escenarios `onError`.
5. **Revisar seguridad y dependencias:** tratar CORS/autenticación/secretos y el reporte de 73 vulnerabilidades como tareas explícitas, sin aplicar actualizaciones masivas sin revisar compatibilidad.
6. **Completar el informe técnico:** refrescar evidencia en los archivos actuales, indicar qué hallazgos históricos quedaron corregidos por el MVP y documentar qué sigue sin verificar.
7. **No asumir cierre ni despliegue:** no consta commit/push ni validación end-to-end satisfactoria en la sesión previa.

---

### Nota de alcance

Este archivo documenta el progreso recuperable y las limitaciones de evidencia. No afirma que los hallazgos sigan vigentes después de los cambios del MVP. La próxima sesión debe verificar el código y las pruebas actuales antes de corregir, cerrar o reclasificar cualquier hallazgo.

## Actualización de continuidad — 2026-12-18 (Docker operativo)

- Docker Desktop 29.9.2 y Docker Compose v5.6.1 están disponibles y operativos.
- `docker compose config --quiet` pasó. Las cuatro imágenes Java/Angular se construyeron y los seis contenedores levantaron correctamente.
- `docker compose ps` confirmó PostgreSQL y MongoDB `healthy`; config API 8081, Job API 8082, Core 8083 y UI 4200 están `Up`.
- `/actuator/health` respondió 200 en las tres APIs; `/api/v1/jobs/available` respondió 200 y `/` de Angular respondió 200.
- Suites completas ejecutadas con infraestructura: config-api 1/1, engine-core-api 1/1 y engine-core-job 9/9, todas con `BUILD SUCCESS`.
- Se creó una plantilla DELIMITED real mediante REST con campos, destino PostgreSQL y mappings.
- Se lanzó el job desde Job API y se confirmó la llamada Feign al Core con HTTP `202` y el mismo `coreExecutionId` en ambos servicios.
- La primera ejecución falló por una causa real y reproducible: faltaban las tablas de metadatos Spring Batch (`BATCH_JOB_INSTANCE`, entre otras). Se añadió inicialización del esquema PostgreSQL en `BatchConfig.java` y se reconstruyó/reinició `engine-core-job`.
- El reintento terminó `COMPLETED`: 4 totales, 3 éxitos y 1 error según Core/Job API. PostgreSQL confirmó una fila válida (`1001`, `Ana`, `25`) en `public.demo_pipe`. Esta ejecución revela un problema pendiente de contar/procesar correctamente el archivo de 2 líneas de datos; no debe darse por cerrado el particionador hasta corregirlo y verificar duplicación/pérdida.
- MongoDB está conectado y `healthy`, con el driver Core reportando conexión exitosa, pero aún falta una escritura/documental real y su comprobación.

### Cambios realizados

- `docker-compose.yml`: el healthcheck de PostgreSQL usa ahora `POSTGRES_USER` y `POSTGRES_DB`.
- `spring-batch-ui/.dockerignore`: excluye `node_modules`, `.angular`, `dist`, `coverage` y artefactos locales del contexto Docker.
- `engine-core-job/src/main/java/com/xanxs/engine_core_job/config/BatchConfig.java`: inicializa `schema-postgresql.sql` antes de crear el JobRepository.

### Corrección integrada del pack DELIMITED — 2026-12-18

- Se corrigió `RangedFlatFileItemReader.open`: ahora valida `currentLine` guardado dentro del rango físico de la partición.
- Se corrigió `GenericFileJob.afterJob`: ya no suma `readCount` del paso master junto con los worker steps.
- Se normalizó `ExecutionTracker.markCompleted` para mantener `total = success + error` y evitar valores negativos/inconsistentes.
- Añadidos tests de reinicio fuera de rango y contadores normalizados.
- Pruebas completas `engine-core-job`: 13 tests, 0 fallos/errores.
- Ejecución Docker real id=3: estado `COMPLETED`, total=2, éxito=1, error=1.
- PostgreSQL confirmó escritura válida de la línea `1001|Ana|25`; la ejecución inválida quedó registrada como error.

Pendiente del siguiente pack: prueba de reinicio real de Spring Batch, flujo FIXED, escritura MongoDB y validación desde Angular.

### Pack FIXED y MongoDB — 2026-12-18

- Se creó plantilla `FIXED-MONGO-PG-20261218` (id 2) con tres campos: `id` [0,4], `name` [4,10], `age` [14,3].
- Se configuraron destinos PostgreSQL `public.demo_fixed` y MongoDB colección `fixed_demo` con mappings completos.
- Ejecución id 4: `COMPLETED`, 2 totales, 2 éxitos, 0 errores.
- PostgreSQL confirmó dos filas: `0001 Ana 25` y `0002 Luis 30`.
- MongoDB confirmó dos documentos con `id`, `name` y `age`.
- Suite final `engine-core-job`: 14 tests, 0 fallos/errores; se añadió `FixedLengthLineMapperTest`.

Pendiente inmediato: escenarios `onError=CONTINUE/FAIL`, reinicio real de Spring Batch y validación funcional completa desde Angular, antes de declarar la demostración end-to-end cerrada.

### Prueba integrada de onError — 2026-12-18

- La prueba `CONTINUE` ya quedó evidenciada por la ejecución DELIMITED id 3: estado `COMPLETED`, 1 error registrado.
- La prueba `STOP` quedó evidenciada por ejecución id 5 con plantilla id 3.
- Resultado: estado `FAILED`, error fatal en línea 2, mensaje: `Campo 'age' debe ser INTEGER, valor: 'TREINTA'`.
- Gap confirmado: `STOP` registra el mensaje en `bte_core_execution.error_message`, pero no crea una fila en `bte_core_error`.
- El contrato real de la API usa `STOP` y `CONTINUE`; no acepta `FAIL` en `OnErrorBehavior`.

### Validación Angular desde navegador — 2026-12-18

- `npm run build` en `spring-batch-ui`: correcto; queda el warning existente del bundle inicial (877.93 kB frente al presupuesto de 500 kB).
- `npm test -- --watch=false --browsers=ChromeHeadless`: 5 tests, 0 fallos.
- Navegación real contra las APIs: Templates mostró 3 configuraciones; Fields, sus campos; Destinations, sus destinos; Jobs listó ejecuciones existentes; History abrió el reporte #4 (2 registros, 2 OK, 0 errores). No se observaron errores de consola.
- Desde el formulario Angular se lanzó el template `FIXED-MONGO-PG-20261218` con un archivo temporal de ancho fijo y `requestedBy=angular-e2e`. Job #6 terminó `COMPLETED`; el reporte abierto desde History mostró 1 total, 1 OK, 0 errores (100%). La UI recibió HTTP 201 al ejecutar y HTTP 200 al consultar/refrescar. El archivo temporal se eliminó tras la ejecución.
- La prueba detectó las métricas del Dashboard hardcodeadas en cero. Se conectaron a las APIs y se agregaron pruebas unitarias; en navegador se observaron 3 templates, 9 fields, 3 destinations y 5 jobs antes de la ejecución #6.
- Para validar el código actualizado se usó `ng serve` temporal en `http://localhost:4300`, con proxy a las APIs; se apagó al terminar. El servicio UI existente en `http://localhost:4200` todavía sirve el bundle previo. El cambio del Dashboard requiere reconstruir/recrear la imagen UI; no se pudo hacerlo aquí porque `docker` no está disponible en PATH.
- Persistencia del nuevo registro de prueba en PostgreSQL/MongoDB no se consultó independientemente en esta sesión; el reporte confirma la ejecución y sus contadores, no sustituye esa comprobación.
