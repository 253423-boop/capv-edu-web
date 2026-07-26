# Requisitos — IM05

- **REQ-IM05-01:** Gestionar oferta, selección, compra pendiente, archivo y revisión de pagos.
- **REQ-IM05-02:** Los datos afectados serán: paquetes, datos_transferencia, compras, comprobantes, saldos_sesion.
- **REQ-IM05-03:** El contrato cubrirá `/paquetes`, `/datos-transferencia`, `/comprobantes`.
- **REQ-IM05-04:** Se aplicarán estas reglas: snapshot de compra, JPG/PNG <=5 MB, aprobación atómica y recarga tras rechazo.
- **REQ-IM05-05:** Todas las entradas se validarán en controller y service; las consultas usarán parámetros.
- **REQ-IM05-06:** Toda respuesta usará `ApiResponse`, `requestId` y códigos de error del catálogo.
- **REQ-IM05-07:** Las operaciones protegidas comprobarán JWT y rol antes de acceder al service.
- **REQ-IM05-08:** Las operaciones con más de una escritura serán transaccionales y tendrán prueba de rollback.
