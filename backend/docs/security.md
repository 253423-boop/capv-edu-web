# Seguridad

## Contraseñas

- BCrypt con costo configurable entre 10 y 14.
- Nunca devolver hash ni contraseña.
- En recuperación, responder de forma neutra exista o no el correo.

## JWT

- Access token corto; refresh token de mayor duración.
- Claims mínimos: `sub`, `email`, `nombre`, `rol`, `tipo`, `iat`, `exp`, `jti`, `iss`.
- El secreto debe tener mínimo 32 caracteres y vivir fuera del repositorio.
- En producción, persistir hash de refresh token para poder revocarlo.

## Autorización

La autorización se comprueba en backend por operación; ocultar botones en frontend no concede seguridad.

## SQL y archivos

- Usar siempre `PreparedStatement`.
- Validar nombre, MIME y tamaño antes de almacenar.
- Generar nombre interno; nunca usar el nombre del usuario como ruta.
- Buckets S3 privados, cifrado en reposo y acceso mediante rol IAM.
- No registrar tokens, contraseñas, datos bancarios completos ni contenido del archivo.

## HTTP

- CORS limitado a orígenes configurados.
- `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY` y `Cache-Control: no-store`.
- HTTPS obligatorio fuera de local.
