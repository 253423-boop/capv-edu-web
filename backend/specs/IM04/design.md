# Diseño — IM04

## Componentes

- Controller: traduce HTTP a DTO.
- Service: coordina administrar perfiles, asignaciones académicas, activación, desactivación y baja lógica..
- Repository: opera sobre usuarios, estudiantes, docentes, docente_materia_nivel.
- Mapper: separa modelo interno de respuesta pública.
- Validator/rules: centraliza solo administrador crea docentes; baja lógica preserva historial.
- Tests: cubren flujo feliz, validación, permisos, conflicto y rollback.

## Dependencias permitidas

`controller -> service -> repository`. Un repository no llama controllers ni conoce Javalin.

## Observabilidad

Cada log funcional incluirá `requestId`, operación, actor y resultado, sin datos sensibles.
