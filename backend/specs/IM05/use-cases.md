# Casos de uso — IM05

## CU-IM05-01 — Flujo principal

1. El cliente envía una solicitud válida a `/paquetes`, `/datos-transferencia`, `/comprobantes`.
2. El middleware asigna `requestId`, valida CORS y, cuando corresponde, JWT/rol.
3. El controller deserializa un DTO y valida campos.
4. El service aplica: snapshot de compra, JPG/PNG <=5 MB, aprobación atómica y recarga tras rechazo.
5. El repository lee o escribe: paquetes, datos_transferencia, compras, comprobantes, saldos_sesion.
6. La API devuelve `success=true`, código funcional y datos.

## CU-IM05-02 — Validación

Una entrada incompleta o inválida devuelve 422 con errores por campo, sin ejecutar escrituras.

## CU-IM05-03 — Conflicto

Una regla de negocio incumplida devuelve 409 con código estable y no modifica el estado.

## CU-IM05-04 — Acceso no autorizado

Token ausente/inválido devuelve 401; rol insuficiente devuelve 403.
