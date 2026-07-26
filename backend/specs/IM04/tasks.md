# Tareas — IM04

## IM04-T01 — Listar estudiantes

- **Objetivo:** Listar estudiantes.
- **Archivos:** `StudentController/Service/Repository`.
- **Dependencias:** IM02 e IM03.
- **Instrucciones:** Agregar filtros por nombre, correo, estado y paginación.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM04* test` cuando exista la clase específica y después `mvn clean test`.

## IM04-T02 — Registrar docentes

- **Objetivo:** Registrar docentes.
- **Archivos:** `TeacherController/Service/Repository`.
- **Dependencias:** IM02 e IM03.
- **Instrucciones:** Crear usuario y perfil, asignar materias-niveles y generar contraseña temporal segura.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM04* test` cuando exista la clase específica y después `mvn clean test`.

## IM04-T03 — Cambiar estado y baja lógica

- **Objetivo:** Cambiar estado y baja lógica.
- **Archivos:** `UserStatusService`.
- **Dependencias:** IM02 e IM03.
- **Instrucciones:** Validar transiciones, registrar auditoría y bloquear login.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM04* test` cuando exista la clase específica y después `mvn clean test`.

## IM04-T04 — Calcular promedio docente

- **Objetivo:** Calcular promedio docente.
- **Archivos:** `consultas de detalle/listado`.
- **Dependencias:** IM02 e IM03.
- **Instrucciones:** Obtener promedio y número de calificaciones sin N+1 queries.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM04* test` cuando exista la clase específica y después `mvn clean test`.

