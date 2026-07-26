# CAPV EDU: Documento Tecnico del Frontend

## Indice
1. Introduccion
2. Arquitectura y tecnologias
3. Archivos importantes
4. Navegacion y vistas
5. Modulos funcionales
6. Consumo de API, sesion y seguridad
7. Interfaz, accesibilidad y responsive
8. Carga y configuracion verificable
9. Flujo completo
10. Limites comprobables
11. Glosario
12. Preguntas tecnicas

## 1. Introduccion
El frontend de CAPV EDU es una aplicacion web de una sola pagina (SPA, *Single Page Application*). Una SPA mantiene un unico `index.html` y cambia la vista visible mediante JavaScript, sin cargar un HTML completo por cada pantalla.

Sirve para separar la experiencia del usuario de la logica del backend. El navegador muestra vistas para administrador, estudiante y docente; los datos reales se solicitan a una API REST cuando se usa `ApiRepository`.

La entrada es `frontend/index.html`. Carga estilos, un import map para Material Web y Chart.js mediante `/npm/`, `js/material.js` y `js/app.js`. `app.js` inicia el router hash. Referencias: `frontend/index.html`, `frontend/js/app.js`, `frontend/js/router/router.js`.

### Arquitectura textual
```text
Usuario
  -> index.html
  -> js/app.js
  -> Router hash (#/rol/vista)
  -> plantilla HTML de views/
  -> shell publico o privado
  -> controller de modulo
  -> repository seleccionado
  -> ApiRepository -> HTTP fetch -> /api/v1 -> Backend Javalin
     o
  -> DemoRepository -> datos en memoria del navegador
```

## 2. Arquitectura y tecnologias
| Tecnologia | Que es y para que se usa en CAPV EDU | Evidencia |
|---|---|---|
| HTML5 | Estructura de la pagina y de las plantillas por vista. | `frontend/index.html`, `frontend/views/` |
| CSS | Apariencia, diseno responsive, tokens, tarjetas, tablas y dialogos. | `frontend/css/` |
| JavaScript ES Modules | Logica del cliente organizada por modulos `import`/`export`. | `frontend/js/` |
| Material Web | Componentes web como `md-dialog`, botones, campos y drawer. | `frontend/js/material.js` |
| Chart.js | Graficas de reportes; se importa dinamicamente al abrir Reportes. | `frontend/js/modules/admin-controller.js` |
| Fetch API | Solicitudes HTTP hacia la API. | `frontend/js/services/http-client.js` |
| sessionStorage | Sesion temporal del usuario en la pestana. | `frontend/js/auth/session.js` |

No se encontro `package.json`, Vite, Webpack ni una configuracion de bundler dentro de `frontend/`. El proyecto se sirve como archivos estaticos y usa import maps CDN. Esta eleccion reduce configuracion para un proyecto academico; la desventaja es depender de recursos externos para Material Web y Chart.js.

