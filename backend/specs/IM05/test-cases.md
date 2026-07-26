# Casos de prueba — IM05

| ID | Escenario | Entrada | Resultado |
|---|---|---|---|
| CT-IM05-01 | Flujo feliz | DTO válido y rol permitido | 200/201/202/204 y datos correctos |
| CT-IM05-02 | Campo obligatorio | valor vacío | 422 `VALIDACION_FALLIDA` |
| CT-IM05-03 | Sin token | ruta privada | 401 `TOKEN_REQUERIDO` |
| CT-IM05-04 | Rol incorrecto | token válido sin permiso | 403 `ACCESO_DENEGADO` |
| CT-IM05-05 | No encontrado | ID inexistente | 404 |
| CT-IM05-06 | Conflicto | se infringe regla del módulo | 409 y sin cambio persistente |
| CT-IM05-07 | Falla de escritura | excepción durante transacción | rollback completo |
| CT-IM05-08 | Paginación | page y pageSize válidos | metadatos y orden estables |
