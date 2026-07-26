# Requisitos — IM07

- **REQ-IM07-01:** Iniciar/finalizar sesiones, descontar crédito, calificar y generar reportes reales.
- **REQ-IM07-02:** Los datos afectados serán: sesiones, reservas, saldos_sesion, calificaciones y vistas de reporte.
- **REQ-IM07-03:** El contrato cubrirá `/sesiones/reserva/*`, `/calificaciones` y `/reportes/*`.
- **REQ-IM07-04:** Se aplicarán estas reglas: inicio solo aceptada, fin solo en curso, descuento al completar y una calificación 1–5.
- **REQ-IM07-05:** Todas las entradas se validarán en controller y service; las consultas usarán parámetros.
- **REQ-IM07-06:** Toda respuesta usará `ApiResponse`, `requestId` y códigos de error del catálogo.
- **REQ-IM07-07:** Las operaciones protegidas comprobarán JWT y rol antes de acceder al service.
- **REQ-IM07-08:** Las operaciones con más de una escritura serán transaccionales y tendrán prueba de rollback.
