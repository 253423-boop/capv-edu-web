# Modelo de datos — IM06

## Tablas o artefactos

disponibilidades, reservas, sesiones, saldos_sesion.

## Criterios

- Claves foráneas explícitas.
- Índices para filtros, relaciones y orden cronológico.
- UNIQUE para evitar duplicados lógicos.
- CHECK cuando MySQL pueda garantizar rangos.
- Bajas lógicas con fecha y estado.
- Auditoría para operaciones administrativas.
- La definición SQL definitiva se ubicará en `data_base/migrations`; este documento es el contrato esperado por el service.
