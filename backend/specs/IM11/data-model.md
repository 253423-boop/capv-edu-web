# Modelo de datos — IM11

## Tablas o artefactos

esquema local del frontend y DTO de la API.

## Criterios

- Claves foráneas explícitas.
- Índices para filtros, relaciones y orden cronológico.
- UNIQUE para evitar duplicados lógicos.
- CHECK cuando MySQL pueda garantizar rangos.
- Bajas lógicas con fecha y estado.
- Auditoría para operaciones administrativas.
- La definición SQL definitiva se ubicará en `data_base/migrations`; este documento es el contrato esperado por el service.
