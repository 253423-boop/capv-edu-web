# Orden exacto de implementación

1. IM00 — análisis, alcance y trazabilidad.
2. IM01 — estructura base, respuestas, errores, configuración y health.
3. IM02 — autenticación y autorización.
4. IM03 — dashboard y catálogos académicos.
5. IM04 — estudiantes y docentes.
6. IM05 — paquetes, transferencias y comprobantes.
7. IM06 — disponibilidad, reservas y sesiones.
8. IM07 — control de clase, calificaciones y reportes.
9. IM08 — contratos completos del portal estudiante.
10. IM09 — contratos completos del portal docente.
11. IM10 — integración, estados visuales y pruebas de extremo a extremo.
12. IM11 — compatibilidad con dbFake del frontend, penúltimo módulo.
13. IM12 — integración definitiva frontend–API–MySQL, último módulo.

Cada módulo debe dejar `mvn clean test` en verde.
