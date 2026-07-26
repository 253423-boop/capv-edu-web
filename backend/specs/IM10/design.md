# Diseño — IM10

## Componentes

- Controller: traduce HTTP a DTO.
- Service: coordina probar extremo a extremo los 75 estados del pdf contra respuestas reales de la api..
- Repository: opera sobre todos los dominios.
- Mapper: separa modelo interno de respuesta pública.
- Validator/rules: centraliza cada alerta, modal y estado vacío deriva de una respuesta o estado de dominio definido.
- Tests: cubren flujo feliz, validación, permisos, conflicto y rollback.

## Dependencias permitidas

`controller -> service -> repository`. Un repository no llama controllers ni conoce Javalin.

## Observabilidad

Cada log funcional incluirá `requestId`, operación, actor y resultado, sin datos sensibles.
