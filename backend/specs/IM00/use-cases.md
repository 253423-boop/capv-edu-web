# Casos de uso — IM00

## CU-IM00-01 — Flujo principal

1. El cliente envía una solicitud válida a matriz completa de `/api/v1`.
2. El middleware asigna `requestId`, valida CORS y, cuando corresponde, JWT/rol.
3. El controller deserializa un DTO y valida campos.
4. El service aplica: homologación de términos, cobertura de vistas y ausencia de requisitos ambiguos.
5. El repository lee o escribe: ninguna tabla operativa; artefactos de análisis.
6. La API devuelve `success=true`, código funcional y datos.

## CU-IM00-02 — Validación

Una entrada incompleta o inválida devuelve 422 con errores por campo, sin ejecutar escrituras.

## CU-IM00-03 — Conflicto

Una regla de negocio incumplida devuelve 409 con código estable y no modifica el estado.

## CU-IM00-04 — Acceso no autorizado

Token ausente/inválido devuelve 401; rol insuficiente devuelve 403.
