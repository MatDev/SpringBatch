# Tareas y progreso del MVP SpringBatch

> Documento de seguimiento para reanudar el trabajo. Actualizado el 2026-12-18 a partir del estado del repositorio y de `AUDIT_PROGRESS.md`. Los estados distinguen código presente de validación efectiva. No considerar una tarea completada solo porque exista configuración o documentación.
>
> **Secuencia original conservada sin reordenar:**
> 1. Configurar el entorno Docker.
> 2. Crear API REST del core.
> 3. Añadir pruebas esenciales del core.
> 4. Conectar el Job API con el core.
> 5. Corregir partición y rangos.
> 6. Completar PostgreSQL y MongoDB.
> 7. Probar una ejecución completa.
> 8. Completar las pantallas Angular necesarias.
> 9. Ejecutar una demostración end-to-end.

## Estado resumido

| # | Tarea | Estado actual | Qué falta para cerrarla |
|---|---|---|---|
| 1 | Configurar el entorno Docker | **COMPLETADO** | Docker Desktop 29.9.2 con Compose v5.6.1 disponible; configuración Compose válida; las cuatro imágenes construyeron y los seis contenedores están arriba. PostgreSQL y MongoDB reportan `healthy`; las APIs y UI responden HTTP 200. |
| 2 | Crear API REST del core | **COMPLETADO; runtime verificado** | Core respondió `202` y sus endpoints `/run`, `/status`, `/available` fueron probados; faltan únicamente casos negativos adicionales. |
| 3 | Añadir pruebas esenciales del core | **COMPLETADO** | Suite completa final de `engine-core-job`: 14 pruebas, 0 fallos/errores. Incluye controller, contexto, particionador, reinicio, contadores y FIXED. |
| 4 | Conectar el Job API con el core | **COMPLETADO (flujo REST básico)** | Se lanzó una ejecución real desde Job API y se sincronizó el estado mediante refresh; contrato confirmado con Feign. |
| 5 | Corregir partición y rangos | **COMPLETADO (DELIMITED/FIXED básico)** | Rangos físicos y reinicio fuera de rango corregidos. Suite completa 14/14; falta reinicio real de Spring Batch y escenarios avanzados. |
| 6 | Completar PostgreSQL y MongoDB | **COMPLETADO (pack FIXED)** | PostgreSQL y MongoDB recibieron escrituras reales; ejecución FIXED verificó 2/2 registros válidos y dos documentos. Falta probar errores parciales y `onError`. |
| 7 | Probar una ejecución completa | **PARCIAL** | Ejecuciones reales completadas para DELIMITED→PostgreSQL y FIXED→PostgreSQL/MongoDB. Faltan escenarios CONTINUE/FAIL, reinicio real y recorrido desde Angular. |
| 8 | Completar las pantallas Angular necesarias | **PARCIAL; build/tests actuales pasan** | Build y 3 pruebas pasan; falta comprobar los flujos desde navegador contra las APIs. |
| 9 | Ejecutar una demostración end-to-end | **PENDIENTE** | Hacer y registrar una demostración real del flujo completo, no solo seguir instrucciones del README. |

## Detalle por secuencia

### 1. Configurar el entorno Docker — PARCIAL

**Implementado / evidencia en el repositorio**

- `docker-compose.yml` declara PostgreSQL, MongoDB, las tres APIs Java y la UI, variables, puertos, dependencias/health checks y montaje de muestras.
- Hay Dockerfiles para `config-api`, `engine-core-api`, `engine-core-job` y `spring-batch-ui`.
- `spring-batch-ui/nginx.conf` configura el servicio web/proxy.
- `docker/postgres/init/001-demo-tables.sql` y `samples/` proveen datos de demostración.

**Validación registrada**

- Comprobación actual: `docker`, `podman` y `nerdctl` no están en PATH; WSL está habilitado pero no tiene distribuciones listadas. No se encontraron servicios Windows de PostgreSQL/MongoDB. Por ello no se pudo ejecutar `docker compose config`, construir imágenes ni levantar el stack. `AUDIT_PROGRESS.md` también registra esta limitación histórica.

