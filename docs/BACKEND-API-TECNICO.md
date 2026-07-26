# CAPV EDU: Documento Tecnico del Backend y API REST

## Indice
1. Introduccion y arquitectura
2. Tecnologias
3. Archivos clave
4. Capas y modulos
5. API REST
6. Seguridad y errores
7. Persistencia y archivos
8. Despliegue del backend en EC2
9. Flujo de una peticion
10. Glosario
11. 50 preguntas tecnicas

## 1. Introduccion y arquitectura
El backend es una aplicacion Java que expone una API REST con Javalin. Una API REST permite que el frontend pida recursos por HTTP; por ejemplo, `GET /api/v1/paquetes` obtiene paquetes y `POST /api/v1/auth/login` autentica.

La arquitectura implementada es por capas:
```text
HTTP -> RouteConfig -> Middleware -> Controller -> Service -> Repository -> MySQL
                                                   -> FileStorage -> disco local o S3
```
Esta separacion permite que una clase tenga una responsabilidad: rutas autorizan, controllers traducen HTTP, services aplican reglas y repositories ejecutan persistencia.

## 2. Tecnologias utilizadas
| Tecnologia | Uso comprobado |
|---|---|
| Java 17 | Compilacion declarada por Maven. |
| Maven | Dependencias, pruebas y JAR ejecutable Shade. |
| Javalin 7.2.2 | Servidor HTTP, rutas y contexto. |
| Jackson 2.22.1 | JSON a/desde DTOs. |
| HikariCP 7.1.0 | Pool de conexiones JDBC. |
| MySQL Connector/J 9.7.0 | Driver JDBC MySQL. |
| java-jwt 4.5.2 | Emision y verificacion JWT HMAC-256. |
| BCrypt 0.10.2 | Hash de contrasenas. |
| AWS SDK S3 | Almacenamiento S3 opcional de comprobantes. |
| JUnit/AssertJ | Pruebas automatizadas. |

Evidencia: `backend/pom.xml`.

## 3. Archivos importantes
| Archivo | Responsabilidad y que pasaria sin el |
|---|---|
| `src/main/java/com/capvedu/App.java` | Punto de entrada: crea configuracion, servicios y Javalin. Sin el no inicia servidor. |
| `config/AppConfig.java` | Lee variables, puertos, prefijo, JWT, DB y almacenamiento. Sin el no hay configuracion central. |
| `config/AppServices.java` | Composition root: construye implementaciones JDBC/en memoria, services y storage. Sin el no se conectan dependencias. |
| `config/RouteConfig.java` | Mapa autoritativo de endpoints y roles. Sin el la API no expone rutas. |
| `config/DatabaseConfig.java` | Crea Hikari datasource si existe `DB_PASSWORD`. |
| `controller/*.java` | Recibe HTTP, DTOs, estado y respuesta. |
| `service/*.java` | Aplica reglas de negocio y coordina repositorios. |
| `repository/*Repository.java` | Contratos de datos; JDBC e InMemory son implementaciones. |
| `dto/*.java` | Records para contratos de entrada/salida. |
| `middleware/AuthMiddleware.java` | Exige Bearer JWT y rol. |
| `security/JwtService.java` | Firma/verifica access y refresh tokens. |
| `exception/ErrorHandler.java` | Convierte excepciones a JSON consistente. |
| `storage/LocalFileStorage.java`, `S3FileStorage.java` | Guarda/abre/elimina comprobantes. |

## 4. Como funciona cada capa
### Configuracion e inicio
`App.main` crea `AppConfig`, llama `AppServices.create`, registra rutas y arranca en el puerto configurado. Agrega shutdown hook para cerrar datasource y cliente S3 si existen.

`EnvironmentLoader` revisa primero variables del sistema y luego dotenv: `ENV_FILE`, `.env` del directorio, home y junto al JAR. `JWT_SECRET` es obligatorio y JWT exige al menos 32 caracteres.

Valores visibles: puerto 8080, base `/api/v1`, entorno local, MySQL local por defecto, pool maximo 10/minimo 2 y recibos maximo 5 MiB. Fuente: `AppConfig.java`.

### Controller, Service, Repository y DTO
- **DTO (Data Transfer Object):** record que define datos enviados/recibidos. Evita usar entidades internas directamente.
- **Controller:** usa `context.bodyAsClass`, llama service y responde `ApiResponse`.
- **Service:** valida reglas y autorizacion de negocio.
- **Repository:** interfaz de acceso a datos. JDBC usa SQL preparado; InMemory permite operar sin datasource.

Ejemplo real de flujo de comprobante:
```text
POST /comprobantes
-> ReceiptController.upload
-> ReceiptService.upload
-> FileValidation + FileStorage.save
-> ReceiptRepository.create
-> ApiResponse
```

