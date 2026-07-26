# Requisitos — IM09

- **REQ-IM09-01:** Asegurar disponibilidad, reservas, control de clase, sesiones y calificaciones propias.
- **REQ-IM09-02:** Los datos afectados serán: docentes, disponibilidades, reservas, sesiones y calificaciones.
- **REQ-IM09-03:** El contrato cubrirá rutas `/docentes/me/*`, `/reservas/me`, `/sesiones/me`, `/calificaciones/me`.
- **REQ-IM09-04:** Se aplicarán estas reglas: solo bloques y clases propias; aceptación/rechazo restringido al docente asignado.
- **REQ-IM09-05:** Todas las entradas se validarán en controller y service; las consultas usarán parámetros.
- **REQ-IM09-06:** Toda respuesta usará `ApiResponse`, `requestId` y códigos de error del catálogo.
- **REQ-IM09-07:** Las operaciones protegidas comprobarán JWT y rol antes de acceder al service.
- **REQ-IM09-08:** Las operaciones con más de una escritura serán transaccionales y tendrán prueba de rollback.