**Para cerrar**

- [x] Comprobar si Docker está disponible: no está en PATH; la configuración runtime queda bloqueada.
- [x] Ejecutar `docker compose config` y resolver errores de sintaxis/configuración si aparecen.
- [x] Construir las imágenes y levantar el stack.
- [x] Revisar health/status y logs de cada servicio.
- [x] Probar volumen PostgreSQL nuevo y existente; confirmar el comportamiento de inicialización documentado.

### 2. Crear API REST del core — IMPLEMENTADA; runtime no verificado

**Implementado / evidencia**

- `engine-core-job/src/main/java/com/xanxs/engine_core_job/api/controller/CoreJobController.java` expone las operaciones de ejecución, estado y listado descritas en el código.

**Para cerrar**

- [ ] Confirmar rutas, payloads, respuestas y códigos HTTP contra el contrato Feign.
- [ ] Iniciar el servicio y probar endpoints reales, incluyendo ejecución inexistente y request inválido.

### 3. Añadir pruebas esenciales del core — COMPLETADO (pruebas enfocadas)

**Implementado / evidencia**

- `engine-core-job/src/test/java/com/xanxs/engine_core_job/reader/FilePartitionerTest.java`
- `engine-core-job/src/test/java/com/xanxs/engine_core_job/reader/PartitionedFileItemReaderTest.java`
- Se ejecutaron 3 pruebas de `FilePartitionerTest` y 1 de `PartitionedFileItemReaderTest`, todas sin fallos.
- Se añadió `engine-core-job/src/test/java/com/xanxs/engine_core_job/api/controller/CoreJobControllerTest.java` para API, estado y errores.
- Se corrigió el JSON mal escapado en el test y se migró de `@MockBean` deprecado a `@MockitoBean`.
- Comando enfocado: `mvnw.cmd -Dtest=FilePartitionerTest,PartitionedFileItemReaderTest,CoreJobControllerTest test` → **8 tests, 0 failures, 0 errors**.

**Límite pendiente**

- Los reportes de `ConfigApiApplicationTests.contextLoads` y `EngineCoreApplicationTests.contextLoads` fallan porque PostgreSQL en `localhost:5432` rechaza la conexión. El reporte previo de `EngineCoreJobApplicationTests` tenía la misma condición. Estos fallos ambientales no equivalen a que las pruebas unitarias enfocadas hayan fallado.

**Para cerrar**

- [x] Corregir el literal inválido en `CoreJobControllerTest.java`.
- [x] Ejecutar el test de controller y los tests enfocados de reader/partitioner.
- [ ] Ejecutar la suite completa de cada API cuando PostgreSQL esté disponible; `config-api` y `engine-core-api` se intentaron, y sus `contextLoads` fallan por `Connection to localhost:5432 refused`.
- [ ] Añadir cobertura de errores de request, status 404 y respuesta de lanzamiento en el contrato real.

### 4. Conectar el Job API con el core — PARCIAL

**Implementado / evidencia**

- `engine-core-api/src/main/java/com/xanxs/engine_core/client/BatchEngineCoreClient.java` contiene el cliente Feign.
- `engine-core-api/src/main/java/com/xanxs/engine_core/service/impl/JobExecutionServiceImpl.java` invoca el cliente y refleja el estado de ejecución.
- `engine-core-api/src/main/resources/application.yaml` configura la URL de Core.

**Para cerrar**

- [ ] Verificar que la URL efectiva del contenedor apunta al servicio correcto.
- [ ] Ejecutar solicitud de lanzamiento desde Job API hacia Core y comprobar el ID devuelto.
- [ ] Consultar estado posterior y confirmar propagación de fallos/timeouts sin dejar estado inconsistente.

### 5. Corregir partición y rangos — IMPLEMENTADA; validación unitaria completada

**Implementado / evidencia**