## 3. Archivos importantes
| Archivo | Responsabilidad, comunicacion e importancia |
|---|---|
| `frontend/index.html` | Documento raiz, import map, CSS y modulos iniciales. Sin el no existe punto de entrada. |
| `frontend/js/app.js` | Llama `startRouter()`. Sin el la pagina no interpreta rutas. |
| `frontend/js/router/router.js` | Lee `location.hash`, comprueba sesion/rol, carga plantilla y controller. Se comunica con `session.js`, `template-loader.js`, `shell.js` y `controllers.js`. |
| `frontend/js/router/routes.js` | Declara rutas, plantilla, rol y controlador; tambien define menus. Sin este archivo no hay mapa de navegacion. |
| `frontend/js/core/template-loader.js` | Descarga HTML de `views/` con `fetch` y `cache: no-store`. Sin el no se inyectan vistas. |
| `frontend/js/core/shell.js` | Construye drawer, barra superior, tema y cierre de sesion. Sin el las vistas privadas no tienen estructura comun. |
| `frontend/js/config.js` | Define modo demo, URL base de API, timeout y limites de archivos. Sin el la comunicacion no sabe que origen usar. |
| `frontend/js/services/http-client.js` | Agrega headers, Bearer token, timeout y transforma errores en `AppError`. Sin el cada modulo tendria que repetir HTTP y seguridad. |
| `frontend/js/auth/session.js` | Guarda, valida y elimina la sesion. Sin el no hay guardas de rutas del cliente. |
| `frontend/js/repositories/api-repository.js` | Adaptador que traduce operaciones de UI a endpoints REST. Sin el los controllers dependerian de URLs HTTP. |
| `frontend/js/repositories/demo-repository.js` | Datos en memoria para demostracion. No usa `fetch`; los cambios viven mientras la pestana existe. |
| `frontend/js/repositories/index.js` | Selecciona `DemoRepository` o `ApiRepository` y valida el contrato. |
| `frontend/js/modules/controllers.js` | Carga bajo demanda el controller de la ruta actual mediante `import()`. Evita descargar los controllers de los tres roles al iniciar. |
| `frontend/js/modules/*.js` | Controllers por dominio: publico, administrador, estudiante y docente. Conectan DOM, repository y componentes. |
| `frontend/js/components/*.js` | Dialogos, alertas, toasts, adaptador Material y vista previa de comprobantes reutilizables. |
| `frontend/css/tokens.css` | Colores, espaciados, radios y tokens Material. Sin el se pierde consistencia visual. |
| `frontend/css/layout.css` | Shell, menu, autenticacion y breakpoints. |
| `frontend/css/views/views.css` | Tablas, reportes, tarjetas y reglas responsive especificas de vistas. |

## 4. Navegacion y vistas
El router usa hashes, por ejemplo `#/admin/inicio`. Al cargar una ruta privada verifica `getSession()` y el rol. Sin sesion redirige a `#/login`; con rol no permitido redirige a `#/acceso-denegado`; una ruta inexistente usa `#/404`.

### Mapa de modulos
| Rol | Rutas principales | Archivos participantes |
|---|---|---|
| Publico | Login, registro, recuperacion | `views/auth/*`, `modules/public-controller.js`, `validators/common.js` |
| Administrador | Inicio, docentes, estudiantes, niveles/materias, paquetes, comprobantes, clases, calificaciones, reportes | `views/admin/*`, `modules/admin-controller.js` |
| Estudiante | Inicio, paquetes, comprobante, clases, historial | `views/estudiante/*`, `modules/student-controller.js` |
| Docente | Inicio, horarios, clases, control, historial | `views/docente/*`, `modules/teacher-controller.js` |

En una exposicion: "El router no permite que una pantalla administrativa se abra solo cambiando la URL; primero comprueba que exista una sesion y que el rol coincida. La seguridad definitiva, sin embargo, la aplica el backend".

## 5. Modulos funcionales
### Autenticacion
Participan `login.html`, `registro.html`, `recuperar-contrasena.html`, `public-controller.js`, `validators/common.js`, `api-repository.js` y `session.js`.

Flujo de login:
```text
Formulario -> validateLogin -> repository.login
-> POST /auth/login -> respuesta usuario/token
-> setSession -> homeForRole -> ruta privada
```
Se valida correo con expresion regular y contrasena de al menos ocho caracteres antes de procesar. Registro valida nombre, correo y contrasena; recuperacion valida formato de correo.

### Administracion
`admin-controller.js` concentra CRUD visual de docentes, estudiantes, niveles, materias y paquetes. Tambien revisa comprobantes, edita datos de transferencia, lista clases, muestra calificaciones y genera reportes con Chart.js.

Ejemplos de endpoints consumidos: `GET /docentes`, `POST /docentes`, `GET /estudiantes`, `GET/POST /niveles`, `GET/POST /materias`, `GET/PATCH/DELETE /paquetes`, `GET /comprobantes`, `PATCH /comprobantes/{id}/revision`, `GET /reportes/resumen`.

### Estudiante
`student-controller.js` muestra saldo, paquete y clase proxima; selecciona paquetes, sube comprobantes JPEG/PNG, reserva con nivel/materia/docente/horario, abre enlaces de reunion validos, permite calificar y muestra historial.

