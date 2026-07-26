# Casos de uso — IM12

## CU-IM12-01 — Flujo principal

1. El cliente envía una solicitud válida a todas las operaciones OpenAPI sin respuestas 501.
2. El middleware asigna `requestId`, valida CORS y, cuando corresponde, JWT/rol.
3. El controller deserializa un DTO y valida campos.
4. El service aplica: sin demo auth en producción, secretos externos, HTTPS y observabilidad.
5. El repository lee o escribe: esquema completo y almacenamiento S3.
6. La API devuelve `success=true`, código funcional y datos.

## CU-IM12-02 — Validación

Una entrada incompleta o inválida devuelve 422 con errores por campo, sin ejecutar escrituras.

## CU-IM12-03 — Conflicto

Una regla de negocio incumplida devuelve 409 con código estable y no modifica el estado.

## CU-IM12-04 — Acceso no autorizado

Token ausente/inválido devuelve 401; rol insuficiente devuelve 403.
