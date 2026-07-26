# Criterios de aceptación — IM09

- **CA-IM09-01:** Asegurar disponibilidad, reservas, control de clase, sesiones y calificaciones propias.
- **CA-IM09-02:** rutas `/docentes/me/*`, `/reservas/me`, `/sesiones/me`, `/calificaciones/me` aparece en OpenAPI y la matriz de endpoints.
- **CA-IM09-03:** se cumplen solo bloques y clases propias; aceptación/rechazo restringido al docente asignado.
- **CA-IM09-04:** 401 y 403 se diferencian correctamente.
- **CA-IM09-05:** las validaciones devuelven 422 con el campo responsable.
- **CA-IM09-06:** los conflictos no dejan escrituras parciales.
- **CA-IM09-07:** los logs contienen request ID y no contienen secretos.
- **CA-IM09-08:** `mvn clean test` termina correctamente.
