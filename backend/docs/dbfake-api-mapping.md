# Mapeo dbFake ↔ API

## Método del contrato → Ruta real

| Método `ApiRepository` | HTTP | Ruta | Roles | Módulo Backend |
|---|---|---|---|---|
| `login(payload)` | POST | `/auth/login` | público | IM01 |
| `registerStudent(payload)` | POST | `/auth/registro` | público | IM01 |
| `recoverPassword(payload)` | POST | `/auth/recuperar` | público | IM02 |
| `getDashboard(role)` | GET | `/reportes/dashboard?rol=` | ADMIN, DOCENTE, ESTUDIANTE | IM03 |
| `listTeachers()` | GET | `/docentes` | ADMIN, ESTUDIANTE | IM04 |
| `createTeacher(payload)` | POST | `/docentes` | ADMIN | IM04 |
| `listStudents()` | GET | `/estudiantes` | ADMIN | IM04 |
| `setUserStatus(userId, status)` | PATCH | `/usuarios/{id}/estado` | ADMIN | IM04 |
| `listLevels()` | GET | `/niveles` | ADMIN, DOCENTE, ESTUDIANTE | IM03 |
| `createLevel(payload)` | POST | `/niveles` | ADMIN | IM03 |
| `deleteLevel(id)` | DELETE | `/niveles/{id}` | ADMIN | IM03 |
| `listSubjects()` | GET | `/materias` | ADMIN, DOCENTE, ESTUDIANTE | IM03 |
| `createSubject(payload)` | POST | `/materias` | ADMIN | IM03 |
| `deleteSubject(id)` | DELETE | `/materias/{id}` | ADMIN | IM03 |
| `listPackages({ activeOnly })` | GET | `/paquetes?soloActivos=` | ADMIN, ESTUDIANTE | IM05 |
| `createPackage(payload)` | POST | `/paquetes` | ADMIN | IM05 |
| `setPackageActive(id, active)` | PATCH | `/paquetes/{id}/estado` | ADMIN | IM05 |
| `listProofs()` | GET | `/comprobantes` | ADMIN | IM05 |
| `reviewProof(id, decision, reason)` | PATCH | `/comprobantes/{id}/revision` | ADMIN | IM05 |
| `getCurrentPurchase()` | GET | `/estudiantes/me/compra-actual` | ESTUDIANTE | IM05 |
| `selectPackage(userId, packageId)` | POST | `/estudiantes/me/compras` | ESTUDIANTE | IM05 |
| `uploadProof(userId, metadata)` | POST | `/estudiantes/me/comprobantes` (multipart) | ESTUDIANTE | IM05 |
| `listAvailabilities({ teacherId, availableOnly })` | GET | `/disponibilidades?docenteId=&soloDisponibles=` | ADMIN, ESTUDIANTE | IM06 |
| `createAvailability(userId, payload)` | POST | `/docentes/me/disponibilidades` | DOCENTE | IM06 |
| `deleteAvailability(userId, id)` | DELETE | `/docentes/me/disponibilidades/{id}` | DOCENTE | IM06 |
| `listReservations()` | GET | `/reservas/me` | DOCENTE, ESTUDIANTE | IM06 |
| `createReservation(userId, payload)` | POST | `/reservas` | ESTUDIANTE | IM06 |
| `updateReservationStatus(userId, id, status)` | PATCH | `/reservas/{id}/estado` | ADMIN, DOCENTE, ESTUDIANTE | IM06 |
| `getCurrentClass()` | GET | `/docentes/me/clase-actual` | DOCENTE | IM07 |
| `startClass(userId, reservationId)` | POST | `/sesiones/reserva/{reservationId}/iniciar` | DOCENTE | IM07 |
| `finishClass(userId, reservationId)` | POST | `/sesiones/reserva/{reservationId}/finalizar` | DOCENTE | IM07 |
| `listSessions()` | GET | `/sesiones/me` | DOCENTE, ESTUDIANTE | IM07 |
| `listRatings()` | GET | `/calificaciones/me` | ESTUDIANTE | IM07 |
| `createRating(userId, payload)` | POST | `/calificaciones` | ESTUDIANTE | IM07 |
| `listHistory()` | GET | `/usuarios/me/historial` | ESTUDIANTE, DOCENTE | IM08 |
| `getReports()` | GET | `/reportes/operativos` | ADMIN | IM07 |
| `resetDemoData()` | — | Solo disponible en modo local | — | — |

## Transformaciones de respuesta

El `http-client.js` extrae `payload.data` en respuestas exitosas y lanza `AppError` con `payload.error.code`, `payload.error.message` y `payload.error.fields` en errores. El backend produce `ApiResponse` con ambos planos:

```json
{
  "success": false,
  "code": "CODIGO",
  "message": "Mensaje",
  "error": {
    "code": "CODIGO",
    "message": "Mensaje",
    "fields": { "campo": "error" }
  },
  "requestId": "uuid",
  "timestamp": "2026-..."
}
```

## Diferencias DTO entre local y API

| Entidad | Campo local (dbFake) | Campo API (backend) | Nota |
|---|---|---|---|
| Usuario | `nombre` | `nombreCompleto` en POST, `nombre` en GET | Coinciden en GET |
| Usuario | `rol` minúscula | `rol` mayúscula (enum) | `ApiResponse` sirve como está |
| Disponibilidad | `inicio`, `fin` (ISO) | `fechaInicio`, `fechaFin` (ISO) | DTO de entrada difiere; respuesta usa `inicio`, `fin` |
| Paquete | `duracionMinutos` | `duracionDias` en DTO creación, duración en respuesta como `duracionMinutos` | Campo de entrada difiere |
| Calificación | `stars`, `comment` | `estrellas`, `comentario` | Coinciden en la API |
| Reserva estados | `solicitada`, `aceptada`, `rechazada`, `cancelada`, `en_curso`, `completada` | `pendiente`, `confirmada`, `cancelada`, `completada` | Mapa: `solicitada→pendiente`, `aceptada→confirmada` |
| Sesión | `reservaId`, `inicioReal`, `finReal` | `reservaId`, `inicio`, `fin` | Coinciden semánticamente |
| Comprobante | `nombreArchivo`, `mime`, `tamanio`, `motivo` | `nombreOriginal`, `tipoContenido`, `tamanio`, `motivoRechazo` | Nombres de campo difieren |

## Datos demo equivalentes

| Credencial | Rol | Misma en local y API |
|---|---|---|
| `admin@capvedu.local` / `DemoAdmin123!` | ADMINISTRADOR | ✓ |
| `docente@capvedu.local` / `DemoDocente123!` | DOCENTE | ✓ |
| `estudiante@capvedu.local` / `DemoEstudiante123!` | ESTUDIANTE | ✓ |

## Regla de compatibilidad

El frontend no debe cambiar vistas para pasar de local a API. `ApiRepository` transforma el sobre `ApiResponse` al modelo que ya consume cada módulo. Estados de dominio se escriben en minúsculas con guion bajo. El backend expone rutas adicionales (alias) para cubrir las URLs exactas que invoca el frontend: `/auth/recuperar`, `/estudiantes/me/compras`, `/estudiantes/me/comprobantes` (POST), `/sesiones/reserva/{reservationId}/iniciar`, `/sesiones/reserva/{reservationId}/finalizar`, `/docentes/me/clase-actual`.
