# Diseño — IM07

## Componentes

- Controller: traduce HTTP a DTO.
- Service: coordina iniciar/finalizar sesiones, descontar crédito, calificar y generar reportes reales..
- Repository: opera sobre sesiones, reservas, saldos_sesion, calificaciones y vistas de reporte.
- Mapper: separa modelo interno de respuesta pública.
- Validator/rules: centraliza inicio solo aceptada, fin solo en curso, descuento al completar y una calificación 1–5.
- Tests: cubren flujo feliz, validación, permisos, conflicto y rollback.

## Dependencias permitidas

`controller -> service -> repository`. Un repository no llama controllers ni conoce Javalin.

## Observabilidad

Cada log funcional incluirá `requestId`, operación, actor y resultado, sin datos sensibles.
