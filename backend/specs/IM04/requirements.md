# Requisitos — IM04

- **REQ-IM04-01:** Administrar perfiles, asignaciones académicas, activación, desactivación y baja lógica.
- **REQ-IM04-02:** Los datos afectados serán: usuarios, estudiantes, docentes, docente_materia_nivel.
- **REQ-IM04-03:** El contrato cubrirá `/estudiantes`, `/docentes` y `/usuarios/{id}/estado`.
- **REQ-IM04-04:** Se aplicarán estas reglas: solo administrador crea docentes; baja lógica preserva historial.
- **REQ-IM04-05:** Todas las entradas se validarán en controller y service; las consultas usarán parámetros.
- **REQ-IM04-06:** Toda respuesta usará `ApiResponse`, `requestId` y códigos de error del catálogo.
- **REQ-IM04-07:** Las operaciones protegidas comprobarán JWT y rol antes de acceder al service.
- **REQ-IM04-08:** Las operaciones con más de una escritura serán transaccionales y tendrán prueba de rollback.
