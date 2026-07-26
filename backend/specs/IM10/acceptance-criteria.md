# Criterios de aceptación — IM10

- **CA-IM10-01:** Probar extremo a extremo los 75 estados del PDF contra respuestas reales de la API.
- **CA-IM10-02:** contrato OpenAPI completo aparece en OpenAPI y la matriz de endpoints.
- **CA-IM10-03:** se cumplen cada alerta, modal y estado vacío deriva de una respuesta o estado de dominio definido.
- **CA-IM10-04:** 401 y 403 se diferencian correctamente.
- **CA-IM10-05:** las validaciones devuelven 422 con el campo responsable.
- **CA-IM10-06:** los conflictos no dejan escrituras parciales.
- **CA-IM10-07:** los logs contienen request ID y no contienen secretos.
- **CA-IM10-08:** `mvn clean test` termina correctamente.
