# Control de Presencia

Sistema de control de presencia para registrar entradas y salidas de empleados, definir y asignar horarios laborales y calcular indicadores diarios de asistencia. Está formado por un backend HTTP y tres aplicaciones de escritorio independientes: **Registro**, **Consulta** y **Administración**.

La rama evaluable es `main`.

## 1. Objetivo

- Registrar fichajes de entrada y salida con la marca temporal del servidor y conservar el histórico.
- Representar los horarios reales de una empresa: continuos, partidos, por turnos (incluidos los nocturnos) y guardias.
- Asignar horarios a empleados por periodos sin solapamientos.
- Calcular, para un empleado y un día, los minutos previstos, trabajados, de retraso, el balance, el estado y las incidencias.
- Tratar los festivos como excepción a cualquier horario (idea propia, sección 10).

## 2. Requisitos y dependencias

| Herramienta | Versión |
|---|---|
| JDK | 27 (`maven.compiler.release` = 27) |
| Maven | 3.9 o superior |
| Docker y Docker Compose | Opcional, para el backend |
| Escritorio gráfico | Necesario para las aplicaciones Swing |

Bibliotecas: Javalin 7 (servidor HTTP), Jackson (JSON), Swing y `java.net.http.HttpClient` (escritorios), JUnit 5 y AssertJ (pruebas).

## 3. Compilar y ejecutar

```bash
mvn clean verify
```

Compila los seis módulos, ejecuta todas las pruebas y genera los JAR.

### Backend con Docker Compose

```bash
docker compose up -d --build
curl http://localhost:7070/api/v1/health        # {"status":"UP"}, directo al backend
curl -i http://localhost:8080/api/v1/health     # el mismo servicio a través de NGINX (cabecera X-Api-Version: v1)
docker compose down                              # conserva el volumen de datos
```

Compose levanta dos contenedores: `backend` y `gateway` (NGINX). Publica `127.0.0.1:7070` (backend) y `127.0.0.1:8080` (gateway), y guarda los datos en el volumen `presence-data` (`DATA_DIR=/data/events`). `docker compose down -v` borra el volumen y, con él, los datos.

### Backend sin Docker

```bash
mvn -pl backend -am -DskipTests package org.apache.maven.plugins:maven-dependency-plugin:3.6.1:copy-dependencies -DincludeScope=runtime
java -cp "backend/target/control-presencia-backend.jar;backend/target/dependency/*" software.ulpgc.register.infrastructure.configuration.ServerMain
```

En Linux o macOS el separador del classpath es `:`. Variables de entorno: `PORT` (por defecto `7070`) y `DATA_DIR` (por defecto `data/events`).

### Aplicaciones de escritorio

```bash
java -jar frontend-register/target/control-presencia-frontend-register.jar
java -jar frontend-query/target/control-presencia-frontend-query.jar
java -jar frontend-admin/target/control-presencia-frontend-admin.jar
```

Las tres se conectan a `http://localhost:7070`. Otra dirección se indica como argumento o con `API_BASE_URL` (el argumento tiene prioridad). El JAR de registro necesita su carpeta `lib/` al lado.

### Datos iniciales

El backend arranca vacío. El recorrido mínimo es: en **Administración** crear un empleado, un horario y una asignación; en **Registro** fichar una entrada y una salida («Ver estado actual» dice si el empleado está dentro o fuera y desde cuándo); en **Consulta** buscar el empleado y la fecha.

## 4. Arquitectura del sistema

La documentación completa de la arquitectura, con el diagrama de sistema, los módulos hexagonales, la Abstract Factory de la persistencia y el modelo UML con cardinalidades, está en [`docs/arquitectura.pdf`](docs/arquitectura.pdf).

