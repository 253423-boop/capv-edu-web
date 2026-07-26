# Diseño — IM12

## Componentes

- Controller: traduce HTTP a DTO.
- Service: coordina cerrar endpoints pendientes, conectar mysql/rds, s3 y desplegar el jar..
- Repository: opera sobre esquema completo y almacenamiento S3.
- Mapper: separa modelo interno de respuesta pública.
- Validator/rules: centraliza sin demo auth en producción, secretos externos, HTTPS y observabilidad.
- Tests: cubren flujo feliz, validación, permisos, conflicto y rollback.

## Dependencias permitidas

`controller -> service -> repository`. Un repository no llama controllers ni conoce Javalin.

## Observabilidad

Cada log funcional incluirá `requestId`, operación, actor y resultado, sin datos sensibles.
