# Casos de uso — IM02

## CU-IM02-01 — Flujo principal

1. El cliente envía una solicitud válida a `/auth/*`, `/usuarios/me` y `/usuarios/{id}/estado`.
2. El middleware asigna `requestId`, valida CORS y, cuando corresponde, JWT/rol.
3. El controller deserializa un DTO y valida campos.
4. El service aplica: correo único, contraseña mínima 8, BCrypt, cuenta activa y registro público solo estudiante.
5. El repository lee o escribe: usuarios, roles, refresh_tokens y password_reset_tokens.
6. La API devuelve `success=true`, código funcional y datos.

## CU-IM02-02 — Validación

Una entrada incompleta o inválida devuelve 422 con errores por campo, sin ejecutar escrituras.

## CU-IM02-03 — Conflicto

Una regla de negocio incumplida devuelve 409 con código estable y no modifica el estado.

## CU-IM02-04 — Acceso no autorizado

Token ausente/inválido devuelve 401; rol insuficiente devuelve 403.