```text
 ┌───────────────────┐  ┌───────────────────┐  ┌───────────────────┐
 │ frontend-register │  │  frontend-query   │  │  frontend-admin   │   Swing + HttpClient.sendAsync
 └─────────┬─────────┘  └─────────┬─────────┘  └─────────┬─────────┘
           └──────────── HTTP / JSON (puerto 7070) ───────┘
                                  │
                    ┌─────────────▼─────────────┐
                    │  backend (Javalin)        │   adaptadores de entrada y salida
                    │  ┌─────────────────────┐  │
                    │  │ application         │  │   puertos y casos de uso
                    │  │  ┌───────────────┐  │  │
                    │  │  │ domain        │  │  │   modelo y reglas
                    │  │  └───────────────┘  │  │
                    │  └─────────────────────┘  │
                    └─────────────┬─────────────┘
                                  ▼
                 data/events: *.log (fichajes) y *.jsonl (administración)
```

### API gateway y versionado con NGINX

`infra/nginx.conf` hace de puerta de entrada: todo lo que llega a `/api/v1/` se reenvía al `upstream presence_api_v1` (el contenedor `backend`) y cualquier otra ruta devuelve 404. Los escritorios pueden usar el gateway pasando `http://localhost:8080` como argumento.

El número de versión va en la ruta para que puedan convivir dos versiones de la API. Si mañana hubiera una v2 incompatible, se desplegaría como otro contenedor y bastaría con añadir en NGINX otro `upstream` y otra `location /api/v2/`. Los clientes antiguos seguirían en `/api/v1/` sin que el servicio nuevo tenga que mantener la compatibilidad hacia atrás. Con varias réplicas de una versión, el mismo `upstream` reparte la carga entre ellas.

Cada escritorio es un proceso independiente que solo conoce el contrato HTTP. Ninguno depende del código del backend. Cada uno tiene su propia mini arquitectura hexagonal: `model`, `port` (el gateway), `application` (controlador), `adapter/swing` y `adapter/http`, con un `Main` que hace de raíz de composición. Las vistas Swing no heredan de `JPanel`: guardan su panel y lo entregan con `component()` (composición sobre herencia). Solo las excepciones heredan de `RuntimeException`, porque Java lo exige.

## 5. Arquitectura del backend

Arquitectura hexagonal en módulos Maven. Las dependencias apuntan siempre hacia dentro y el compilador lo garantiza: `domain` no depende de nadie, `application` solo de `domain` y `backend` de ambos.

| Módulo | Paquete | Contenido |
|---|---|---|
| `domain` | `domain.model` | `Employee`, `TrackingEvent`, `StoredTrackingEvent`, `TrackingType`, `Place` |
| | `domain.model.schedule` | `Schedule` (interfaz), `ContinuousSchedule`, `SplitSchedule`, `ShiftSchedule`, `DutySchedule`, `DutyMode`, `RotatingSchedule`, `TimeSlot`, `ScheduleAssignment`, `HolidayAwareSchedule` |
| | `domain.model.attendance` | `AttendanceSummary`, `AttendanceStatus`, `AttendanceIncident` |
| | `domain.model.calendar` | `Holiday` |
| | `domain.model.audit` | `ChangeRecord`, `ChangeSubject`, `ChangeType` |
| | `domain.rule` | `PunchSequence` (orden de fichajes), `WorkDay` (jornada trabajada), `WorkPeriod` |
| `application` | `application.port.in` | Un puerto por operación: `RegisterPunchCommand`, `DailyAttendanceQuery`, `RegisterHolidayCommand`, `RenameEmployeeCommand`, `EndAssignmentCommand`, `ChangeHistoryQuery`… |
| | `application.port.out` | `EventStore`, `EmployeeRepository`, `ScheduleRepository`, `ScheduleAssignmentRepository`, `HolidayRepository`, `ChangeLog` y `Repositories`, la fábrica abstracta que los agrupa |
| | `application.usecase` | `RegisterTrackingEvent`, `GetDailyAttendance`, `CalculateDailyAttendance`, `ResolveDailySchedule`, `AssignScheduleToEmployee`, `RegisterHoliday`, `RenameEmployee`, `EndAssignment`, `ListChanges`… |
| | `application.usecase.audit` | `ChangeRecorder` y los decoradores `Audited*` que apuntan cada alta o cambio en el historial |
| `backend` | `infrastructure.adapter.in.http` | `ApiServer`, la interfaz `RouteGroup` y un grupo de rutas por tema (`PunchHandlers`, `AdministrationHandlers`, `ModificationHandlers`, `HolidayHandlers`, `AttendanceHandlers`), `HttpErrors`, DTO y `ScheduleMapper` |
| | `infrastructure.adapter.out.persistence` | `FileEventStore`, `JsonlFile`, `ScheduleJsonCodec`, `File*Repository`, `FileChangeLog` |
| | `infrastructure.configuration` | `ServerMain`: raíz de composición, único lugar con `new` de adaptadores; `FileRepositories` es la familia de repositorios de fichero |

