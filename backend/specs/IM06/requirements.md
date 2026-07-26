# Requisitos — IM06

- **REQ-IM06-01:** Publicar bloques futuros, evitar traslapes y gestionar reservas con concurrencia segura.
- **REQ-IM06-02:** Los datos afectados serán: disponibilidades, reservas, sesiones, saldos_sesion.
- **REQ-IM06-03:** El contrato cubrirá `/disponibilidades`, `/reservas` y `/sesiones`.
- **REQ-IM06-04:** Se aplicarán estas reglas: sin traslapes, bloque único, paquete activo, saldo disponible y máquina de estados.
- **REQ-IM06-05:** Todas las entradas se validarán en controller y service; las consultas usarán parámetros.
- **REQ-IM06-06:** Toda respuesta usará `ApiResponse`, `requestId` y códigos de error del catálogo.
- **REQ-IM06-07:** Las operaciones protegidas comprobarán JWT y rol antes de acceder al service.
- **REQ-IM06-08:** Las operaciones con más de una escritura serán transaccionales y tendrán prueba de rollback.
