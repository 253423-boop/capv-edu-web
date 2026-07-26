# Requisitos — IM03

- **REQ-IM03-01:** Implementar niveles, materias, relaciones y métricas del dashboard.
- **REQ-IM03-02:** Los datos afectados serán: niveles, materias, materia_nivel.
- **REQ-IM03-03:** El contrato cubrirá `/niveles`, `/materias` y `/reportes/dashboard`.
- **REQ-IM03-04:** Se aplicarán estas reglas: nombres únicos normalizados, relación N:M y métricas calculadas.
- **REQ-IM03-05:** Todas las entradas se validarán en controller y service; las consultas usarán parámetros.
- **REQ-IM03-06:** Toda respuesta usará `ApiResponse`, `requestId` y códigos de error del catálogo.
- **REQ-IM03-07:** Las operaciones protegidas comprobarán JWT y rol antes de acceder al service.
- **REQ-IM03-08:** Las operaciones con más de una escritura serán transaccionales y tendrán prueba de rollback.