Decisiones principales:

- **Inyección por constructor.** `ServerMain.createServer` crea los repositorios, los inyecta en los casos de uso y estos en los manejadores HTTP. El núcleo solo ve interfaces.
- **Abstract Factory para la persistencia.** `Repositories` es una interfaz con un método de creación por repositorio (`events()`, `employees()`, `schedules()`…). `FileRepositories` implementa la familia en ficheros y `ServerMain.createServer(Repositories)` solo conoce la interfaz. Cambiar de persistencia es pasar otra familia: `ServerMainRepositoriesTest` levanta el servidor con `InMemoryRepositories` sin tocar casos de uso ni rutas.
- **Núcleo confiado.** Las reglas del dominio lanzan `IllegalArgumentException` o `IllegalStateException` y `HttpErrors` las traduce a 400 y 409 en un único sitio.
- **Inmutabilidad.** El modelo son `record`. Los fichajes se añaden y nunca se sobrescriben, así se conserva la trazabilidad.
- **Enumerados en vez de booleanos.** `TrackingType` (`IN`/`OUT`), `DutyMode` (`ON_SITE`/`ON_CALL`), `AttendanceStatus`.
- **Historial con Decorator.** `AuditedRenameEmployee`, `AuditedAssignSchedule`… implementan el mismo puerto de entrada que el caso de uso, lo envuelven y, si termina bien, apuntan un `ChangeRecord` en el `ChangeLog`. Los casos de uso originales y sus pruebas no cambian.
- **Rutas por grupos.** Cada manejador implementa `RouteGroup.addTo(routes)` y `ApiServer.create` recibe la lista, así añadir rutas no alarga ningún método.
- **Asincronía en los escritorios.** `HttpClient.sendAsync` devuelve `CompletableFuture`. El resultado vuelve a Swing con `SwingUtilities.invokeLater`, sin `join()`, y la ventana nunca se bloquea.

## 6. Modelo de datos y persistencia

| Fichero | Formato | Contenido |
|---|---|---|
| `AAAAMMDD.log` | TSV, una línea por fichaje, un fichero por día UTC | `employeeId`, `placeId`, `IN`/`OUT`, instante |
| `employees.jsonl` | JSON Lines | Empleados |
| `schedules.jsonl` | JSON Lines | Horarios, con campo `type` para saber qué tipo concreto de horario reconstruir |
| `assignments.jsonl` | JSON Lines | Empleado, horario, `validFrom`, `validThrough` |
| `holidays.jsonl` | JSON Lines | Fecha y nombre del festivo |
| `changes.jsonl` | JSON Lines | Historial de cambios: instante, qué se tocó, tipo (`CREATED`/`UPDATED`) y detalle |

La serialización está en tres sitios, uno por frontera:

- `JsonlFile` lee y añade líneas JSON.
- `ScheduleJsonCodec` convierte cada tipo de horario a JSON y de vuelta.
- En HTTP lo hacen los DTO (`ScheduleDto`, `EmployeeDto`…) junto con `ScheduleMapper`.

El dominio no sabe nada de JSON. Todos los ficheros son de solo adición: un fichaje nunca se edita. Cuando se cambia un empleado o se acorta una asignación se añade una línea nueva y al leer gana la última versión (en asignaciones, la última con el mismo `validFrom`), así que la versión anterior sigue en el fichero. Los datos sobreviven a reinicios del backend y del contenedor.

