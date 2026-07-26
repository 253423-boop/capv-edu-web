# Criterios de aceptación — IM06

- **CA-IM06-01:** Publicar bloques futuros, evitar traslapes y gestionar reservas con concurrencia segura.
- **CA-IM06-02:** `/disponibilidades`, `/reservas` y `/sesiones` aparece en OpenAPI y la matriz de endpoints.
- **CA-IM06-03:** se cumplen sin traslapes, bloque único, paquete activo, saldo disponible y máquina de estados.
- **CA-IM06-04:** 401 y 403 se diferencian correctamente.
- **CA-IM06-05:** las validaciones devuelven 422 con el campo responsable.
- **CA-IM06-06:** los conflictos no dejan escrituras parciales.
- **CA-IM06-07:** los logs contienen request ID y no contienen secretos.
- **CA-IM06-08:** `mvn clean test` termina correctamente.
