# Criterios de aceptación — IM12

- **CA-IM12-01:** Cerrar endpoints pendientes, conectar MySQL/RDS, S3 y desplegar el JAR.
- **CA-IM12-02:** todas las operaciones OpenAPI sin respuestas 501 aparece en OpenAPI y la matriz de endpoints.
- **CA-IM12-03:** se cumplen sin demo auth en producción, secretos externos, HTTPS y observabilidad.
- **CA-IM12-04:** 401 y 403 se diferencian correctamente.
- **CA-IM12-05:** las validaciones devuelven 422 con el campo responsable.
- **CA-IM12-06:** los conflictos no dejan escrituras parciales.
- **CA-IM12-07:** los logs contienen request ID y no contienen secretos.
- **CA-IM12-08:** `mvn clean test` termina correctamente.
