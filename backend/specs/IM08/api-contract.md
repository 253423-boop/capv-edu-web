# Contrato API — IM08

## Operaciones

rutas `/estudiantes/me/*`, `/reservas/me`, `/sesiones/me`, `/calificaciones/me`.

## Cabeceras

- `Content-Type: application/json`, salvo multipart.
- `Authorization: Bearer <token>` en rutas privadas.
- `X-Request-Id` opcional; la API lo genera si falta.

## Respuesta

```json
{
  "success": true,
  "code": "CODIGO_FUNCIONAL",
  "message": "Mensaje comprensible",
  "data": {},
  "errors": {},
  "requestId": "uuid",
  "timestamp": "2026-07-11T18:00:00Z"
}
```

## Errores mínimos

401, 403, 404, 409, 422 y 500; multipart también 413 y 415. Consulta `docs/openapi.yaml`.
