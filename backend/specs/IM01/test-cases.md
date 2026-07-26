# Casos de prueba — IM01

| ID | Escenario | Entrada | Resultado |
|---|---|---|---|
| CT-IM01-01 | Flujo feliz | DTO válido y rol permitido | 200/201/202/204 y datos correctos |
| CT-IM01-02 | Campo obligatorio | valor vacío | 422 `VALIDACION_FALLIDA` |
| CT-IM01-03 | Sin token | ruta privada | 401 `TOKEN_REQUERIDO` |
| CT-IM01-04 | Rol incorrecto | token válido sin permiso | 403 `ACCESO_DENEGADO` |
| CT-IM01-05 | No encontrado | ID inexistente | 404 |
| CT-IM01-06 | Conflicto | se infringe regla del módulo | 409 y sin cambio persistente |
| CT-IM01-07 | Falla de escritura | excepción durante transacción | rollback completo |
| CT-IM01-08 | Paginación | page y pageSize válidos | metadatos y orden estables |
