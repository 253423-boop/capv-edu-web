# Criterios de aceptación — IM05

- **CA-IM05-01:** Gestionar oferta, selección, compra pendiente, archivo y revisión de pagos.
- **CA-IM05-02:** `/paquetes`, `/datos-transferencia`, `/comprobantes` aparece en OpenAPI y la matriz de endpoints.
- **CA-IM05-03:** se cumplen snapshot de compra, JPG/PNG <=5 MB, aprobación atómica y recarga tras rechazo.
- **CA-IM05-04:** 401 y 403 se diferencian correctamente.
- **CA-IM05-05:** las validaciones devuelven 422 con el campo responsable.
- **CA-IM05-06:** los conflictos no dejan escrituras parciales.
- **CA-IM05-07:** los logs contienen request ID y no contienen secretos.
- **CA-IM05-08:** `mvn clean test` termina correctamente.
