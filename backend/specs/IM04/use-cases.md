# Casos de uso — IM04

## CU-IM04-01 — Flujo principal

1. El cliente envía una solicitud válida a `/estudiantes`, `/docentes` y `/usuarios/{id}/estado`.
2. El middleware asigna `requestId`, valida CORS y, cuando corresponde, JWT/rol.
3. El controller deserializa un DTO y valida campos.
4. El service aplica: solo administrador crea docentes; baja lógica preserva historial.
5. El repository lee o escribe: usuarios, estudiantes, docentes, docente_materia_nivel.
6. La API devuelve `success=true`, código funcional y datos.

## CU-IM04-02 — Validación

Una entrada incompleta o inválida devuelve 422 con errores por campo, sin ejecutar escrituras.

## CU-IM04-03 — Conflicto

Una regla de negocio incumplida devuelve 409 con código estable y no modifica el estado.

## CU-IM04-04 — Acceso no autorizado

Token ausente/inválido devuelve 401; rol insuficiente devuelve 403.
