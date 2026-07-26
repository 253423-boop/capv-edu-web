# Requisitos — IM00

- **REQ-IM00-01:** Convertir las 75 vistas y estados del PDF en requisitos backend verificables.
- **REQ-IM00-02:** Los datos afectados serán: ninguna tabla operativa; artefactos de análisis.
- **REQ-IM00-03:** El contrato cubrirá matriz completa de `/api/v1`.
- **REQ-IM00-04:** Se aplicarán estas reglas: homologación de términos, cobertura de vistas y ausencia de requisitos ambiguos.
- **REQ-IM00-05:** Todas las entradas se validarán en controller y service; las consultas usarán parámetros.
- **REQ-IM00-06:** Toda respuesta usará `ApiResponse`, `requestId` y códigos de error del catálogo.
- **REQ-IM00-07:** Las operaciones protegidas comprobarán JWT y rol antes de acceder al service.
- **REQ-IM00-08:** Las operaciones con más de una escritura serán transaccionales y tendrán prueba de rollback.
