# Casos de prueba — IM00

| ID | Escenario | Entrada | Resultado |
|---|---|---|---|
| CT-IM00-01 | Flujo feliz | DTO válido y rol permitido | 200/201/202/204 y datos correctos |
| CT-IM00-02 | Campo obligatorio | valor vacío | 422 `VALIDACION_FALLIDA` |
| CT-IM00-03 | Sin token | ruta privada | 401 `TOKEN_REQUERIDO` |
| CT-IM00-04 | Rol incorrecto | token válido sin permiso | 403 `ACCESO_DENEGADO` |
| CT-IM00-05 | No encontrado | ID inexistente | 404 |
| CT-IM00-06 | Conflicto | se infringe regla del módulo | 409 y sin cambio persistente |
| CT-IM00-07 | Falla de escritura | excepción durante transacción | rollback completo |
| CT-IM00-08 | Paginación | page y pageSize válidos | metadatos y orden estables |
