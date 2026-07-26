# Diseño — IM09

## Componentes

- Controller: traduce HTTP a DTO.
- Service: coordina asegurar disponibilidad, reservas, control de clase, sesiones y calificaciones propias..
- Repository: opera sobre docentes, disponibilidades, reservas, sesiones y calificaciones.
- Mapper: separa modelo interno de respuesta pública.
- Validator/rules: centraliza solo bloques y clases propias; aceptación/rechazo restringido al docente asignado.
- Tests: cubren flujo feliz, validación, permisos, conflicto y rollback.

## Dependencias permitidas

`controller -> service -> repository`. Un repository no llama controllers ni conoce Javalin.

## Observabilidad

Cada log funcional incluirá `requestId`, operación, actor y resultado, sin datos sensibles.
