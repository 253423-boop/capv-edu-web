# Tareas — IM05

## IM05-T01 — CRUD de paquetes

- **Objetivo:** CRUD de paquetes.
- **Archivos:** `PackageController/Service/Repository`.
- **Dependencias:** IM04 y migraciones comerciales.
- **Instrucciones:** Validar nombre, precio, sesiones, duración, vigencia y baja lógica.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM05* test` cuando exista la clase específica y después `mvn clean test`.

## IM05-T02 — Seleccionar paquete

- **Objetivo:** Seleccionar paquete.
- **Archivos:** `PurchaseService`.
- **Dependencias:** IM04 y migraciones comerciales.
- **Instrucciones:** Crear compra pendiente con snapshot de precio y sesiones.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM05* test` cuando exista la clase específica y después `mvn clean test`.

## IM05-T03 — Cargar comprobante

- **Objetivo:** Cargar comprobante.
- **Archivos:** `ReceiptController y FileStorage`.
- **Dependencias:** IM04 y migraciones comerciales.
- **Instrucciones:** Validar multipart, MIME, extensión, tamaño y guardar metadatos.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM05* test` cuando exista la clase específica y después `mvn clean test`.

## IM05-T04 — Revisar comprobante

- **Objetivo:** Revisar comprobante.
- **Archivos:** `ReceiptReviewService`.
- **Dependencias:** IM04 y migraciones comerciales.
- **Instrucciones:** Aprobar/rechazar en transacción; al aprobar activar compra y asignar saldo.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM05* test` cuando exista la clase específica y después `mvn clean test`.

