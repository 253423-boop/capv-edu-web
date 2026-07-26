# Casos de uso — IM07

## CU-IM07-01 — Flujo principal

1. El cliente envía una solicitud válida a `/sesiones/reserva/*`, `/calificaciones` y `/reportes/*`.
2. El middleware asigna `requestId`, valida CORS y, cuando corresponde, JWT/rol.
3. El controller deserializa un DTO y valida campos.
4. El service aplica: inicio solo aceptada, fin solo en curso, descuento al completar y una calificación 1–5.
5. El repository lee o escribe: sesiones, reservas, saldos_sesion, calificaciones y vistas de reporte.
6. La API devuelve `success=true`, código funcional y datos.

## CU-IM07-02 — Validación

Una entrada incompleta o inválida devuelve 422 con errores por campo, sin ejecutar escrituras.

## CU-IM07-03 — Conflicto

Una regla de negocio incumplida devuelve 409 con código estable y no modifica el estado.

## CU-IM07-04 — Acceso no autorizado

Token ausente/inválido devuelve 401; rol insuficiente devuelve 403.