Participan endpoints como `GET /estudiantes/me/dashboard`, `POST /estudiantes/me/compras`, `POST /estudiantes/me/comprobantes`, `GET /disponibilidades`, `POST /clases`, `GET /clases/me`, `POST /calificaciones` y `GET /usuarios/me/historial`.

### Docente
`teacher-controller.js` administra disponibilidades, solicitudes de clase, enlace de reunion, inicio/finalizacion/no asistencia y el historial de clases impartidas.

Endpoints usados: `GET/POST/DELETE /docentes/me/disponibilidades`, `GET /clases/me`, `PATCH /clases/{id}/estado`, `GET /docentes/me/clase-actual`, `POST /clases/{id}/iniciar`, `POST /clases/{id}/finalizar`.

### Modulos: recorrido verificable
| Modulo | Archivos frontend | Endpoint y respuesta que consume | Flujo visible | Implementacion backend relacionada |
|---|---|---|---|---|
| Login | `views/auth/login.html`, `public-controller.js`, `api-repository.js`, `session.js` | `POST /auth/login`; token, expiracion y `usuario` | valida formulario, guarda `capv_edu:session` y redirige segun rol | `AuthController` -> `AuthService` -> `UserRepository`; `USUARIOS`, `ROLES`, `REFRESH_TOKENS` |
| Usuarios | `views/admin/docentes.html`, `views/admin/estudiantes.html`, `admin-controller.js` | `GET/POST/PATCH /docentes`, `GET/PATCH /estudiantes`, `PATCH /usuarios/{id}/estado` | lista, filtra en el navegador y abre dialogos para crear/editar/cambiar estado | `TeacherController`/`StudentController`/`UserAdminController`; `DOCENTES`, `ESTUDIANTES`, `USUARIOS` |
| Catalogo | `views/admin/niveles-materias.html`, `admin-controller.js` | `GET/POST/DELETE /niveles`, `GET/POST/DELETE /materias` | crea o borra niveles/materias; la UI asigna niveles a una materia | `AcademicController` -> `AcademicService` -> `AcademicRepository`; `NIVELES_ACADEMICOS`, `MATERIAS`, `MATERIA_NIVEL` |
| Paquetes y pago | `views/estudiante/paquetes.html`, `views/estudiante/comprobante.html`, `student-controller.js` | `GET /paquetes`, `POST /estudiantes/me/compras`, `POST /estudiantes/me/comprobantes` | selecciona paquete, muestra datos de transferencia y envia `archivo` multipart | `PackageController`/`ReceiptController`; `PAQUETES`, `COMPRAS`, `COMPROBANTES_PAGO`, `SALDOS_SESION` |
| Clases | `views/estudiante/clases.html`, `views/docente/clases.html`, `teacher-controller.js`, `student-controller.js` | `POST /clases`, `GET /clases/me`, `PATCH /clases/{id}/estado` | alumno solicita; docente confirma/rechaza/cancela/no-asiste | `ReservationController` -> `ReservationService` -> `ReservationRepository`; `CLASES`, `DISPONIBILIDADES_DOCENTE`, `SALDOS_SESION` |
| Control y calificacion | `views/docente/control-clase.html`, `views/admin/calificaciones.html` | `POST /clases/{id}/iniciar`, `/finalizar`, `POST /calificaciones` | docente inicia/finaliza; alumno califica clase completada | `SessionController`/`GradeController`; `CONTROLES_CLASE`, `MOVIMIENTOS_SALDO`, `CALIFICACIONES` |

Para una exposicion: "Cada pantalla llama a un repository; el repository traduce la accion a HTTP; el controller solo coordina interfaz, validacion y estado visual. La regla y la tabla final se resuelven en el backend".

## 6. API, token y seguridad
### API REST
Una API REST es una interfaz HTTP donde recursos se solicitan mediante rutas y verbos como GET, POST, PATCH y DELETE. El frontend no consulta MySQL directamente: llama a endpoints.

`ApiRepository` oculta las rutas HTTP. Por ejemplo:
```js
async login(payload) {
  return userFromToken(await http("/auth/login", { method: "POST", body: json(payload) }));
}
```

