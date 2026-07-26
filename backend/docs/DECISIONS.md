# Decisiones técnicas

| ID | Decisión | Razón |
|---|---|---|
| ADR-001 | Usar Java 21 y Javalin 7 | Java 21 es LTS y Javalin mantiene una API pequeña adecuada para un proyecto educativo. |
| ADR-002 | Registrar todas las rutas durante `Javalin.create` | Javalin 7 exige definir rutas en el bloque de configuración. |
| ADR-003 | Mantener `/api/v1` | Permite evolucionar el contrato sin romper clientes existentes. |
| ADR-004 | Usar JWT de acceso y refresh token | Evita sesiones de servidor y permite despliegue horizontal. |
| ADR-005 | No almacenar tokens de recuperación en texto plano | Solo se persiste hash, fecha de expiración y fecha de uso. |
| ADR-006 | Aplicar baja lógica | Pagos, sesiones y calificaciones deben conservar trazabilidad histórica. |
| ADR-007 | Descontar crédito al completar la sesión | Evita consumir una sesión por una reserva rechazada o no impartida. |
| ADR-008 | Bloquear disponibilidad dentro de la transacción de reserva | Previene doble reserva del mismo bloque. |
| ADR-009 | Validar extensión, MIME y tamaño de comprobantes | El frontend no es una frontera de seguridad. |
| ADR-010 | Abstraer almacenamiento mediante `FileStorage` | Permite cambiar de disco local a S3 sin modificar controllers. |
| ADR-011 | Devolver 501 en contratos aún no implementados | El starter es ejecutable y explícito; no simula que la lógica de dominio está terminada. |
| ADR-012 | Homologar términos a estudiante/docente | Cumple la normalización solicitada; los términos originales aparecen solo en trazabilidad. |
| ADR-013 | Compilar con Java 17 como baseline | El entorno local disponible usa JDK 17; mantener `maven.compiler.release=17` permite ejecutar `mvn clean test` sin romper compatibilidad con Java 21. |
