# Criterios de aceptación — IM04

- **CA-IM04-01:** Administrar perfiles, asignaciones académicas, activación, desactivación y baja lógica.
- **CA-IM04-02:** `/estudiantes`, `/docentes` y `/usuarios/{id}/estado` aparece en OpenAPI y la matriz de endpoints.
- **CA-IM04-03:** se cumplen solo administrador crea docentes; baja lógica preserva historial.
- **CA-IM04-04:** 401 y 403 se diferencian correctamente.
- **CA-IM04-05:** las validaciones devuelven 422 con el campo responsable.
- **CA-IM04-06:** los conflictos no dejan escrituras parciales.
- **CA-IM04-07:** los logs contienen request ID y no contienen secretos.
- **CA-IM04-08:** `mvn clean test` termina correctamente.
