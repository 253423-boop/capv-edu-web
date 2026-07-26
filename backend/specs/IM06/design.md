# Diseño — IM06

## Componentes

- Controller: traduce HTTP a DTO.
- Service: coordina publicar bloques futuros, evitar traslapes y gestionar reservas con concurrencia segura..
- Repository: opera sobre disponibilidades, reservas, sesiones, saldos_sesion.
- Mapper: separa modelo interno de respuesta pública.
- Validator/rules: centraliza sin traslapes, bloque único, paquete activo, saldo disponible y máquina de estados.
- Tests: cubren flujo feliz, validación, permisos, conflicto y rollback.

## Dependencias permitidas

`controller -> service -> repository`. Un repository no llama controllers ni conoce Javalin.

## Observabilidad

Cada log funcional incluirá `requestId`, operación, actor y resultado, sin datos sensibles.
