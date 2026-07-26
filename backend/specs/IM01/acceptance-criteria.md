# Criterios de aceptación — IM01

- **CA-IM01-01:** Levantar una API ejecutable con configuración, health, respuestas uniformes, logs y manejo de errores.
- **CA-IM01-02:** GET `/health`, `/health/live`, `/health/ready` aparece en OpenAPI y la matriz de endpoints.
- **CA-IM01-03:** se cumplen request ID, CORS limitado, sin secretos en repositorio y errores sin trazas internas.
- **CA-IM01-04:** 401 y 403 se diferencian correctamente.
- **CA-IM01-05:** las validaciones devuelven 422 con el campo responsable.
- **CA-IM01-06:** los conflictos no dejan escrituras parciales.
- **CA-IM01-07:** los logs contienen request ID y no contienen secretos.
- **CA-IM01-08:** `mvn clean test` termina correctamente.
