# Reglas de negocio — IM02

1. correo único, contraseña mínima 8, BCrypt, cuenta activa y registro público solo estudiante.
2. Una validación del frontend nunca sustituye la validación del backend.
3. Los registros históricos no se eliminan físicamente cuando estén relacionados con pagos, reservas, sesiones o calificaciones.
4. Fechas y horas se almacenan en UTC; la zona de visualización pertenece al cliente.
5. Los cambios relevantes generan auditoría con actor, acción, entidad, identificador y fecha.
6. Ante concurrencia, la base de datos y la transacción son la fuente definitiva de verdad.