### Modulos y participantes
| Modulo | Controller -> Service -> repositorio principal |
|---|---|
| Auth | `AuthController` -> `AuthService` -> `UserRepository`, refresh/reset repositories |
| Usuarios | `StudentController`, `TeacherController`, `UserAdminController` -> servicios respectivos -> user/teacher repositories |
| Academico | `AcademicController` -> `AcademicService` -> `AcademicRepository` |
| Paquetes | `PackageController` -> `PackageService` -> `PackageRepository` |
| Transferencias | `TransferDataController` -> `TransferDataService` -> `TransferDataRepository` |
| Comprobantes | `ReceiptController` -> `ReceiptService` -> receipt/package repositories y storage |
| Disponibilidad | `AvailabilityController` -> `AvailabilityService` -> `AvailabilityRepository` |
| Clases | `ReservationController`, `SessionController` -> `ReservationService` -> reservation/package/grade repositories |
| Calificaciones | `GradeController` -> `GradeService` -> `GradeRepository` |
| Reportes | `ReportController` -> `ReportService` -> `ReportRepository` |
| Portales | Student/Teacher portal controllers -> dashboard/history services |

### Modulos: endpoint, datos y respuesta
| Modulo | Rutas principales | Clases que intervienen | Tablas o almacenamiento | Resultado comprobable |
|---|---|---|---|---|
| Autenticacion | `POST /auth/login`, `/auth/registro`, `/auth/refresh`, `/auth/logout`, `/auth/recuperar` | `AuthController`, `AuthService`, `JwtService`, `PasswordService`, `UserRepository` | `USUARIOS`, `ROLES`, `REFRESH_TOKENS`, `PASSWORD_RESET_TOKENS` | login/refresh devuelven `TokenResponse`; el resto devuelve `ApiResponse` con su `data` correspondiente |
| Usuarios | `GET/PATCH /usuarios/me`, `GET/PATCH /estudiantes/{id}`, `GET/POST/PATCH /docentes` | `UserController`, `StudentController`, `TeacherController`; servicios y repositorios homonimos | `USUARIOS`, `ESTUDIANTES`, `DOCENTES`, `DOCENTE_MATERIA_NIVEL` | DTOs de perfil, lista paginada o detalle docente/estudiante dentro de `ApiResponse` |
| Academico | `GET/POST/DELETE /niveles`, `GET/POST/PUT/DELETE /materias` | `AcademicController`, `AcademicService`, `AcademicRepository` | `NIVELES_ACADEMICOS`, `MATERIAS`, `MATERIA_NIVEL` | niveles, materias y sus asociaciones |
| Paquetes | `GET/POST/PATCH/DELETE /paquetes`, `POST /estudiantes/me/compras` | `PackageController`, `PackageService`, `PackageRepository` | `PAQUETES`, `COMPRAS`, `SALDOS_SESION` | `PackageResponse` o `PurchaseResponse` |
| Comprobantes | `POST /comprobantes`, `GET /comprobantes`, `PATCH /comprobantes/{id}/revision` | `ReceiptController`, `ReceiptService`, `ReceiptRepository`, `FileStorage` | `COMPROBANTES_PAGO`, `COMPRAS`, `SALDOS_SESION`; disco local o S3 segun configuracion | metadata `ReceiptResponse`; el archivo se entrega como bytes, no como envoltura JSON |
| Disponibilidad y clases | `/disponibilidades`, `/docentes/me/disponibilidades`, `/clases`, `/reservas` | `AvailabilityController`, `ReservationController`, `SessionController`, servicios y repositorios correspondientes | `DISPONIBILIDADES_DOCENTE`, `CLASES`, `CONTROLES_CLASE`, `MOVIMIENTOS_SALDO` | `AvailabilityResponse` y `ReservationResponse`; las rutas `/reservas` son alias registrados ademas de `/clases` |
| Calificaciones | `GET /calificaciones`, `/calificaciones/me`, `POST /calificaciones` | `GradeController`, `GradeService`, `GradeRepository` | `CALIFICACIONES`, `CLASES`, perfiles de estudiante/docente | `GradeResponse`; se exige clase completada y una calificacion por clase |
| Reportes y portales | `/reportes/*`, `/estudiantes/me/dashboard`, `/docentes/me/dashboard`, `/usuarios/me/historial` | `ReportController`, `StudentPortalController`, `TeacherPortalController` y sus services | vistas `VW_*` y consultas JDBC a clases, compras, comprobantes y calificaciones | mapas/DTOs de dashboard, historial y agregados |

Como explicarlo en una exposicion: "La ruta acepta la peticion, el controller convierte JSON a DTO, el service valida reglas y permisos, y el repository usa SQL preparado. La respuesta se normaliza con `ApiResponse`, excepto el flujo binario de comprobantes".

