# Casos de uso — IM09

## CU-IM09-01 — Flujo principal

1. El cliente envía una solicitud válida a rutas `/docentes/me/*`, `/reservas/me`, `/sesiones/me`, `/calificaciones/me`.
2. El middleware asigna `requestId`, valida CORS y, cuando corresponde, JWT/rol.
3. El controller deserializa un DTO y valida campos.
4. El service aplica: solo bloques y clases propias; aceptación/rechazo restringido al docente asignado.
5. El repository lee o escribe: docentes, disponibilidades, reservas, sesiones y calificaciones.
6. La API devuelve `success=true`, código funcional y datos.

## CU-IM09-02 — Validación

Una entrada incompleta o inválida devuelve 422 con errores por campo, sin ejecutar escrituras.

## CU-IM09-03 — Conflicto

Una regla de negocio incumplida devuelve 409 con código estable y no modifica el estado.

## CU-IM09-04 — Acceso no autorizado

Token ausente/inválido devuelve 401; rol insuficiente devuelve 403.
