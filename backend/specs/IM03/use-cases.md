# Casos de uso — IM03

## CU-IM03-01 — Flujo principal

1. El cliente envía una solicitud válida a `/niveles`, `/materias` y `/reportes/dashboard`.
2. El middleware asigna `requestId`, valida CORS y, cuando corresponde, JWT/rol.
3. El controller deserializa un DTO y valida campos.
4. El service aplica: nombres únicos normalizados, relación N:M y métricas calculadas.
5. El repository lee o escribe: niveles, materias, materia_nivel.
6. La API devuelve `success=true`, código funcional y datos.

## CU-IM03-02 — Validación

Una entrada incompleta o inválida devuelve 422 con errores por campo, sin ejecutar escrituras.

## CU-IM03-03 — Conflicto

Una regla de negocio incumplida devuelve 409 con código estable y no modifica el estado.

## CU-IM03-04 — Acceso no autorizado

Token ausente/inválido devuelve 401; rol insuficiente devuelve 403.
