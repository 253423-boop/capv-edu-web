# Estrategia de pruebas

## Unitarias

- validadores de correo, contraseña y archivo;
- reglas de disponibilidad y traslape;
- transiciones de reserva;
- inicio/finalización de clase;
- calificación;
- emisión y verificación JWT.

## Integración

- repositorios contra una base de prueba;
- restricciones de correo único y disponibilidad única;
- transacciones de aprobación, reserva y finalización;
- subida local y S3 mediante adaptador simulado.

## API

- 200/201/202/204 esperados;
- 401 sin token, 403 por rol, 404, 409, 422 y 500;
- formato uniforme de respuestas;
- paginación y filtros;
- multipart de comprobantes.

## Criterio de salida

`mvn clean test` debe terminar sin fallos y `mvn clean package` debe producir `target/capv-edu-backend.jar`.
