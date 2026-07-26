# Casos de prueba — IM11

| ID | Escenario | Entrada | Resultado |
|---|---|---|---|
| CT-IM11-01 | Flujo feliz | DTO válido y rol permitido | 200/201/202/204 y datos correctos |
| CT-IM11-02 | Campo obligatorio | valor vacío | 422 `VALIDACION_FALLIDA` |
| CT-IM11-03 | Sin token | ruta privada | 401 `TOKEN_REQUERIDO` |
| CT-IM11-04 | Rol incorrecto | token válido sin permiso | 403 `ACCESO_DENEGADO` |
| CT-IM11-05 | No encontrado | ID inexistente | 404 |
| CT-IM11-06 | Conflicto | se infringe regla del módulo | 409 y sin cambio persistente |
| CT-IM11-07 | Falla de escritura | excepción durante transacción | rollback completo |
| CT-IM11-08 | Paginación | page y pageSize válidos | metadatos y orden estables |
