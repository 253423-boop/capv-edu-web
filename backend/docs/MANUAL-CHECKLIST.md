# Lista de verificación manual

## Antes de implementar

- [ ] `.env` no contiene secretos reales en Git.
- [ ] Java 21 y Maven responden en terminal.
- [ ] `mvn clean test` pasa.
- [ ] `/api/v1/health` responde con request ID.
- [ ] OpenAPI contiene la operación que se va a implementar.

## Por endpoint

- [ ] DTO de entrada explícito.
- [ ] Validación de campos y regla de negocio.
- [ ] Autorización por rol y propiedad.
- [ ] SQL parametrizado.
- [ ] Transacción cuando hay varias escrituras.
- [ ] Respuesta y error documentados.
- [ ] Pruebas feliz, 401, 403, 404, 409 y 422.
- [ ] Trazabilidad actualizada.

## Antes de liberar

- [ ] No quedan respuestas 501.
- [ ] `APP_DEMO_AUTH_ENABLED=false`.
- [ ] RDS no es público.
- [ ] S3 no es público.
- [ ] JWT y credenciales vienen de un gestor de secretos.
- [ ] HTTPS y CORS están limitados.
- [ ] Health del balanceador y logs de CloudWatch funcionan.
