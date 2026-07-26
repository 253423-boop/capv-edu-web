# Diseño — IM00

## Componentes

- Controller: traduce HTTP a DTO.
- Service: coordina convertir las 75 vistas y estados del pdf en requisitos backend verificables..
- Repository: opera sobre ninguna tabla operativa; artefactos de análisis.
- Mapper: separa modelo interno de respuesta pública.
- Validator/rules: centraliza homologación de términos, cobertura de vistas y ausencia de requisitos ambiguos.
- Tests: cubren flujo feliz, validación, permisos, conflicto y rollback.

## Dependencias permitidas

`controller -> service -> repository`. Un repository no llama controllers ni conoce Javalin.

## Observabilidad

Cada log funcional incluirá `requestId`, operación, actor y resultado, sin datos sensibles.
