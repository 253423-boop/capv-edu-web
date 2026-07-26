# Requisitos — IM08

- **REQ-IM08-01:** Asegurar que todos los flujos y estados del portal estudiante tengan contratos y permisos.
- **REQ-IM08-02:** Los datos afectados serán: compras, comprobantes, saldos, reservas, sesiones, calificaciones y auditoría.
- **REQ-IM08-03:** El contrato cubrirá rutas `/estudiantes/me/*`, `/reservas/me`, `/sesiones/me`, `/calificaciones/me`.
- **REQ-IM08-04:** Se aplicarán estas reglas: solo datos propios, estados vacíos válidos y respuestas listas para el frontend.
- **REQ-IM08-05:** Todas las entradas se validarán en controller y service; las consultas usarán parámetros.
- **REQ-IM08-06:** Toda respuesta usará `ApiResponse`, `requestId` y códigos de error del catálogo.
- **REQ-IM08-07:** Las operaciones protegidas comprobarán JWT y rol antes de acceder al service.
- **REQ-IM08-08:** Las operaciones con más de una escritura serán transaccionales y tendrán prueba de rollback.
