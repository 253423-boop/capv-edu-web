# Requisitos — IM12

- **REQ-IM12-01:** Cerrar endpoints pendientes, conectar MySQL/RDS, S3 y desplegar el JAR.
- **REQ-IM12-02:** Los datos afectados serán: esquema completo y almacenamiento S3.
- **REQ-IM12-03:** El contrato cubrirá todas las operaciones OpenAPI sin respuestas 501.
- **REQ-IM12-04:** Se aplicarán estas reglas: sin demo auth en producción, secretos externos, HTTPS y observabilidad.
- **REQ-IM12-05:** Todas las entradas se validarán en controller y service; las consultas usarán parámetros.
- **REQ-IM12-06:** Toda respuesta usará `ApiResponse`, `requestId` y códigos de error del catálogo.
- **REQ-IM12-07:** Las operaciones protegidas comprobarán JWT y rol antes de acceder al service.
- **REQ-IM12-08:** Las operaciones con más de una escritura serán transaccionales y tendrán prueba de rollback.
