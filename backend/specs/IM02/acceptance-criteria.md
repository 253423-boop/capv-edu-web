# Criterios de aceptación — IM02

- **CA-IM02-01:** Implementar registro de estudiantes, login, refresh, recuperación, logout y control por rol.
- **CA-IM02-02:** `/auth/*`, `/usuarios/me` y `/usuarios/{id}/estado` aparece en OpenAPI y la matriz de endpoints.
- **CA-IM02-03:** se cumplen correo único, contraseña mínima 8, BCrypt, cuenta activa y registro público solo estudiante.
- **CA-IM02-04:** 401 y 403 se diferencian correctamente.
- **CA-IM02-05:** las validaciones devuelven 422 con el campo responsable.
- **CA-IM02-06:** los conflictos no dejan escrituras parciales.
- **CA-IM02-07:** los logs contienen request ID y no contienen secretos.
- **CA-IM02-08:** `mvn clean test` termina correctamente.
