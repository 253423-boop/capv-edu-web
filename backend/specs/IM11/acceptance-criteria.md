# Criterios de aceptación — IM11

- **CA-IM11-01:** Mantener equivalencia semántica entre LocalStorageRepository y ApiRepository del frontend.
- **CA-IM11-02:** todos los repositorios definidos por el frontend aparece en OpenAPI y la matriz de endpoints.
- **CA-IM11-03:** se cumplen mismos campos, estados, orden y errores comprensibles.
- **CA-IM11-04:** 401 y 403 se diferencian correctamente.
- **CA-IM11-05:** las validaciones devuelven 422 con el campo responsable.
- **CA-IM11-06:** los conflictos no dejan escrituras parciales.
- **CA-IM11-07:** los logs contienen request ID y no contienen secretos.
- **CA-IM11-08:** `mvn clean test` termina correctamente.