## 5. API REST
Todas las rutas usan el prefijo configurable `P`, por defecto `/api/v1`.

### Respuesta comun
`ApiResponse<T>` devuelve:
```json
{"success":true,"code":"...","message":"...","data":{},"errors":{},"requestId":"...","timestamp":"..."}
```
Errores incluyen ademas `error` con codigo, mensaje y campos. El archivo de comprobante es excepcion: devuelve bytes y MIME de imagen.

### Inventario resumido de endpoints
| Grupo | Endpoints principales y roles |
|---|---|
| Salud | `GET P/health`, `/live`, `/ready` publicos. |
| Auth | `POST P/auth/login`, `/registro`, `/recuperar*`, `/refresh`; logout autenticado. |
| Perfil | `GET/PATCH P/usuarios/me` para roles autenticados. |
| Catalogo | `GET P/niveles`, `GET P/materias` autenticados; escritura A. |
| Usuarios | estudiantes A; docentes lectura A/E y escritura A; estado de usuario A. |
| Paquetes | lectura A/E; CRUD A; compras del estudiante E. |
| Transferencia/recibos | datos A/E con PUT A; carga E; revision A. |
| Disponibilidades | consulta A/E; propias D; administracion global A. |
| Clases | lista A o propia D/E; crear E; cambiar estado segun rol; iniciar/finalizar D. |
| Calificaciones | listar A, propias E, crear E. |
| Reportes | resumen, demanda, horarios, docentes, paquetes y estados: A. |
| Portales | dashboard estudiante E, dashboard docente D, historial D/E. |

La lista completa y roles se encuentran en `config/RouteConfig.java`. Un endpoint se explica en exposicion asi: "La ruta define quien entra; el controller adapta HTTP; el service decide reglas; el repository obtiene o modifica datos".

## 6. Seguridad, CORS y errores
### JWT y contrasenas
JWT es un token firmado. `JwtService` usa HMAC-256, issuer, usuario, correo, nombre, rol, tipo `access`/`refresh` y expiracion. Access por defecto dura 30 minutos; refresh 7 dias. Refresh tokens se almacenan como SHA-256 hash y se revocan al renovarse.

BCrypt hashea contrasenas con costo por defecto 12 y permite costos 10-14. Nunca se guarda la contrasena plana en el modelo de usuario.

`AuthMiddleware` exige formato `Authorization: Bearer <access token>`, verifica token y coloca `UserPrincipal` en contexto. `requireRole` restringe rutas.

### CORS y headers
`CorsMiddleware` solo agrega CORS cuando `Origin` coincide exactamente con `APP_FRONTEND_ORIGINS`. Permite Authorization, Content-Type, X-Request-Id y GET/POST/PUT/PATCH/DELETE/OPTIONS. RequestId middleware agrega ID y headers `nosniff`, `DENY`, `no-referrer` y `no-store`.

### Errores
`ApiException` conserva HTTP status, codigo estable, mensaje y campos. `ErrorHandler` trata excepciones controladas, 404 e inesperadas; los detalles inesperados se registran del lado servidor.

## 7. Persistencia y archivos
Si `DB_PASSWORD` esta vacio, `AppServices` selecciona repositorios en memoria. Si existe datasource, selecciona JDBC. Hikari configura URL, usuario, password, pool, timeout, UTF-8 y UTC.

Los comprobantes no se guardan como BLOB en los DTOs inspeccionados: metadata queda en repository y bytes usan `FileStorage`.
- Local: ruta normalizada, UUID y extension sanitizada.
- S3: llave `<prefix>/<ownerKey>/<uuid>.<extension>` cuando `FILE_STORAGE=s3`.

`FileValidation` acepta JPEG/PNG y 5 MiB. ReceiptService autoriza lectura por estudiante propietario o administrador; aprobar activa saldo, rechazar actualiza estado.

## 8. Despliegue del backend en EC2 implementado en el repositorio
Existe `backend/scripts/run-ec2.sh`, que espera directorio, JAR y dotenv; exporta `ENV_FILE` y ejecuta el JAR. Existe `backend/scripts/capv-edu-backend.service` para systemd con `ec2-user`, `/home/ec2-user` y `/home/ec2-user/capv-edu-backend.jar`.

`backend/TUTORIAL-AWS.md` documenta una arquitectura objetivo con Elastic Beanstalk, RDS MySQL, S3, Secrets Manager/Parameter Store, CloudWatch, ACM/ALB y Route 53 opcional; tambien describe alternativa EC2/SCP.

No fue posible comprobar esta información dentro del código fuente del proyecto.

## 9. Flujo completo de una reserva
```text
Frontend POST /clases + Bearer
-> AuthMiddleware valida JWT/rol E
-> ReservationController lee DTO
-> ReservationService aplica ReservationRules
-> JdbcReservationRepository bloquea disponibilidad y saldo con FOR UPDATE
-> INSERT/UPDATE CLASES, saldo y movimientos cuando corresponde
-> trigger/constraints MySQL protegen consistencia
-> ApiResponse JSON
-> frontend actualiza vista
```

