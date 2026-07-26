# Criterios de aceptación — IM03

- **CA-IM03-01:** Implementar niveles, materias, relaciones y métricas del dashboard.
- **CA-IM03-02:** `/niveles`, `/materias` y `/reportes/dashboard` aparece en OpenAPI y la matriz de endpoints.
- **CA-IM03-03:** se cumplen nombres únicos normalizados, relación N:M y métricas calculadas.
- **CA-IM03-04:** 401 y 403 se diferencian correctamente.
- **CA-IM03-05:** las validaciones devuelven 422 con el campo responsable.
- **CA-IM03-06:** los conflictos no dejan escrituras parciales.
- **CA-IM03-07:** los logs contienen request ID y no contienen secretos.
- **CA-IM03-08:** `mvn clean test` termina correctamente.
