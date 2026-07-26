# Requisitos — IM02

- **REQ-IM02-01:** Implementar registro de estudiantes, login, refresh, recuperación, logout y control por rol.
- **REQ-IM02-02:** Los datos afectados serán: usuarios, roles, refresh_tokens y password_reset_tokens.
- **REQ-IM02-03:** El contrato cubrirá `/auth/*`, `/usuarios/me` y `/usuarios/{id}/estado`.
- **REQ-IM02-04:** Se aplicarán estas reglas: correo único, contraseña mínima 8, BCrypt, cuenta activa y registro público solo estudiante.
- **REQ-IM02-05:** Todas las entradas se validarán en controller y service; las consultas usarán parámetros.
- **REQ-IM02-06:** Toda respuesta usará `ApiResponse`, `requestId` y códigos de error del catálogo.
- **REQ-IM02-07:** Las operaciones protegidas comprobarán JWT y rol antes de acceder al service.
- **REQ-IM02-08:** Las operaciones con más de una escritura serán transaccionales y tendrán prueba de rollback.
