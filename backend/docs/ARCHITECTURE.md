# Arquitectura del backend

## Propósito

La API de CAPV EDU Web conecta el frontend nativo con MySQL y aplica autenticación, autorización y reglas de negocio. El diseño usa capas simples para que un estudiante pueda seguir el flujo completo de una solicitud.

## Capas

1. **Controller**: recibe HTTP, deserializa DTO, valida forma básica y devuelve `ApiResponse`.
2. **Service**: aplica reglas de negocio y coordina transacciones.
3. **Repository**: ejecuta SQL parametrizado y mapea filas.
4. **Model/DTO**: representa entidades internas y contratos externos.
5. **Middleware**: request ID, CORS, JWT y control de roles.
6. **Storage**: abstrae comprobantes en disco local o S3.

## Flujo recomendado

`HTTP -> middleware -> controller -> validator -> service -> repository -> MySQL -> mapper -> ApiResponse`

## Transacciones obligatorias

Deben ser atómicas:

- Aprobar comprobante + activar compra + crear saldo de sesiones.
- Reservar disponibilidad + crear reserva + marcar bloque como reservado.
- Finalizar clase + completar sesión + completar reserva + descontar una sesión.
- Dar de baja lógica a una cuenta preservando referencias históricas.

## Dependencias entre entregas

- `frontend/` consume el contrato de `docs/openapi.yaml`.
- `data_base/` implementará las tablas y migraciones descritas en `docs/data-model.md`.
- Los repositorios JDBC de dominio se implementan después de ejecutar las migraciones de base de datos.
