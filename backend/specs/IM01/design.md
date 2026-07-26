# Diseño — IM01

## Componentes

- Controller: traduce HTTP a DTO.
- Service: coordina levantar una api ejecutable con configuración, health, respuestas uniformes, logs y manejo de errores..
- Repository: opera sobre configuración, auditoría técnica y conexión MySQL.
- Mapper: separa modelo interno de respuesta pública.
- Validator/rules: centraliza request ID, CORS limitado, sin secretos en repositorio y errores sin trazas internas.
- Tests: cubren flujo feliz, validación, permisos, conflicto y rollback.

## Dependencias permitidas

`controller -> service -> repository`. Un repository no llama controllers ni conoce Javalin.

## Observabilidad

Cada log funcional incluirá `requestId`, operación, actor y resultado, sin datos sensibles.
