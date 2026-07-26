# Tareas — IM03

## IM03-T01 — CRUD de niveles

- **Objetivo:** CRUD de niveles.
- **Archivos:** `NivelController/Service/Repository`.
- **Dependencias:** IM02 y migraciones académicas.
- **Instrucciones:** Crear, listar y dar baja lógica con control de duplicados.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM03* test` cuando exista la clase específica y después `mvn clean test`.

## IM03-T02 — CRUD de materias

- **Objetivo:** CRUD de materias.
- **Archivos:** `MateriaController/Service/Repository`.
- **Dependencias:** IM02 y migraciones académicas.
- **Instrucciones:** Crear materias y reemplazar asociaciones a niveles dentro de transacción.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM03* test` cuando exista la clase específica y después `mvn clean test`.

## IM03-T03 — Métricas de administrador

- **Objetivo:** Métricas de administrador.
- **Archivos:** `ReportService y consultas SQL`.
- **Dependencias:** IM02 y migraciones académicas.
- **Instrucciones:** Contar estudiantes, docentes, paquetes, sesiones y comprobantes en revisión.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM03* test` cuando exista la clase específica y después `mvn clean test`.

## IM03-T04 — Pruebas de catálogos

- **Objetivo:** Pruebas de catálogos.
- **Archivos:** `tests de repositorio y API`.
- **Dependencias:** IM02 y migraciones académicas.
- **Instrucciones:** Cubrir 409 por duplicado, asociaciones y estados vacíos.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM03* test` cuando exista la clase específica y después `mvn clean test`.

