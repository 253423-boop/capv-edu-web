# Tareas — IM07

## IM07-T01 — Iniciar clase

- **Objetivo:** Iniciar clase.
- **Archivos:** `ClassControlService.start`.
- **Dependencias:** IM06.
- **Instrucciones:** Crear sesión o marcar inicio una sola vez y actualizar reserva a en_curso.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM07* test` cuando exista la clase específica y después `mvn clean test`.

## IM07-T02 — Finalizar clase

- **Objetivo:** Finalizar clase.
- **Archivos:** `ClassControlService.finish`.
- **Dependencias:** IM06.
- **Instrucciones:** Completar sesión/reserva y descontar un crédito en la misma transacción.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM07* test` cuando exista la clase específica y después `mvn clean test`.

## IM07-T03 — Registrar calificación

- **Objetivo:** Registrar calificación.
- **Archivos:** `RatingService`.
- **Dependencias:** IM06.
- **Instrucciones:** Validar estudiante propietario, sesión completada, rango y unicidad.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM07* test` cuando exista la clase específica y después `mvn clean test`.

## IM07-T04 — Implementar nueve reportes

- **Objetivo:** Implementar nueve reportes.
- **Archivos:** `ReportRepository`.
- **Dependencias:** IM06.
- **Instrucciones:** Usar filtros por periodo y consultas agregadas sin valores hardcodeados.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM07* test` cuando exista la clase específica y después `mvn clean test`.

