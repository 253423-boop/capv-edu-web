# Requisitos — IM11

- **REQ-IM11-01:** Mantener equivalencia semántica entre LocalStorageRepository y ApiRepository del frontend.
- **REQ-IM11-02:** Los datos afectados serán: esquema local del frontend y DTO de la API.
- **REQ-IM11-03:** El contrato cubrirá todos los repositorios definidos por el frontend.
- **REQ-IM11-04:** Se aplicarán estas reglas: mismos campos, estados, orden y errores comprensibles.
- **REQ-IM11-05:** Todas las entradas se validarán en controller y service; las consultas usarán parámetros.
- **REQ-IM11-06:** Toda respuesta usará `ApiResponse`, `requestId` y códigos de error del catálogo.
- **REQ-IM11-07:** Las operaciones protegidas comprobarán JWT y rol antes de acceder al service.
- **REQ-IM11-08:** Las operaciones con más de una escritura serán transaccionales y tendrán prueba de rollback.
