# Requisitos — IM10

- **REQ-IM10-01:** Probar extremo a extremo los 75 estados del PDF contra respuestas reales de la API.
- **REQ-IM10-02:** Los datos afectados serán: todos los dominios.
- **REQ-IM10-03:** El contrato cubrirá contrato OpenAPI completo.
- **REQ-IM10-04:** Se aplicarán estas reglas: cada alerta, modal y estado vacío deriva de una respuesta o estado de dominio definido.
- **REQ-IM10-05:** Todas las entradas se validarán en controller y service; las consultas usarán parámetros.
- **REQ-IM10-06:** Toda respuesta usará `ApiResponse`, `requestId` y códigos de error del catálogo.
- **REQ-IM10-07:** Las operaciones protegidas comprobarán JWT y rol antes de acceder al service.
- **REQ-IM10-08:** Las operaciones con más de una escritura serán transaccionales y tendrán prueba de rollback.
