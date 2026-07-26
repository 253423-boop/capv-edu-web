# Ejemplos de respuesta

## Éxito

```json
{
  "success": true,
  "code": "SESION_INICIADA",
  "message": "Inicio de sesión correcto.",
  "data": {
    "tokenType": "Bearer",
    "accessToken": "ey...",
    "expiresInSeconds": 1800,
    "refreshToken": "ey...",
    "usuario": {
      "userId": 1,
      "email": "admin@capvedu.local",
      "displayName": "Ana Administradora",
      "role": "ADMINISTRADOR"
    }
  },
  "errors": {},
  "requestId": "b672db2c-5dde-4f3a-9c77-94ab25d46691",
  "timestamp": "2026-07-11T18:00:00Z"
}
```

## Validación

```json
{
  "success": false,
  "code": "VALIDACION_FALLIDA",
  "message": "Revisa los campos enviados.",
  "data": null,
  "errors": {
    "correo": "Correo electrónico inválido"
  },
  "requestId": "0ea70c1c-9070-4556-ae34-896ec7af0a4a",
  "timestamp": "2026-07-11T18:00:00Z"
}
```

## Conflicto

```json
{
  "success": false,
  "code": "DISPONIBILIDAD_OCUPADA",
  "message": "El horario ya no está disponible.",
  "data": null,
  "errors": {},
  "requestId": "78fe034f-f9dd-451e-8d7b-19fa130c96c8",
  "timestamp": "2026-07-11T18:00:00Z"
}
```
