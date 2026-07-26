# Criterios de aceptación — IM07

- **CA-IM07-01:** Iniciar/finalizar sesiones, descontar crédito, calificar y generar reportes reales.
- **CA-IM07-02:** `/sesiones/reserva/*`, `/calificaciones` y `/reportes/*` aparece en OpenAPI y la matriz de endpoints.
- **CA-IM07-03:** se cumplen inicio solo aceptada, fin solo en curso, descuento al completar y una calificación 1–5.
- **CA-IM07-04:** 401 y 403 se diferencian correctamente.
- **CA-IM07-05:** las validaciones devuelven 422 con el campo responsable.
- **CA-IM07-06:** los conflictos no dejan escrituras parciales.
- **CA-IM07-07:** los logs contienen request ID y no contienen secretos.
- **CA-IM07-08:** `mvn clean test` termina correctamente.
