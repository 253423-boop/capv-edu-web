# Diseño — IM02

## Componentes

- Controller: traduce HTTP a DTO.
- Service: coordina implementar registro de estudiantes, login, refresh, recuperación, logout y control por rol..
- Repository: opera sobre usuarios, roles, refresh_tokens y password_reset_tokens.
- Mapper: separa modelo interno de respuesta pública.
- Validator/rules: centraliza correo único, contraseña mínima 8, BCrypt, cuenta activa y registro público solo estudiante.
- Tests: cubren flujo feliz, validación, permisos, conflicto y rollback.

## Dependencias permitidas

`controller -> service -> repository`. Un repository no llama controllers ni conoce Javalin.

## Observabilidad

Cada log funcional incluirá `requestId`, operación, actor y resultado, sin datos sensibles.