## 7. Tipos de horario

Todos implementan `Schedule`, con `slotsOn(LocalDate)` (jornada que se exige); las guardias añaden `availabilityOn(LocalDate)` (cuándo debe estar disponible). Las clases de cálculo no saben qué tipo concreto tienen delante.

| Tipo | Clase | Ejemplo | Previstos |
|---|---|---|---|
| Continuo | `ContinuousSchedule` | Oficina, L-V 08:00-16:00 | 480 min |
| Partido | `SplitSchedule` | Restaurante, 10:00-14:00 y 18:00-22:00 | 480 min |
| Por turnos | `ShiftSchedule` | Hospital, lunes 22:00-06:00 | 480 min, atribuidos al lunes |
| Turnos rotatorios | `RotatingSchedule` | Enfermería: semana 1 de mañana (06:00-14:00), semana 2 de noche (22:00-06:00), semana 3 libre, y vuelta a empezar | 480 min los días con turno |
| Guardia presencial | `DutySchedule` + `ON_SITE` | Urgencias, sábado 08:00-20:00 | 720 min |
| Guardia localizada | `DutySchedule` + `ON_CALL` | Mantenimiento, domingo 00:00-23:59 | 0 min (solo disponibilidad) |

`RotatingSchedule` guarda el lunes en que empieza el ciclo y una lista de semanas; para cada fecha calcula cuántas semanas han pasado y usa la que toca (`weekOf`). En **Administración** se elige «Turnos rotatorios», se indica el inicio del ciclo y en cada día se separan las semanas con `/`: `06:00-14:00 / 22:00-06:00 /` (el hueco final es la semana libre).

Un turno que cruza la medianoche (`22:00-06:00`) termina al día siguiente: `TimeSlot.endOn(date)` lo resuelve, y el fichaje de salida del martes se empareja con la entrada del lunes.

![Horario continuo de oficina](docs/capturas/03a-horario-oficina.png)
![Horario partido de restaurante](docs/capturas/03b-horario-restaurante.png)
![Turno nocturno de hospital](docs/capturas/03c-horario-hospital.png)
![Guardia localizada](docs/capturas/03d-guardia-localizada.png)

### Asignaciones

`ScheduleAssignment` une empleado, horario y periodo inclusivo. `AssignScheduleToEmployee` comprueba que existan el empleado y el horario, y rechaza con 409 un periodo que se solape con otro del mismo empleado.

### Modificaciones e historial

En **Administración**, la pestaña Empleados tiene **Cambiar nombre** y la de Asignaciones **Acortar asignación** (se indica el «Desde» de la asignación y el nuevo «Hasta», que debe caer dentro del periodo actual). La pestaña **Historial** muestra cada alta y cada cambio con su instante. Acortar nunca puede crear un solape, por eso es la única modificación de periodo permitida.

![Asignación de horario](docs/capturas/04-asignacion.png)
![Asignación solapada rechazada](docs/capturas/05-asignacion-solapada.png)

## 8. Cálculo de asistencia

`GetDailyAttendance` busca la asignación vigente con `ResolveDailySchedule` (envuelta con los festivos) y delega en `CalculateDailyAttendance`. Este reúne los fichajes del día y del siguiente (donde cae la salida de un turno nocturno), construye un `WorkDay` y compara:

| Estado | Cuándo |
|---|---|
| `PRESENT` | Había jornada prevista y hay trabajo registrado |
| `ABSENT` | Había jornada prevista y no hay fichajes |
| `OFF` | No había jornada prevista ni fichajes (día libre o festivo) |
| `UNSCHEDULED` | Hay trabajo en un día sin jornada prevista |
| `INCOMPLETE` | Queda una entrada sin salida |

Incidencias: `LATE_ARRIVAL` (entrada después del inicio del tramo), `EARLY_DEPARTURE` (salida antes del final del tramo), `ABSENCE`, `INCOMPLETE_PUNCHES`, `UNSCHEDULED_WORK`. `WorkDay.lateMinutes` y `WorkDay.earlyMinutes` miden cada tramo por separado, así un horario partido detecta una salida temprana a mediodía.

