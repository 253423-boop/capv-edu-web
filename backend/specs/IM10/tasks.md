# Tareas — IM10

## IM10-T01 — Crear fixtures E2E

- **Objetivo:** Crear fixtures E2E.
- **Archivos:** `src/test/resources/fixtures`.
- **Dependencias:** IM02–IM09.
- **Instrucciones:** Preparar escenario feliz, vacíos, errores y conflictos reproducibles.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM10* test` cuando exista la clase específica y después `mvn clean test`.

## IM10-T02 — Validar 75 trazas

- **Objetivo:** Validar 75 trazas.
- **Archivos:** `TRACEABILITY-MATRIX y pruebas`.
- **Dependencias:** IM02–IM09.
- **Instrucciones:** Vincular cada CA-VISTA con una prueba automatizada o checklist manual.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM10* test` cuando exista la clase específica y después `mvn clean test`.

## IM10-T03 — Validar errores HTTP

- **Objetivo:** Validar errores HTTP.
- **Archivos:** `tests de contrato`.
- **Dependencias:** IM02–IM09.
- **Instrucciones:** Comprobar 401, 403, 404, 409, 413, 415, 422 y 500.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM10* test` cuando exista la clase específica y después `mvn clean test`.

## IM10-T04 — Validar rendimiento básico

- **Objetivo:** Validar rendimiento básico.
- **Archivos:** `pruebas de consultas`.
- **Dependencias:** IM02–IM09.
- **Instrucciones:** Evitar N+1 y comprobar paginación y límites de carga.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM10* test` cuando exista la clase específica y después `mvn clean test`.

