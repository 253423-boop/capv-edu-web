# Diseño — IM08

## Componentes

- Controller: traduce HTTP a DTO.
- Service: coordina asegurar que todos los flujos y estados del portal estudiante tengan contratos y permisos..
- Repository: opera sobre compras, comprobantes, saldos, reservas, sesiones, calificaciones y auditoría.
- Mapper: separa modelo interno de respuesta pública.
- Validator/rules: centraliza solo datos propios, estados vacíos válidos y respuestas listas para el frontend.
- Tests: cubren flujo feliz, validación, permisos, conflicto y rollback.

## Dependencias permitidas

`controller -> service -> repository`. Un repository no llama controllers ni conoce Javalin.

## Observabilidad

Cada log funcional incluirá `requestId`, operación, actor y resultado, sin datos sensibles.
