# Diseño — IM03

## Componentes

- Controller: traduce HTTP a DTO.
- Service: coordina implementar niveles, materias, relaciones y métricas del dashboard..
- Repository: opera sobre niveles, materias, materia_nivel.
- Mapper: separa modelo interno de respuesta pública.
- Validator/rules: centraliza nombres únicos normalizados, relación N:M y métricas calculadas.
- Tests: cubren flujo feliz, validación, permisos, conflicto y rollback.

## Dependencias permitidas

`controller -> service -> repository`. Un repository no llama controllers ni conoce Javalin.

## Observabilidad

Cada log funcional incluirá `requestId`, operación, actor y resultado, sin datos sensibles.