Ejemplo verificado: jornada de 08:00 a 16:00, entrada 08:10 y salida 15:55. El resultado es 480 previstos, 465 trabajados, 10 de retraso, 5 de salida anticipada, balance −15, `PRESENT` con `LATE_ARRIVAL` y `EARLY_DEPARTURE`.

## 9. Contrato HTTP

Base: `http://localhost:7070/api/v1`. Todo en JSON y todas las horas en UTC.

| Método | Ruta | Respuesta correcta |
|---|---|---|
| GET | `/health` | 200 `{"status":"UP"}` |
| POST | `/punches` | 201, fichaje con `timestamp` del servidor |
| GET | `/punches?employeeId=E&date=AAAA-MM-DD` | 200, lista ordenada |
| GET | `/punches?employeeId=E&from=AAAA-MM-DD&to=AAAA-MM-DD` | 200, periodo inclusivo |
| GET | `/attendance?employeeId=E&date=AAAA-MM-DD` | 200, indicadores del día |
| POST | `/employees` | 201 |
| GET | `/employees/{id}` | 200 |
| GET | `/employees/{id}/assignments` | 200 |
| POST | `/schedules` | 201 |
| GET | `/schedules/{id}` | 200 |
| POST | `/assignments` | 201 |
| POST | `/holidays` | 201 |
| GET | `/holidays` | 200, ordenados por fecha |
| PUT | `/employees/{id}` con `{"name":"..."}` | 200, empleado con el nombre nuevo |
| PATCH | `/employees/{id}/assignments/{validFrom}` con `{"validThrough":"AAAA-MM-DD"}` | 200, asignación acortada |
| GET | `/changes` o `/changes?subjectId=E` | 200, historial de cambios en orden |

### Ejemplos de petición

```json
POST /punches
{"employeeId":"E1","employeeName":"Ana","placeId":"OF1","placeName":"Oficina","type":"IN"}

POST /employees
{"id":"E1","name":"Ana"}

POST /schedules
{"type":"CONTINUOUS","id":"OF","name":"Oficina","slot":{"start":"08:00","end":"16:00"},
 "workingDays":["MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY"]}

{"type":"SPLIT","id":"RE","name":"Restaurante","slots":[{"start":"10:00","end":"14:00"},{"start":"18:00","end":"22:00"}],
 "workingDays":["MONDAY","TUESDAY","WEDNESDAY"]}

{"type":"SHIFT","id":"HO","name":"Hospital","weeklySlots":{"MONDAY":{"start":"22:00","end":"06:00"}}}

{"type":"DUTY","id":"GU","name":"Mantenimiento","mode":"ON_CALL","weeklySlots":{"SUNDAY":{"start":"00:00","end":"23:59"}}}

{"type":"ROTATING","id":"ROT","name":"Enfermería","cycleStart":"2026-11-02",
 "weeks":[{"MONDAY":{"start":"06:00","end":"14:00"}},{"MONDAY":{"start":"22:00","end":"06:00"}},{}]}

POST /assignments
{"employeeId":"E1","scheduleId":"OF","validFrom":"2026-11-16","validThrough":"2026-11-30"}

POST /holidays
{"date":"2026-12-08","name":"Inmaculada Concepción"}
```

Respuesta de asistencia:

```json
{"employeeId":"E1","date":"2026-11-20","expectedMinutes":480,"workedMinutes":465,"lateMinutes":10,
 "earlyMinutes":5,"balanceMinutes":-15,"status":"PRESENT","incidents":["LATE_ARRIVAL","EARLY_DEPARTURE"]}
```

### Errores

Todos los errores tienen la forma `{"error":"CÓDIGO","message":"..."}` y se traducen en `HttpErrors`:

