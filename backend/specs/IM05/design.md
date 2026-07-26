# Diseño — IM05

## Componentes

- Controller: traduce HTTP a DTO.
- Service: coordina gestionar oferta, selección, compra pendiente, archivo y revisión de pagos..
- Repository: opera sobre paquetes, datos_transferencia, compras, comprobantes, saldos_sesion.
- Mapper: separa modelo interno de respuesta pública.
- Validator/rules: centraliza snapshot de compra, JPG/PNG <=5 MB, aprobación atómica y recarga tras rechazo.
- Tests: cubren flujo feliz, validación, permisos, conflicto y rollback.

## Dependencias permitidas

`controller -> service -> repository`. Un repository no llama controllers ni conoce Javalin.

## Observabilidad

Cada log funcional incluirá `requestId`, operación, actor y resultado, sin datos sensibles.