- `engine-core-job/src/main/java/com/xanxs/engine_core_job/reader/FilePartitioner.java` calcula rangos físicos y los agrega al contexto de ejecución.
- `engine-core-job/src/main/java/com/xanxs/engine_core_job/reader/PartitionedFileItemReader.java` consume los rangos.
- `engine-core-job/src/main/java/com/xanxs/engine_core_job/reader/FileLine.java` mantiene el número físico de línea.
- `engine-core-job/src/main/java/com/xanxs/engine_core_job/reader/RangedFlatFileItemReader.java` gestiona el progreso del reader.
- La ejecución conjunta más reciente pasó 4 pruebas entre particionador y reader, además de las 4 pruebas del controlador (8 en total, cero fallos/errores).

**Para cerrar**

- [ ] Ejecutar un job particionado con varios workers y archivo real.
- [ ] Verificar límites de rango, líneas vacías, numeración física, archivos vacíos/pequeños y no duplicación/pérdida de registros.
- [ ] Probar restart/reanudación de Spring Batch; las pruebas unitarias no demuestran por sí mismas un reinicio real.

### 6. Completar PostgreSQL y MongoDB — COMPARCIAL

**Implementado / evidencia**

- `engine-core-job/src/main/resources/application.yaml` y `docker-compose.yml` contienen configuración de servicios/destinos.
- `engine-core-job/src/main/java/com/xanxs/engine_core_job/writer/impl/DynamicJdbcWriter.java` implementa escritura JDBC.
- `engine-core-job/src/main/java/com/xanxs/engine_core_job/writer/impl/DynamicMongoWriter.java` implementa escritura MongoDB.
- `docker/postgres/init/001-demo-tables.sql` crea tablas de muestra; `Readme.md` describe sus datos y ejemplos.

**Validación registrada**

- No consta prueba de conexión ni escritura efectiva en PostgreSQL o MongoDB.

**Para cerrar**

- [ ] Verificar configuración/credenciales desde cada contenedor sin exponer secretos en logs o documentación.
- [ ] Probar escritura PostgreSQL y confirmar filas/columnas destino y transacción.
- [ ] Probar escritura MongoDB y confirmar documentos/colección destino.
- [ ] Probar mappings inexistentes, nombres inválidos, valores nulos y error parcial.
- [ ] Confirmar que errores de cada writer respetan `onError` configurado.

### 7. Probar una ejecución completa — BLOQUEADO

**Estado conocido**

- `Readme.md` describe ejecuciones de ejemplo DELIMITED y FIXED.
- La prueba de contexto de `engine-core-job` falló previamente por PostgreSQL inaccesible. En esta sesión se confirmó que Docker no está en PATH (`DOCKER_NOT_FOUND`).
- El test de contexto de `config-api` se intentó en esta sesión y no pudo conectar a `localhost:5432` (`Connection refused`).
- El test de contexto de `engine-core-api` también se intentó y falló por la misma conexión rechazada; evidencia: `engine-core-api/target/surefire-reports/com.xanxs.engine_core.EngineCoreApplicationTests.txt`.
- La búsqueda local no encontró servicios Windows PostgreSQL/MongoDB, y no se encontró un runtime alternativo de contenedores ni una distribución WSL.
- No existe evidencia recuperada de una ejecución completa con persistencia, estado y errores comprobados.

**Para cerrar**

- [ ] Con servicios disponibles, ejecutar DELIMITED → PostgreSQL y verificar filas, estado y contadores.
- [ ] Ejecutar FIXED → PostgreSQL y verificar extracción/mappings.
- [ ] Ejecutar al menos un flujo hacia MongoDB.
- [ ] Inyectar un caso de error y verificar ambos modos configurables (`CONTINUE` y `FAIL`) en lectura/procesamiento/escritura.
- [ ] Guardar los comandos, logs relevantes y resultados esperados/obtenidos sin incluir credenciales.

### 8. Completar las pantallas Angular necesarias — PARCIAL; build/tests actuales pasan

