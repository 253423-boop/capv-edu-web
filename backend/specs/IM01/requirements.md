# Requisitos — IM01

- **REQ-IM01-01:** Levantar una API ejecutable con configuración, health, respuestas uniformes, logs y manejo de errores.
- **REQ-IM01-02:** Los datos afectados serán: configuración, auditoría técnica y conexión MySQL.
- **REQ-IM01-03:** El contrato cubrirá GET `/health`, `/health/live`, `/health/ready`.
- **REQ-IM01-04:** Se aplicarán estas reglas: request ID, CORS limitado, sin secretos en repositorio y errores sin trazas internas.
- **REQ-IM01-05:** Todas las entradas se validarán en controller y service; las consultas usarán parámetros.
- **REQ-IM01-06:** Toda respuesta usará `ApiResponse`, `requestId` y códigos de error del catálogo.
- **REQ-IM01-07:** Las operaciones protegidas comprobarán JWT y rol antes de acceder al service.
- **REQ-IM01-08:** Las operaciones con más de una escritura serán transaccionales y tendrán prueba de rollback.
