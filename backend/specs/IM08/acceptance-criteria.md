# Criterios de aceptación — IM08

- **CA-IM08-01:** Asegurar que todos los flujos y estados del portal estudiante tengan contratos y permisos.
- **CA-IM08-02:** rutas `/estudiantes/me/*`, `/reservas/me`, `/sesiones/me`, `/calificaciones/me` aparece en OpenAPI y la matriz de endpoints.
- **CA-IM08-03:** se cumplen solo datos propios, estados vacíos válidos y respuestas listas para el frontend.
- **CA-IM08-04:** 401 y 403 se diferencian correctamente.
- **CA-IM08-05:** las validaciones devuelven 422 con el campo responsable.
- **CA-IM08-06:** los conflictos no dejan escrituras parciales.
- **CA-IM08-07:** los logs contienen request ID y no contienen secretos.
- **CA-IM08-08:** `mvn clean test` termina correctamente.
