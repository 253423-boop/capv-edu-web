# Tareas — IM02

## IM02-T01 — Persistir usuarios y roles

- **Objetivo:** Persistir usuarios y roles.
- **Archivos:** `repository/UserRepository.java y model`.
- **Dependencias:** IM01 y migraciones de seguridad.
- **Instrucciones:** Crear consultas parametrizadas por correo normalizado, ID y estado.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM02* test` cuando exista la clase específica y después `mvn clean test`.

## IM02-T02 — Implementar JWT y refresh

- **Objetivo:** Implementar JWT y refresh.
- **Archivos:** `security/JwtService.java y AuthService`.
- **Dependencias:** IM01 y migraciones de seguridad.
- **Instrucciones:** Emitir access/refresh, guardar hash del refresh y revocarlo al cerrar sesión.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM02* test` cuando exista la clase específica y después `mvn clean test`.

## IM02-T03 — Implementar recuperación

- **Objetivo:** Implementar recuperación.
- **Archivos:** `PasswordResetService y repositorio`.
- **Dependencias:** IM01 y migraciones de seguridad.
- **Instrucciones:** Crear token aleatorio de uso único, guardar hash y validar expiración.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM02* test` cuando exista la clase específica y después `mvn clean test`.

## IM02-T04 — Probar autorización

- **Objetivo:** Probar autorización.
- **Archivos:** `tests de auth y roles`.
- **Dependencias:** IM01 y migraciones de seguridad.
- **Instrucciones:** Cubrir credenciales inválidas, cuenta desactivada, 401, 403 y expiración.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM02* test` cuando exista la clase específica y después `mvn clean test`.

