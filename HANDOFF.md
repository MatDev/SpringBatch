# Project handoff

- format: cross-agent-handoff/1
- task_status: partial
- handoff: ready
- writer: none
- updated_at: 2026-12-18T15:53:16-03:00
- language: es

## Project
Identity: SpringBatch, aplicación Spring Batch distribuida para configurar y ejecutar archivos DELIMITED/FIXED con Angular, PostgreSQL y MongoDB.
Map: `Readme.md` (uso/stack), `TAREAS_MVP.md` (secuencia y pendientes, requiere reconciliación), `AUDIT_PROGRESS.md` (evidencia técnica), `docker-compose.yml`; servicios en `config-api/`, `engine-core-api/`, `engine-core-job/`; UI en `spring-batch-ui/`.

## Task
Goal and authorized scope: mantener continuidad factual del MVP sin perder cambios locales ni volver a ejecutar trabajos o resetear datos sin necesidad.
Acceptance criteria: leer este checkpoint y verificarlo contra Git/runtime antes de cambios; conservar datos de Docker y los cambios locales no pertenecientes al commit.

## State
Verified:
- Rama `feature/springbatch-mvp`; commit local `289f1e4d0145047953352bfd8d62ed8931b4860a` (`Complete Spring Batch MVP vertical slice`). No se completó el push por falta de autenticación GitHub; la rama remota no aparecía en `ls-remote`.
- Git status posterior al commit: `.idea/compiler.xml` modificado y `.codebase-memory/` sin seguimiento. Son preexistentes y deben preservarse, no incluirse ni limpiarse.
- Se construyeron las cuatro imágenes y `docker compose up -d` dejó los seis servicios activos. PostgreSQL/MongoDB están `healthy`; APIs: 8081/8082/8083; UI: 4200; DB: 5432/27017. La UI en `http://localhost:4200` ya sirve el build actualizado.
- Dashboard verificado en navegador: 3 templates, 9 fields, 3 destinations, 6 jobs; sin errores de consola. Los proxys de UI a ambas APIs responden.
- Angular build pasó (bundle inicial 877.93 kB, warning frente al budget de 500 kB); tests Angular 5/5. Flujo UI previo: job #6 FIXED terminó `COMPLETED`, 1 total/1 OK/0 error; su archivo temporal se eliminó. No se verificó independientemente la persistencia de ese #6 en ambas bases.
- Docker CLI no está en PATH. Para Compose funciona `C:\Users\Matias\AppData\Local\Programs\DockerDesktop\resources\bin\docker.exe`; añadir ese `resources\bin` a `$env:PATH` de la sesión también hace disponible `docker-credential-desktop`. El stack está activo; no hay build ni `ng serve` temporal ejecutándose.

Unfinished / unknown:
- `TAREAS_MVP.md` y algunos pasajes de `AUDIT_PROGRESS.md` contradicen la evidencia reciente: aún dicen que Docker no está disponible y que E2E/UI están pendientes. Reconciliarlos con evidencia; el README raíz también conserva descripciones históricas.
- Verificar por consulta la persistencia del job #6 en PostgreSQL y MongoDB.
- Hacer push cuando GitHub esté autenticado; no repetir cambios a `.idea/compiler.xml` ni `.codebase-memory/`.
- Pendientes técnicos conocidos: prueba real de reinicio Spring Batch y gap `STOP` (mensaje fatal en `bte_core_execution.error_message`, sin fila detallada en `bte_core_error`). Bundle Angular excede presupuesto; npm audit histórico reportó vulnerabilidades, no revalidado aquí.

Decisions: no borrar volúmenes ni ejecutar `docker compose down -v`; el volumen contiene estado de demo. `onError` soporta `STOP`/`CONTINUE`, no `FAIL`. El checkpoint es el estado operativo; las entradas anteriores de docs son evidencia histórica hasta reconciliarlas.
Writers / operations: `docker compose` sigue ejecutándose con seis contenedores; no se detectó otro escritor de archivos. La interacción con la UI puede crear ejecuciones y alterar datos persistidos.

## Evidence
- Build/reinicio: `docker.exe compose up --build -d` (bin de Docker Desktop añadido al PATH de esa sesión); después `docker.exe compose ps`: seis servicios `Up`, DBs healthy.
- Checks: `/actuator/health` en 8081, 8082 y 8083 = `UP`; `/` en 4200 = HTTP 200; `/config-api/api/v1/templates?onlyActive=false` = 3 filas; `/engine-api/api/v1/jobs` = 6 filas.
- Navegador en 4200: dashboard 3/9/3/6, consola sin errores.
- `npm run build`: éxito con warning de budget; `npm test -- --watch=false --browsers=ChromeHeadless`: 5/5.
- Push: `git push -u origin feature/springbatch-mvp` quedó bloqueado (`could not read Username for https://github.com: terminal prompts disabled`). No afirmar que está publicado.

## Next
Reconciliar `TAREAS_MVP.md` y `AUDIT_PROGRESS.md` con el stack y E2E ya verificados, distinguiendo lo confirmado de la persistencia pendiente; esas notas actuales presentan el entorno como apagado aunque el Compose está corriendo.

## Recent outcomes
- 2026-12-18: inicializada continuidad tras reconstruir y levantar el stack; dashboard actualizado visible en 4200. Commit local 289f1e4. Push y verificación independiente de persistencia siguen abiertos.
- 2026-12-18: validado flujo Angular con job FIXED #6 (1/1); archivo temporal eliminado. `.idea/compiler.xml` y `.codebase-memory/` preservados.
