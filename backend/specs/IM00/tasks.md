# Tareas — IM00

## IM00-T01 — Catalogar las 75 vistas

- **Objetivo:** Catalogar las 75 vistas.
- **Archivos:** `docs/TRACEABILITY-MATRIX.md y .csv`.
- **Dependencias:** PDF de vistas, prompt maestro y entrega frontend.
- **Instrucciones:** Extraer identificador, nombre original, nombre homologado, rol, ruta, endpoint y caso de prueba por vista.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM00* test` cuando exista la clase específica y después `mvn clean test`.

## IM00-T02 — Validar el contrato frontend–backend

- **Objetivo:** Validar el contrato frontend–backend.
- **Archivos:** `docs/endpoint-matrix.md y docs/openapi.yaml`.
- **Dependencias:** PDF de vistas, prompt maestro y entrega frontend.
- **Instrucciones:** Comparar cada llamada de ApiRepository con una operación OpenAPI y registrar faltantes.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM00* test` cuando exista la clase específica y después `mvn clean test`.

## IM00-T03 — Documentar ambigüedades

- **Objetivo:** Documentar ambigüedades.
- **Archivos:** `docs/DECISIONS.md`.
- **Dependencias:** PDF de vistas, prompt maestro y entrega frontend.
- **Instrucciones:** Resolver acciones sin vista completa y justificar cada decisión conservadora.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM00* test` cuando exista la clase específica y después `mvn clean test`.

## IM00-T04 — Aprobar alcance

- **Objetivo:** Aprobar alcance.
- **Archivos:** `README.md y docs/ARCHITECTURE.md`.
- **Dependencias:** PDF de vistas, prompt maestro y entrega frontend.
- **Instrucciones:** Confirmar dominios, roles, reglas, integración local y estrategia AWS.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM00* test` cuando exista la clase específica y después `mvn clean test`.