### Token Bearer
Tras login, `setSession` guarda usuario, token y expiracion en `sessionStorage` bajo `capv_edu:session`. `http-client.js` agrega:
```text
Authorization: Bearer <token>
```
Una respuesta 401 elimina la sesion y redirige a login. El frontend no verifica firma JWT; eso corresponde al backend.

### Timeout y errores
El timeout predeterminado es 10 segundos mediante `AbortController`. Respuestas no exitosas se convierten en `AppError` con codigo, mensaje, HTTP status y errores de campos. Esto evita que cada controller interprete errores de manera distinta.

### Validaciones verificadas
- Correo y contrasena: `validators/common.js`.
- Archivo: JPEG/PNG y maximo 5 MiB.
- Dialogos: usan `form.reportValidity()` y atributos `required`, `min`, `max`, `step`.
- Enlace de clase: Google Meet con patron de reunion o host Zoom antes de mostrar "Unirse a clase".

## 7. Interfaz, accesibilidad y responsive
El diseno usa tokens CSS, Roboto, colores Material, tarjetas y componentes Material Web. La adaptacion usa grids y breakpoints a 1024, 768, 700, 640, 480 y 360 px.

- En movil, el drawer se vuelve fijo y se abre desde un boton.
- Tablas `.table-responsive` se convierten en filas etiquetadas bajo 768 px; las tablas de datos de graficas conservan tabla desplazable.
- Reportes, formularios academicos y layouts divididos pasan a una columna en anchos reducidos.
- Dialogos apilan acciones en pantallas estrechas.
- Se incluyen `aria-live`, `aria-busy`, foco tras navegacion, enlace para saltar al contenido y regla de movimiento reducido.

## 8. Carga y configuracion verificable
`config.js` concentra `API_BASE_URL`, `REQUEST_TIMEOUT_MS`, `IS_DEMO_MODE`, el limite de comprobante de 5 MiB y MIME permitidos. Tambien permite reemplazar valores con `window.CAPV_EDU_CONFIG`; no se encontro en el frontend un archivo que defina ese objeto global.

Los controllers se importan al entrar a la ruta: `controllers.js` usa `import()` para cargar el modulo publico, administrador, estudiante o docente. El import map de `index.html` resuelve Material Web y Chart.js bajo `/npm/`; `Chart.js` se importa al abrir Reportes.

No fue posible comprobar esta información dentro del código fuente del proyecto.

## 9. Flujo completo: clic a respuesta
```text
1. Usuario pulsa "Ingresar".
2. public-controller valida formato local.
3. ApiRepository construye POST /auth/login.
4. http-client agrega Content-Type y recibe JSON.
5. Backend responde usuario, token y expiracion.
6. session.js guarda la sesion temporal.
7. router navega a la ruta inicial del rol.
8. Controller solicita datos al repository.
9. http-client agrega Authorization Bearer.
10. Controller actualiza tarjetas, tabla o dialogo con DOM helpers.
```

## 10. Limites comprobables
- El `refreshToken` se mapea desde respuesta de login, pero no se encontro una solicitud frontend que lo use para renovar access tokens.
- DemoRepository no persiste en base de datos ni usa HTTP; sus datos son de memoria.
- No fue posible comprobar esta información dentro del código fuente del proyecto.

## 11. Glosario
| Termino | Explicacion sencilla |
|---|---|
| SPA | Aplicacion que cambia vistas sin recargar todo el documento. |
| Router | Codigo que decide que vista mostrar para una ruta. |
| Controller frontend | Funcion que conecta una vista HTML con datos y eventos. |
| Repository | Capa que ofrece operaciones de datos sin exponer detalles HTTP al controller. |
| API REST | Interfaz HTTP organizada por recursos y verbos. |
| DTO | Estructura de datos enviada o recibida por la API. |
| JWT | Token firmado que identifica al usuario ante el backend. |
| CORS | Regla del navegador para permitir o bloquear origenes distintos. |
| Fetch | API nativa de navegador para solicitudes HTTP. |
| CDN | Red que entrega librerias como Material Web o Chart.js. |