| HTTP | `error` | Causa | Ejemplo de `message` |
|---|---|---|---|
| 400 | `BAD_REQUEST` | Datos inválidos o referencia inexistente | `Employee does not exist` |
| 400 | `INVALID_DATE` | Fecha con formato incorrecto | |
| 404 | `NOT_FOUND` | Recurso inexistente | |
| 409 | `CONFLICT` | Regla de negocio incumplida | `Employee is already checked in`, `Schedule assignments overlap`, `Holiday already exists`, `New end must fall within the current assignment` |

## 10. Idea propia: calendario de festivos

**Problema.** Un empleado con horario de lunes a viernes aparecía `ABSENT` el 8 de diciembre aunque fuera festivo, y habría que duplicar cada horario para cada año.

**Solución.** Los festivos se registran una vez (`POST /holidays` o la pestaña **Festivos**) y se aplican a todos los horarios sin tocarlos. `HolidayAwareSchedule` es un **Decorator**: implementa `Schedule`, envuelve el horario real y devuelve jornada vacía en las fechas festivas. `ResolveDailySchedule` envuelve el horario asignado y el cálculo de asistencia no cambia.

**Resultado.** En festivo y sin fichajes el estado es `OFF` (Día libre). Si alguien trabaja ese día, el estado es `UNSCHEDULED` con la incidencia `UNSCHEDULED_WORK`, de modo que el trabajo queda registrado. Un festivo con la misma fecha que otro se rechaza con 409.

Además, un turno nocturno cuenta entero en el día de la entrada, y la tabla de fichajes muestra cada evento en su fecha UTC real.

![Registro de festivo](docs/capturas/06-festivo.png)
![Consulta de un día festivo](docs/capturas/09-consulta-festivo.png)

## 11. Capturas

**Registro:**

![Entrada](docs/capturas/01-registro-entrada.png)
![Estado actual](docs/capturas/01b-registro-estado-actual.png)
![Salida](docs/capturas/02-registro-salida.png)

**Consulta:**

![Consulta diaria](docs/capturas/07-consulta-diaria.png)
![Consulta por periodo](docs/capturas/08-consulta-periodo.png)

**Definición de horarios:** ver las secciones 7 y 10.

## 12. Verificación

`mvn clean verify` ejecuta 225 pruebas con JUnit 5 y AssertJ; GitHub Actions las repite en cada push (`.github/workflows/verify.yml`):

- **Dominio:** tipos de horario, turnos nocturnos, guardias, festivos (`HolidayAwareScheduleTest`), secuencia de fichajes (`PunchSequenceTest`) y jornada trabajada (`WorkDayTest`).
- **Casos de uso:** con dobles en memoria de los puertos de salida (`GetDailyAttendanceTest`, `RegisterTrackingEventTest`…).
- **Persistencia:** escritura y relectura con instancias nuevas de cada repositorio, incluida la última versión tras una modificación (`FileModificationsTest`).
- **HTTP de extremo a extremo:** se levanta Javalin sobre un directorio temporal (`PunchIntegrationTest`, `AdministrationIntegrationTest`, `AttendanceHttpIntegrationTest`) y sobre repositorios en memoria (`ServerMainRepositoriesTest`).
- **Escritorios:** controladores con gateways falsos, y paneles Swing comprobados en el hilo de eventos (`AdminPanelTest`).

Comprobación manual: con Docker Compose se registró un empleado, un horario y una asignación, se ficharon una entrada y una salida, se reinició el contenedor y los datos seguían disponibles en Consulta. Las capturas de `docs/capturas` proceden de los escritorios conectados a un backend real.

## 13. Límites conocidos

- No hay autenticación: el empleado escribe su código.
- Todas las horas son UTC. No se contemplan zonas horarias por centro ni el cambio de hora.
- Se puede cambiar el nombre de un empleado y acortar una asignación, y todo queda en el historial. No se borran registros ni se cambian horarios ya creados: para eso se crea uno nuevo y se asigna.
- Los ficheros no ofrecen transacciones entre repositorios ni control de concurrencia entre varios backend sobre los mismos datos.
- Si la red falla durante un fichaje, el cliente no reenvía automáticamente. Antes de repetir hay que consultar el historial.
- No hay permisos ni ausencias justificadas.
