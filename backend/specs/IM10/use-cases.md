# Casos de uso — IM10

## CU-IM10-01 — Flujo principal

1. El cliente envía una solicitud válida a contrato OpenAPI completo.
2. El middleware asigna `requestId`, valida CORS y, cuando corresponde, JWT/rol.
3. El controller deserializa un DTO y valida campos.
4. El service aplica: cada alerta, modal y estado vacío deriva de una respuesta o estado de dominio definido.
5. El repository lee o escribe: todos los dominios.
6. La API devuelve `success=true`, código funcional y datos.

## CU-IM10-02 — Validación

Una entrada incompleta o inválida devuelve 422 con errores por campo, sin ejecutar escrituras.

## CU-IM10-03 — Conflicto

Una regla de negocio incumplida devuelve 409 con código estable y no modifica el estado.

## CU-IM10-04 — Acceso no autorizado

Token ausente/inválido devuelve 401; rol insuficiente devuelve 403.