## 12. 50 preguntas tecnicas con respuestas
1. **Que es la entrada del frontend?** `index.html`.
2. **Que inicia la aplicacion?** `js/app.js` llama `startRouter()`.
3. **Que tipo de rutas usa?** Hash routes, por ejemplo `#/login`.
4. **Que carga una plantilla?** `template-loader.js` mediante fetch.
5. **Como navega CAPV EDU?** `router.js` lee y modifica `location.hash`, por ejemplo `#/login`.
6. **Que protege una ruta privada?** La guarda de sesion y rol del router.
7. **Que protege realmente los datos?** El backend; la guarda frontend solo mejora UX.
8. **Donde se declara el menu?** `router/routes.js`.
9. **Que es un controller frontend?** Codigo que responde a eventos y actualiza la vista.
10. **Que controller maneja administracion?** `admin-controller.js`.
11. **Que controller maneja estudiante?** `student-controller.js`.
12. **Que controller maneja docente?** `teacher-controller.js`.
13. **Que es ApiRepository?** Adaptador entre controllers y endpoints REST.
14. **Que es DemoRepository?** Adaptador con datos en memoria para demostracion.
15. **Cuando se elige demo?** Cuando `IS_DEMO_MODE` es verdadero.
16. **Donde se define API_BASE_URL?** `js/config.js`.
17. **Que usa el cliente para HTTP?** `fetch` dentro de `http-client.js`.
18. **Que header identifica al usuario?** `Authorization: Bearer token`.
19. **Donde se guarda la sesion?** En `sessionStorage`.
20. **Por que no dura la sesion al cerrar pestana?** `sessionStorage` es temporal por pestana/origen.
21. **Que ocurre con HTTP 401?** Se elimina sesion y se navega a login.
22. **Que limita las solicitudes largas?** `AbortController` con timeout de 10 segundos.
23. **Que es AppError?** Error normalizado para UI.
24. **Como se valida correo?** Con expresion regular en `validators/common.js`.
25. **Como se valida comprobante?** MIME JPEG/PNG y tamano maximo.
26. **Que componente muestra alertas?** `notifications.js`.
27. **Que componente confirma acciones peligrosas?** `dialog.js`.
28. **Que componente genera formularios de dialogo?** `form-dialog.js`.
29. **Que muestra un comprobante?** `receipt-image-preview.js` usando Blob.
30. **Que libreria crea graficas?** Chart.js.
31. **Cuando se carga Chart.js?** Al inicializar Reportes mediante `import("chart.js")`.
32. **Que tecnologia da componentes Material?** Material Web Components.
33. **Que hace material-adapter?** Convierte controles compatibles a componentes Material.
34. **Donde estan los colores globales?** `css/tokens.css`.
35. **Que archivo organiza el layout?** `css/layout.css`.
36. **Que archivo adapta tablas y reportes?** `css/views/views.css`.
37. **Que ocurre bajo 768px con tablas?** Se apilan con etiquetas, salvo datos de grafica.
38. **Que ocurre bajo 700px con navegacion?** El drawer pasa a modo movil.
39. **Que recurso permite saltar contenido repetido?** `.skip-link`.
40. **Que atributo anuncia mensajes a lectores?** `aria-live`.
41. **Que atributo indica carga?** `aria-busy`.
42. **Como se abre una reunion?** Solo con URL Meet o Zoom valida.
43. **Que endpoint inicia login?** `POST /auth/login`.
44. **Que endpoint obtiene paquetes?** `GET /paquetes`.
45. **Que endpoint crea una clase?** `POST /clases`.
46. **Que endpoint crea una calificacion?** `POST /calificaciones`.
47. **Que endpoint carga comprobante?** `POST /estudiantes/me/comprobantes`.
48. **El frontend consulta MySQL?** No; consume API REST.
49. **Que no se comprobo sobre la ejecucion?** No fue posible comprobar esta información dentro del código fuente del proyecto.
50. **Como explicarlo en exposicion?** "La SPA separa vistas, controllers y repositories; el repository consume la API y el backend valida seguridad y datos".
