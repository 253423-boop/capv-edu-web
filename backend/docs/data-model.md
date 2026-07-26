# Modelo de datos esperado por la API

La futura entrega `data_base/` debe implementar al menos estas tablas. Los nombres están homologados.

| Tabla | Propósito | Restricciones principales |
|---|---|---|
| `roles` | Catálogo de roles | nombre único |
| `usuarios` | Identidad y acceso | correo normalizado único, hash BCrypt, estado |
| `estudiantes` | Perfil del estudiante | `usuario_id` único |
| `docentes` | Perfil del docente | `usuario_id` único |
| `niveles` | Catálogo académico | nombre normalizado único por registro activo |
| `materias` | Catálogo de materias | nombre normalizado único por registro activo |
| `materia_nivel` | Relación N:M | par único |
| `docente_materia_nivel` | Competencias docentes | terna única |
| `paquetes` | Oferta comercial | sesiones > 0, precio >= 0 |
| `datos_transferencia` | Cuenta bancaria visible | solo una configuración vigente |
| `compras` | Snapshot de selección | estado, precio, sesiones contratadas |
| `comprobantes` | Metadatos de archivo | storage key, MIME, tamaño, estado |
| `saldos_sesion` | Créditos del estudiante | disponibles >= 0 |
| `disponibilidades` | Bloques del docente | inicio < fin, sin solapamiento lógico |
| `reservas` | Asignación estudiante–bloque | disponibilidad única mientras esté ocupada |
| `sesiones` | Ejecución de clase | una por reserva |
| `calificaciones` | Evaluación | sesión única, puntuación 1–5 |
| `refresh_tokens` | Revocación de sesión | hash único, expiración |
| `password_reset_tokens` | Recuperación | hash, expiración, uso único |
| `auditoria` | Eventos relevantes | actor, acción, entidad, fecha |

## Convenciones

- Claves primarias `BIGINT UNSIGNED AUTO_INCREMENT`.
- Fechas en UTC con `DATETIME(6)`.
- Bajas lógicas con `eliminado_en` y estados explícitos.
- Montos `DECIMAL(10,2)`.
- Índices por estados, fechas, relaciones y campos usados en reportes.