## 10. Limites comprobables
- No se encontro endpoint de finalizacion de recuperacion de contrasena, aunque AuthService guarda token de recuperacion.
- `/health`, `/live` y `/ready` llaman el mismo controller; semanticas distintas no estan implementadas en la capa de rutas.
- No fue posible comprobar esta información dentro del código fuente del proyecto.

## 11. Glosario
| Termino | Significado |
|---|---|
| Javalin | Framework Java ligero para servidor HTTP. |
| Maven | Herramienta para dependencias, compilacion y pruebas Java. |
| DTO | Objeto/record para transferir datos entre API y cliente. |
| Repository | Abstraccion de acceso a datos. |
| Service | Capa de reglas y coordinacion de negocio. |
| HikariCP | Pool que reutiliza conexiones JDBC. |
| JDBC | API Java para conectarse a bases de datos. |
| JWT | Token firmado de autenticacion. |
| BCrypt | Algoritmo para hash de contrasenas. |
| CORS | Politica de origenes permitidos por navegador. |

## 12. 50 preguntas tecnicas con respuestas
1. **Que inicia el backend?** `App.main`.
2. **Que framework HTTP usa?** Javalin.
3. **Cual es el prefijo default?** `/api/v1`.
4. **Que compila Maven?** Java 17 y un JAR ejecutable.
5. **Que es RouteConfig?** Registro central de endpoints y roles.
6. **Que es AppServices?** Composition root de dependencias.
7. **Que es un controller?** Adaptador entre HTTP y servicio.
8. **Que es un service?** Capa de reglas de negocio.
9. **Que es un repository?** Contrato/implementacion de datos.
10. **Que es DTO?** Contrato de datos de API.
11. **Que JSON normaliza respuestas?** `ApiResponse`.
12. **Que valida Bearer?** `AuthMiddleware`.
13. **Que firma tokens?** `JwtService` con HMAC-256.
14. **Que protege contrasenas?** BCrypt.
15. **Que guarda refresh token?** Su hash SHA-256.
16. **Cuanto dura access token default?** 30 minutos.
17. **Cuanto dura refresh default?** 7 dias.
18. **Que exige JWT_SECRET?** Minimo 32 caracteres.
19. **Que es CORS?** Control de origenes HTTP del navegador.
20. **Donde se define CORS?** `CorsMiddleware`.
21. **Que crea request ID?** `RequestIdMiddleware`.
22. **Que convierte errores?** `ErrorHandler`.
23. **Que es HikariCP?** Pool de conexiones JDBC.
24. **Cuando usa JDBC?** Cuando `DB_PASSWORD` no esta vacio.
25. **Cuando usa memoria?** Cuando no crea datasource.
26. **Que driver SQL declara?** MySQL Connector/J.
27. **Que valida archivos?** `FileValidation`.
28. **Que formatos acepta recibo?** JPEG y PNG.
29. **Cual es limite de recibo default?** 5 MiB.
30. **Que guarda bytes localmente?** `LocalFileStorage`.
31. **Que guarda bytes en nube opcional?** `S3FileStorage`.
32. **Que endpoint autentica?** `POST /auth/login`.
33. **Que endpoint crea estudiante?** `POST /auth/registro`.
34. **Que endpoint crea clase?** `POST /clases`.
35. **Quien inicia clase?** Docente en `POST /clases/{id}/iniciar`.
36. **Quien revisa comprobantes?** Administrador.
37. **Quien califica?** Estudiante autenticado.
38. **Que clase aplica reglas de clase?** `ReservationService`.
39. **Que evita datos SQL inseguros?** PreparedStatement en JDBC.
40. **Que usa transacciones?** Flujos JDBC de alta/reserva/control, entre otros.
41. **Que ruta da dashboard estudiante?** `/estudiantes/me/dashboard`.
42. **Que ruta da dashboard docente?** `/docentes/me/dashboard`.
43. **Que ruta genera resumen de reportes?** `/reportes/resumen`.
44. **Que significa rol A/D/E?** Administrador/Docente/Estudiante.
45. **Que archivo configura DB?** `DatabaseConfig.java`.
46. **Que archivo configura variables?** `AppConfig.java`.
47. **Que script apoya EC2?** `scripts/run-ec2.sh`.
48. **Que servicio apoya reinicio?** `capv-edu-backend.service`.
49. **Que no se verifico del entorno?** No fue posible comprobar esta información dentro del código fuente del proyecto.
50. **Como explicarlo?** "Cada capa evita mezclar HTTP, reglas y SQL; eso facilita probar, cambiar y proteger el sistema".
