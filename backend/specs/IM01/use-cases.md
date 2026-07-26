# Casos de uso — IM01

## CU-IM01-01 — Flujo principal

1. El cliente envía una solicitud válida a GET `/health`, `/health/live`, `/health/ready`.
2. El middleware asigna `requestId`, valida CORS y, cuando corresponde, JWT/rol.
3. El controller deserializa un DTO y valida campos.
4. El service aplica: request ID, CORS limitado, sin secretos en repositorio y errores sin trazas internas.
5. El repository lee o escribe: configuración, auditoría técnica y conexión MySQL.
6. La API devuelve `success=true`, código funcional y datos.

## CU-IM01-02 — Validación

Una entrada incompleta o inválida devuelve 422 con errores por campo, sin ejecutar escrituras.

## CU-IM01-03 — Conflicto

Una regla de negocio incumplida devuelve 409 con código estable y no modifica el estado.

## CU-IM01-04 — Acceso no autorizado

Token ausente/inválido devuelve 401; rol insuficiente devuelve 403.
