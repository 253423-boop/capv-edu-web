# Tareas — IM06

## IM06-T01 — Publicar disponibilidad

- **Objetivo:** Publicar disponibilidad.
- **Archivos:** `AvailabilityService/Repository`.
- **Dependencias:** IM03, IM04 e IM05.
- **Instrucciones:** Validar futuro, duración, competencia docente y traslapes.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM06* test` cuando exista la clase específica y después `mvn clean test`.

## IM06-T02 — Buscar bloques libres

- **Objetivo:** Buscar bloques libres.
- **Archivos:** `AvailabilityQueryRepository`.
- **Dependencias:** IM03, IM04 e IM05.
- **Instrucciones:** Filtrar por nivel, materia, docente, fecha y zona horaria.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM06* test` cuando exista la clase específica y después `mvn clean test`.

## IM06-T03 — Crear reserva atómica

- **Objetivo:** Crear reserva atómica.
- **Archivos:** `ReservationService`.
- **Dependencias:** IM03, IM04 e IM05.
- **Instrucciones:** Bloquear fila, verificar saldo y crear reserva sin doble asignación.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM06* test` cuando exista la clase específica y después `mvn clean test`.

## IM06-T04 — Cambiar estado de reserva

- **Objetivo:** Cambiar estado de reserva.
- **Archivos:** `ReservationStateMachine`.
- **Dependencias:** IM03, IM04 e IM05.
- **Instrucciones:** Autorizar aceptar, rechazar y cancelar según rol y estado actual.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM06* test` cuando exista la clase específica y después `mvn clean test`.

