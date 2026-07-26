# Tareas — IM01

## IM01-T01 — Configurar Maven y fat JAR

- **Objetivo:** Configurar Maven y fat JAR.
- **Archivos:** `pom.xml`.
- **Dependencias:** IM00.
- **Instrucciones:** Declarar Java 21, Javalin, Jackson, HikariCP, JWT, BCrypt, Logback, JUnit y Shade Plugin.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM01* test` cuando exista la clase específica y después `mvn clean test`.

## IM01-T02 — Implementar configuración

- **Objetivo:** Implementar configuración.
- **Archivos:** `AppConfig, EnvironmentLoader y DatabaseConfig`.
- **Dependencias:** IM00.
- **Instrucciones:** Leer `.env`, validar secretos, configurar puerto, pool y almacenamiento.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM01* test` cuando exista la clase específica y después `mvn clean test`.

## IM01-T03 — Implementar health y errores

- **Objetivo:** Implementar health y errores.
- **Archivos:** `HealthController, ApiResponse y ErrorHandler`.
- **Dependencias:** IM00.
- **Instrucciones:** Responder salud, request ID y códigos JSON uniformes.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM01* test` cuando exista la clase específica y después `mvn clean test`.

## IM01-T04 — Añadir pruebas de arranque

- **Objetivo:** Añadir pruebas de arranque.
- **Archivos:** `src/test y scripts/verify.ps1`.
- **Dependencias:** IM00.
- **Instrucciones:** Ejecutar pruebas, generar JAR y comprobar `/api/v1/health`.
- **Resultado esperado:** el comportamiento queda implementado, documentado y conectado al contrato del módulo.
- **Terminado cuando:** compila, las pruebas asociadas pasan y no quedan respuestas o requisitos ambiguos.
- **Pruebas:** ejecutar `mvn -Dtest=*IM01* test` cuando exista la clase específica y después `mvn clean test`.

