# Catálogo de errores

| HTTP | Código | Uso |
|---:|---|---|
| 400 | `SOLICITUD_INVALIDA` | JSON ilegible o parámetro mal formado |
| 401 | `TOKEN_REQUERIDO` | falta Bearer token |
| 401 | `TOKEN_INVALIDO` | token inválido o expirado |
| 401 | `CREDENCIALES_INVALIDAS` | correo o contraseña incorrectos |
| 403 | `ACCESO_DENEGADO` | rol sin permiso |
| 404 | `RECURSO_NO_ENCONTRADO` | entidad o ruta inexistente |
| 409 | `CORREO_YA_REGISTRADO` | correo duplicado |
| 409 | `PAQUETE_NO_ACTIVO` | reserva sin paquete activo |
| 409 | `SIN_SESIONES_DISPONIBLES` | saldo agotado |
| 409 | `DISPONIBILIDAD_OCUPADA` | doble reserva |
| 409 | `HORARIO_TRASLAPADO` | disponibilidad superpuesta |
| 409 | `TRANSICION_INVALIDA` | cambio de estado no permitido |
| 413 | `TAMANO_COMPROBANTE_INVALIDO` | archivo mayor a 5 MB |
| 415 | `FORMATO_COMPROBANTE_INVALIDO` | MIME/extensión no permitidos |
| 422 | `VALIDACION_FALLIDA` | campos con errores |
| 500 | `ERROR_INTERNO` | fallo no controlado |
| 501 | `ENDPOINT_EN_IMPLEMENTACION` | contrato registrado, módulo pendiente |
| 503 | `BASE_DATOS_NO_DISPONIBLE` | MySQL/RDS no responde |

Los errores incluyen `requestId`; los detalles internos solo se escriben en logs.