**Implementado / evidencia**

- La UI incluye rutas y pantallas para plantillas, campos, destinos/mappings, ejecuciones e historial.
- Se añadieron UI/servicios de transformaciones y mappings, selección de destinos PostgreSQL/MongoDB, interceptor HTTP y polling de ejecuciones activas.
- `spring-batch-ui/src/app/features/jobs/pages/job-execution/job-execution.component.ts` contiene lógica de lanzamiento y refresco periódico.

**Validación anterior**

- En esta actualización `npm run build` finalizó correctamente: chunk inicial 876.55 kB frente a presupuesto de 500 kB (warning de 376.56 kB).
- `npm test -- --watch=false --browsers=ChromeHeadless` pasó: 3/3 tests.
- El reporte previo de `npm ci` registró 73 vulnerabilidades; no se ejecutó `npm audit fix`.
- No se validaron interacciones manuales en navegador contra las APIs.

**Para cerrar**

- [x] Repetir `npm run build` y `npm test -- --watch=false --browsers=ChromeHeadless` en el estado actual.
- [ ] Probar desde navegador CRUD de plantilla/campos, transformaciones, destino/mappings, lanzamiento, polling e historial.
- [ ] Comprobar mensajes de error, validaciones de formulario y estados terminales.
- [ ] Revisar el warning de tamaño y priorizar análisis de las vulnerabilidades reportadas sin aplicar fixes automáticos indiscriminados.

### 9. Ejecutar demostración end-to-end — PENDIENTE

**Estado conocido**

- Hay datos de muestra, tablas demo e instrucciones en README.
- No hay evidencia recuperada de demostración end-to-end ejecutada.

**Criterio de cierre**

- [ ] Stack levantado mediante Docker Compose.
- [ ] Configuración de plantilla, campos, transformaciones y destino realizada desde Angular.
- [ ] Ejecución iniciada desde Angular y trazable a través de Job API/Core.
- [ ] Datos verificados en PostgreSQL y MongoDB según los flujos demostrados.
- [ ] Estado final, contadores y errores visibles/consistentes.
- [ ] Demostrar por lo menos un archivo DELIMITED y uno FIXED, incluyendo el comportamiento `onError` acordado.
- [ ] Registrar evidencias reproducibles en README o en el cierre de este documento.

## Contexto de trabajo que se debe preservar

- Rama actual verificada: `feature/springbatch-mvp`.
- Changelist activa: `SpringBatch MVP`; existe además changelist `Changes` con `.idea/compiler.xml`.
- El estado Git contiene cambios pendientes de este trabajo; al momento de la revisión había 54 entradas reportadas (9 staged, 36 unstaged y 9 untracked). No asumir que todos los cambios pertenecen a la tarea actual.
- `.idea/compiler.xml` y artefactos `.codebase-memory/*` deben preservarse; estaban presentes como cambios/archivos locales no confirmados.
- No consta commit ni push.
- `AUDIT_PROGRESS.md` contiene antecedentes, hallazgos de auditoría y riesgos. Consultarlo junto con este archivo al reanudar; sus estados son históricos cuando no se han vuelto a validar.

## Registro para próximas sesiones

Al retomar:

1. Leer primero `TAREAS_MVP.md` y `AUDIT_PROGRESS.md`.
2. Verificar rama, changelist y Git status; no sobrescribir ni revertir trabajo preexistente.
3. Actualizar estados solo tras ejecutar o comprobar la evidencia correspondiente.
4. Anotar fecha, comando/prueba, resultado y archivos afectados en esta sección.
5. Mantener el orden de la secuencia original; si una tarea queda bloqueada, dejar documentado el bloqueo y avanzar solo en tareas independientes.

