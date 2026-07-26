# Casos de uso — IM11

## CU-IM11-01 — Flujo principal

1. El cliente envía una solicitud válida a todos los repositorios definidos por el frontend.
2. El middleware asigna `requestId`, valida CORS y, cuando corresponde, JWT/rol.
3. El controller deserializa un DTO y valida campos.
4. El service aplica: mismos campos, estados, orden y errores comprensibles.
5. El repository lee o escribe: esquema local del frontend y DTO de la API.
6. La API devuelve `success=true`, código funcional y datos.

## CU-IM11-02 — Validación

Una entrada incompleta o inválida devuelve 422 con errores por campo, sin ejecutar escrituras.

## CU-IM11-03 — Conflicto

Una regla de negocio incumplida devuelve 409 con código estable y no modifica el estado.

## CU-IM11-04 — Acceso no autorizado

Token ausente/inválido devuelve 401; rol insuficiente devuelve 403.
