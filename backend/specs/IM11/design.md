# Diseño — IM11

## Componentes

- Controller: traduce HTTP a DTO.
- Service: coordina mantener equivalencia semántica entre localstoragerepository y apirepository del frontend..
- Repository: opera sobre esquema local del frontend y DTO de la API.
- Mapper: separa modelo interno de respuesta pública.
- Validator/rules: centraliza mismos campos, estados, orden y errores comprensibles.
- Tests: cubren flujo feliz, validación, permisos, conflicto y rollback.

## Dependencias permitidas

`controller -> service -> repository`. Un repository no llama controllers ni conoce Javalin.

## Observabilidad

Cada log funcional incluirá `requestId`, operación, actor y resultado, sin datos sensibles.
