# Casos de uso — IM06

## CU-IM06-01 — Flujo principal

1. El cliente envía una solicitud válida a `/disponibilidades`, `/reservas` y `/sesiones`.
2. El middleware asigna `requestId`, valida CORS y, cuando corresponde, JWT/rol.
3. El controller deserializa un DTO y valida campos.
4. El service aplica: sin traslapes, bloque único, paquete activo, saldo disponible y máquina de estados.
5. El repository lee o escribe: disponibilidades, reservas, sesiones, saldos_sesion.
6. La API devuelve `success=true`, código funcional y datos.

## CU-IM06-02 — Validación

Una entrada incompleta o inválida devuelve 422 con errores por campo, sin ejecutar escrituras.

## CU-IM06-03 — Conflicto

Una regla de negocio incumplida devuelve 409 con código estable y no modifica el estado.

## CU-IM06-04 — Acceso no autorizado

Token ausente/inválido devuelve 401; rol insuficiente devuelve 403.