| Fecha | Tarea | Verificación realizada | Resultado / evidencia |
|---|---|---|---|
| 2026-12-18 | Revisión del progreso y creación de este seguimiento | Lectura de `AUDIT_PROGRESS.md`, estado Git/changelists y revisión de fuentes/reportes señalados | Secuencia clasificada; se confirmó el literal inválido de `CoreJobControllerTest.java:57`. No se ejecutaron builds, Docker ni demostración E2E en esta actualización. |
| 2026-12-18 | Pruebas esenciales y validaciones locales | Maven enfocado en controller/reader/partitioner; build y test Angular; `Get-Command docker` | Corregido `CoreJobControllerTest.java`; 8/8 tests Java pasan; Angular build pasa con warning de bundle y tests 3/3; Docker no está en PATH, por lo que Docker/Compose y E2E siguen bloqueados. `config-api` y `engine-core-api` también compilan/empaquetan con `-DskipTests`. |
| 2026-12-18 | Suite de contexto `config-api` | `config-api/mvnw.cmd test` | **No pasa por dependencia externa**: `ConfigApiApplicationTests.contextLoads` no puede conectar a PostgreSQL en `localhost:5432`; confirmado en `config-api/target/surefire-reports/com.xanxs.config_api.ConfigApiApplicationTests.txt`. |
| 2026-12-18 | Suite de contexto `engine-core-api` | `engine-core-api/mvnw.cmd -q test` | **No pasa por dependencia externa**: `EngineCoreApplicationTests.contextLoads` tampoco puede conectar a PostgreSQL en `localhost:5432`; confirmado en su reporte Surefire. |
| 2026-12-18 | Docker, stack completo y pruebas de contexto | `docker compose ps`, build/arranque y suites Maven | Docker Desktop 29.9.2/Compose v5.6.1 operativos; seis contenedores arriba. PostgreSQL/MongoDB `healthy`; 8081/8082/8083/4200 responden 200. Suites completas pasan: config-api 1/1, engine-core-api 1/1, engine-core-job 9/9. Se construyó `.dockerignore` Angular y se corrigió el healthcheck PostgreSQL. |
| 2026-12-18 | Integración real DELIMITED/Job API/Core/PostgreSQL | Configuración y ejecución por REST, refresh de estado y consultas SQL | Plantilla id=1, destino/mappings y ejecución id=2 creados. Job API recibió `202` con Core ID `cb4a4510-9726-44d7-9c4e-67b93077d007`; refresh terminó `COMPLETED`, total=4, éxito=3, error=1. PostgreSQL recibió la fila válida id=1001, name=Ana, age=25. Se detectó que faltaban las tablas `BATCH_*`; se añadió inicialización en `BatchConfig.java` y se reconstruyó el Core. |
| 2026-12-18 | Corrección de partición y contadores DELIMITED | Pruebas unitarias, reconstrucción Docker y ejecución real | Corregido reinicio fuera de rango y cálculo que incluía el master. Suite enfocada 12/12 y suite completa 13/13. Ejecución id=3 terminó `COMPLETED`: 2 totales, 1 éxito, 1 error. PostgreSQL confirmó una fila válida y la segunda ejecución del mismo archivo no alteró los contadores. |
| 2026-12-18 | Pack FIXED + PostgreSQL + MongoDB | Plantilla 2 y ejecución 4 por REST; consultas SQL y mongosh | Suite completa final 14/14. Ejecución 4 `COMPLETED`: 2 totales, 2 éxitos, 0 errores. PostgreSQL recibió `0001 Ana 25` y `0002 Luis 30` en `demo_fixed`; MongoDB recibió dos documentos en `fixed_demo`. |
| 2026-12-18 | Prueba onError STOP/CONTINUE | Plantilla 3, ejecución 5 y PostgreSQL | `CONTINUE` ya mostró 1 error registrado y ejecución COMPLETED en la prueba DELIMITED anterior. `STOP` quedó probado: ejecución 5 FAILED con mensaje fatal en línea 2 por edad TREINTA. Gap detectado: STOP no crea fila detallada en `bte_core_error`, solo `error_message` en Core. La API usa enum `STOP/CONTINUE`; no existe `FAIL`. |
