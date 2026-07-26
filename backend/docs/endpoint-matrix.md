# Matriz de endpoints

Todos los endpoints usan el prefijo `/api/v1`, JSON UTF-8 y el sobre `ApiResponse`.

| Método | Ruta | Descripción | Roles | Módulo | Estado |
|---|---|---|---|---|---|
| GET | `/usuarios/me` | Consultar perfil autenticado | ADMINISTRADOR, DOCENTE, ESTUDIANTE | IM02 | Implementado |
| PATCH | `/usuarios/me` | Actualizar perfil propio | ADMINISTRADOR, DOCENTE, ESTUDIANTE | IM02 | Implementado |
| GET | `/usuarios/me/historial` | Consultar historial de actividad propio | ESTUDIANTE, DOCENTE | IM08 | Implementado |
| PATCH | `/usuarios/{id}/estado` | Activar o desactivar una cuenta | ADMINISTRADOR | IM04 | Implementado |
| DELETE | `/usuarios/{id}` | Aplicar baja lógica a una cuenta | ADMINISTRADOR | IM04 | Implementado |
| GET | `/estudiantes` | Listar estudiantes con filtros y paginación | ADMINISTRADOR | IM04 | Implementado |
| GET | `/estudiantes/{id}` | Consultar detalle de estudiante | ADMINISTRADOR | IM04 | Implementado |
| GET | `/estudiantes/me/compra-actual` | Consultar compra actual del estudiante | ESTUDIANTE | IM05 | Implementado |
| GET | `/estudiantes/me/compras` | Consultar compras del estudiante | ESTUDIANTE | IM05 | Implementado |
| GET | `/estudiantes/me/comprobantes` | Consultar comprobantes del estudiante | ESTUDIANTE | IM05 | Implementado |
| GET | `/estudiantes/me/dashboard` | Dashboard del estudiante con paquete activo, saldo y próxima clase | ESTUDIANTE | IM08 | Implementado |
| GET | `/docentes` | Listar docentes con materias, niveles y promedio | ADMINISTRADOR, ESTUDIANTE | IM04 | Implementado |
| POST | `/docentes` | Registrar una cuenta de docente | ADMINISTRADOR | IM04 | Implementado |
| GET | `/docentes/{id}` | Consultar detalle de docente | ADMINISTRADOR, ESTUDIANTE | IM04 | Implementado |
| PATCH | `/docentes/{id}` | Actualizar datos y asignaciones del docente | ADMINISTRADOR | IM04 | Implementado |
| GET | `/docentes/me/disponibilidades` | Consultar disponibilidades propias | DOCENTE | IM06 | Implementado |
| POST | `/docentes/me/disponibilidades` | Publicar una disponibilidad futura | DOCENTE | IM06 | Implementado |
| DELETE | `/docentes/me/disponibilidades/{id}` | Eliminar una disponibilidad libre | DOCENTE | IM06 | Implementado |
| GET | `/docentes/me/dashboard` | Dashboard del docente con próximos bloques, solicitudes, clase actual y promedio | DOCENTE | IM09 | Implementado |
| GET | `/docentes/me/clase-actual` | Consultar la clase que puede controlarse | DOCENTE | IM07 | Implementado |
| GET | `/niveles` | Listar niveles académicos | ADMINISTRADOR, DOCENTE, ESTUDIANTE | IM03 | Implementado |
| POST | `/niveles` | Crear nivel académico | ADMINISTRADOR | IM03 | Implementado |
| DELETE | `/niveles/{id}` | Dar de baja lógica a un nivel no utilizado | ADMINISTRADOR | IM03 | Implementado |
| GET | `/materias` | Listar materias y niveles asociados | ADMINISTRADOR, DOCENTE, ESTUDIANTE | IM03 | Implementado |
| POST | `/materias` | Crear materia y asignarla a niveles | ADMINISTRADOR | IM03 | Implementado |
| PUT | `/materias/{id}/niveles` | Reemplazar niveles asociados a una materia | ADMINISTRADOR | IM03 | Implementado |
| DELETE | `/materias/{id}` | Dar de baja lógica a una materia | ADMINISTRADOR | IM03 | Implementado |
| GET | `/paquetes` | Listar paquetes disponibles | ADMINISTRADOR, ESTUDIANTE | IM05 | Implementado |
| POST | `/paquetes` | Crear paquete | ADMINISTRADOR | IM05 | Implementado |
| PATCH | `/paquetes/{id}` | Actualizar paquete | ADMINISTRADOR | IM05 | Implementado |
| PATCH | `/paquetes/{id}/estado` | Activar o desactivar paquete | ADMINISTRADOR | IM05 | Implementado |
| DELETE | `/paquetes/{id}` | Aplicar baja lógica a paquete | ADMINISTRADOR | IM05 | Implementado |
| POST | `/paquetes/{id}/seleccion` | Crear compra pendiente de un paquete | ESTUDIANTE | IM05 | Implementado |
| POST | `/estudiantes/me/compras` | Crear compra pendiente (alias frontend) | ESTUDIANTE | IM11 | Implementado |
| GET | `/datos-transferencia` | Consultar datos vigentes para transferencia | ADMINISTRADOR, ESTUDIANTE | IM05 | Implementado |
| PUT | `/datos-transferencia` | Actualizar datos de transferencia | ADMINISTRADOR | IM05 | Implementado |
| GET | `/comprobantes` | Listar comprobantes para revisión | ADMINISTRADOR | IM05 | Implementado |
| POST | `/comprobantes` | Cargar comprobante JPG o PNG | ESTUDIANTE | IM05 | Implementado |
| POST | `/estudiantes/me/comprobantes` | Cargar comprobante (alias frontend) | ESTUDIANTE | IM11 | Implementado |
| GET | `/comprobantes/{id}` | Consultar metadatos de comprobante | ADMINISTRADOR, ESTUDIANTE | IM05 | Implementado |
| PATCH | `/comprobantes/{id}/revision` | Aprobar o rechazar comprobante | ADMINISTRADOR | IM05 | Implementado |
| GET | `/disponibilidades` | Buscar bloques libres por nivel, materia, docente y fecha | ADMINISTRADOR, ESTUDIANTE | IM06 | Implementado |
| POST | `/disponibilidades` | Crear disponibilidad en nombre de un docente | ADMINISTRADOR | IM06 | Implementado |
| DELETE | `/disponibilidades/{id}` | Eliminar disponibilidad libre | ADMINISTRADOR | IM06 | Implementado |
| GET | `/reservas` | Listar todas las reservas | ADMINISTRADOR | IM06 | Implementado |
| GET | `/reservas/me` | Listar reservas del usuario autenticado | DOCENTE, ESTUDIANTE | IM06 | Implementado |
| POST | `/reservas` | Solicitar reserva y bloquear disponibilidad | ESTUDIANTE | IM06 | Implementado |
| GET | `/reservas/{id}` | Consultar detalle de reserva | ADMINISTRADOR, DOCENTE, ESTUDIANTE | IM06 | Implementado |
| PATCH | `/reservas/{id}/estado` | Aceptar, rechazar o cancelar una reserva | ADMINISTRADOR, DOCENTE, ESTUDIANTE | IM06 | Implementado |
| GET | `/sesiones` | Listar sesiones con filtros | ADMINISTRADOR | IM06 | Implementado |
| GET | `/sesiones/me` | Listar sesiones propias | DOCENTE, ESTUDIANTE | IM07 | Implementado |
| POST | `/sesiones/{id}/iniciar` | Iniciar clase de una reserva aceptada | DOCENTE | IM07 | Implementado |
| POST | `/sesiones/{id}/finalizar` | Finalizar clase en curso y descontar crédito | DOCENTE | IM07 | Implementado |
| POST | `/sesiones/reserva/{reservationId}/iniciar` | Iniciar clase (alias frontend) | DOCENTE | IM11 | Implementado |
| POST | `/sesiones/reserva/{reservationId}/finalizar` | Finalizar clase (alias frontend) | DOCENTE | IM11 | Implementado |
| GET | `/calificaciones` | Listar calificaciones globales | ADMINISTRADOR | IM07 | Implementado |
| GET | `/calificaciones/me` | Listar calificaciones propias | ESTUDIANTE | IM07 | Implementado |
| POST | `/calificaciones` | Calificar una sesión completada | ESTUDIANTE | IM07 | Implementado |
| GET | `/reportes/dashboard` | Obtener métricas del dashboard según rol | ADMINISTRADOR, DOCENTE, ESTUDIANTE | IM03 | Implementado |
| GET | `/reportes/operativos` | Obtener resumen operativo administrativo | ADMINISTRADOR | IM07 | Implementado |
| GET | `/reportes/demanda-materia` | Demanda por materia | ADMINISTRADOR | IM07 | Implementado |
| GET | `/reportes/demanda-nivel` | Demanda por nivel | ADMINISTRADOR | IM07 | Implementado |
| GET | `/reportes/horarios-solicitados` | Horarios más solicitados | ADMINISTRADOR | IM07 | Implementado |
| GET | `/reportes/sesiones-docente` | Sesiones completadas por docente | ADMINISTRADOR | IM07 | Implementado |
| GET | `/reportes/docentes-calificados` | Docentes mejor calificados | ADMINISTRADOR | IM07 | Implementado |
| GET | `/reportes/paquetes-seleccionados` | Paquetes más seleccionados | ADMINISTRADOR | IM07 | Implementado |
| GET | `/reportes/comprobantes-estado` | Comprobantes por estado | ADMINISTRADOR | IM07 | Implementado |
| GET | `/reportes/reservas-estado` | Reservas por estado | ADMINISTRADOR | IM07 | Implementado |
| GET | `/reportes/sesiones-periodo` | Sesiones por periodo | ADMINISTRADOR | IM07 | Implementado |

## Endpoints operativos desde el starter

- `GET /health`, `/health/live` y `/health/ready`.
- `POST /auth/login`, `/auth/registro`, `/auth/recuperar`, `/auth/recuperar-contrasena`, `/auth/refresh`, `/auth/logout`, `GET /usuarios/me`, `PATCH /usuarios/me`, `/niveles`, `/materias`, `GET /reportes/dashboard`, `/estudiantes`, `/docentes`, `PATCH /usuarios/{id}/estado` y `DELETE /usuarios/{id}`.
