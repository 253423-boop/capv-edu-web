# Tareas — IM12

## IM12-T01 — Eliminar endpoints 501

- **Objetivo:** Eliminar endpoints 501.
- **Archivos:** `controllers/services/repositories`.
- **Dependencias:** IM11 y entrega data_base.
- **Instrucciones:** Implementar cada operación y retirar PendingController de rutas productivas.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM12* test` cuando exista la clase específica y después `mvn clean test`.

## IM12-T02 — Ejecutar suite completa

- **Objetivo:** Ejecutar suite completa.
- **Archivos:** `mvn clean test`.
- **Dependencias:** IM11 y entrega data_base.
- **Instrucciones:** Validar unitarias, integración, contrato y transacciones.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM12* test` cuando exista la clase específica y después `mvn clean test`.

## IM12-T03 — Desplegar AWS

- **Objetivo:** Desplegar AWS.
- **Archivos:** `Elastic Beanstalk, RDS, S3 y secretos`.
- **Dependencias:** IM11 y entrega data_base.
- **Instrucciones:** Configurar IAM mínimo, CORS, HTTPS, health y CloudWatch.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM12* test` cuando exista la clase específica y después `mvn clean test`.

## IM12-T04 — Prueba de aceptación

- **Objetivo:** Prueba de aceptación.
- **Archivos:** `checklist de producción`.
- **Dependencias:** IM11 y entrega data_base.
- **Instrucciones:** Ejecutar flujos por rol, rollback y recuperación antes de liberar.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM12* test` cuando exista la clase específica y después `mvn clean test`.

