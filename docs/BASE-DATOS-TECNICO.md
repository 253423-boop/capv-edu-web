# CAPV EDU: Documento Tecnico de Base de Datos

## Indice
1. Introduccion y arquitectura
2. Archivos SQL y orden
3. Tablas y relaciones
4. Integridad, indices, vistas y triggers
5. Normalizacion y seguridad
6. Conexion con backend
7. AWS verificable
8. Flujo de datos
9. Limites comprobables
10. Glosario
11. 50 preguntas tecnicas

## 1. Introduccion y arquitectura
La base de datos definida para CAPV EDU es MySQL 8.x/Amazon RDS for MySQL, usa InnoDB, `utf8mb4`, colacion `utf8mb4_0900_ai_ci` y UTC. La base se llama `capv_edu`. Un sistema relacional guarda entidades en tablas y las conecta mediante llaves foraneas (FK), evitando duplicar datos y protegiendo relaciones.

```text
ROLES -> USUARIOS -> ESTUDIANTES/DOCENTES
MATERIAS <-> MATERIA_NIVEL <-> NIVELES_ACADEMICOS
DOCENTES <-> DOCENTE_MATERIA_NIVEL -> DISPONIBILIDADES_DOCENTE -> CLASES
ESTUDIANTES -> COMPRAS -> SALDOS_SESION -> CLASES/MOVIMIENTOS_SALDO
COMPRAS -> COMPROBANTES_PAGO
CLASES -> CONTROLES_CLASE/CALIFICACIONES
```

## 2. Archivos SQL y orden de ejecucion
| Archivo | Proposito |
|---|---|
| `data_base/01_estructura.sql` | Recrea esquema: elimina vistas/triggers/tablas y crea estructura, restricciones, triggers y vistas. |
| `data_base/02_datos_demo.sql` | Trunca tablas y carga datos demo; es destructivo. |
| `data_base/03_url_sesion_clases.sql` | Agrega condicionalmente `CLASES.url_sesion`; un rebuild actual ya contiene la columna. |
| `data_base/TUTORIAL-LOCAL.md` | Guia local. |
| `data_base/TUTORIAL-AWS.md` | Guia y recomendaciones AWS/RDS. |

Las tablas usan PK `BIGINT UNSIGNED AUTO_INCREMENT` e InnoDB. No se encontro Flyway, Liquibase ni otro motor de migraciones.

## 3. Diccionario resumido de tablas
### Identidad
| Tabla | Proposito, columnas clave y cardinalidad |
|---|---|
| `ROLES` | Catalogo de roles: `codigo` unico, nombre, activo. Un rol 1:N usuarios. |
| `USUARIOS` | Cuenta comun: `rol_id`, nombre, correo, `correo_normalizado` generado unico, hash, estado, baja logica. Un usuario 0..1 estudiante o docente. |
| `ESTUDIANTES` | Perfil de estudiante con `usuario_id` unico. Estudiante 1:N compras, clases, recibos y calificaciones. |
| `DOCENTES` | Perfil docente con `usuario_id` unico, estudio y biografia. Docente 1:N asignaciones/calificaciones. |

### Catalogo academico
| Tabla | Proposito |
|---|---|
| `NIVELES_ACADEMICOS` | Nivel, descripcion, activo, baja logica y nombre activo normalizado unico. |
| `MATERIAS` | Materia, descripcion, activa y nombre activo normalizado unico. |
| `MATERIA_NIVEL` | Tabla puente N:M entre materia y nivel; UQ `(materia_id,nivel_academico_id)`. |
| `DOCENTE_MATERIA_NIVEL` | Tabla puente que asigna una competencia materia-nivel a docente; UQ `(docente_id,materia_nivel_id)`. |

### Comercial y pagos
| Tabla | Proposito |
|---|---|
| `PAQUETES` | Oferta: sesiones, duracion, precio, activo y baja logica. |
| `DATOS_TRANSFERENCIA` | Banco, beneficiario, CLABE, cuenta y vigencia; restriccion generada permite un dato vigente. |
| `COMPRAS` | Paquete elegido por estudiante; conserva snapshots de nombre, sesiones, duracion y precio historicos. |
| `COMPROBANTES_PAGO` | Metadata de archivo: storage key, MIME, tamano, estado y revision. Un comprobante en revision por compra. |
| `SALDOS_SESION` | Creditos de una compra; disponible es columna generada `asignadas-consumidas`. |

### Horarios, clases y calificaciones
| Tabla | Proposito |
|---|---|
| `DISPONIBILIDADES_DOCENTE` | Bloque UTC para competencia docente, inicio/fin/estado. |
| `CLASES` | Reserva/sesion: estudiante, saldo, disponibilidad, competencia, fechas, estado, URL y notas. |
| `CONTROLES_CLASE` | Inicio/final de una clase; UQ `clase_id`. |
| `MOVIMIENTOS_SALDO` | Movimientos de credito, incluyendo consumo por clase. |
| `CALIFICACIONES` | Puntuacion 1..5/comentario para una clase; UQ `clase_id`. |

### Seguridad y auditoria
| Tabla | Proposito |
|---|---|
| `REFRESH_TOKENS` | Hash, expiracion, revocacion, IP y user-agent. |
| `PASSWORD_RESET_TOKENS` | Hash y uso/expiracion de recuperacion. |
| `HISTORIAL_ESTADOS` | Historial polimorfico por entidad/id; actor con FK. |
| `AUDITORIA` | Evento con request ID, actor, entidad, resultado, IP y JSON detalle. |

Fuente principal: `data_base/01_estructura.sql:86-708`.

## 4. Relaciones y cardinalidades
```text
ROLES 1--N USUARIOS
USUARIOS 1--0..1 ESTUDIANTES
USUARIOS 1--0..1 DOCENTES
MATERIAS N--M NIVELES_ACADEMICOS (MATERIA_NIVEL)
DOCENTES N--M MATERIA_NIVEL (DOCENTE_MATERIA_NIVEL)
ESTUDIANTES 1--N COMPRAS  N--1 PAQUETES
COMPRAS 1--0..1 SALDOS_SESION
COMPRAS 1--N COMPROBANTES_PAGO
SALDOS_SESION 1--N CLASES
DISPONIBILIDADES_DOCENTE 1--N CLASES historicas
CLASES 1--0..1 CONTROLES_CLASE y 1--0..1 CALIFICACIONES
```
Las FK son principalmente `RESTRICT`; esto impide borrar un padre que conserva registros relacionados.

## 5. Integridad e indices
### Restricciones
- `CHECK`: estado de usuario, compra, recibo y clase; precios/sesiones; CLABE de 18 digitos; puntuacion 1..5; inicio menor que fin.
- `UNIQUE`: correo normalizado, perfil por usuario, materia-nivel, competencia docente, clase/calificacion y tokens hash.
- Columnas generadas: correo/nombre normalizado activo, una transferencia vigente, saldo disponible, disponibilidad ocupada y comprobante en revision.

### Indices
Hay indices para filtros frecuentes: usuario por rol/estado, compra por estudiante/estado, recibos por estado/fecha, saldo por estudiante/estado, disponibilidad por competencia/fecha, clases por estudiante/estado y competencia/fecha, calificaciones por docente/fecha y auditoria por entidad/fecha.

Un indice acelera busquedas y joins; cuesta espacio y trabajo extra al insertar/actualizar. En CAPV EDU se usan donde los listados y reportes consultan estados, fechas y dueños.

## 6. Triggers y vistas
### Triggers (8)
- Disponibilidad antes de insertar/actualizar: valida futuro, competencia activa, traslape y ausencia de clase activa.
- Clase antes/despues: copia datos de disponibilidad, evita reemplazarla y sincroniza estado de disponibilidad.
- Calificacion antes de insertar/actualizar: solo clase completada y estudiante/docente coherentes.

### Vistas (13)
`VW_DOCENTES_RESUMEN`, demanda por materia/nivel, horarios solicitados, clases por docente, docentes mejor calificados, paquetes seleccionados, comprobantes/clases por estado, clases por periodo, saldo total estudiante y dashboard administrador.

Una vista es una consulta guardada: simplifica reportes y evita repetir joins. Fuente: `01_estructura.sql:947-1069`.

## 7. Normalizacion
- **1FN:** columnas atomicas; no hay listas de materias dentro de una columna, se usan tablas puente.
- **2FN:** relaciones N:M usan `MATERIA_NIVEL` y `DOCENTE_MATERIA_NIVEL`; atributos dependen de la entidad correcta.
- **3FN:** identidad comun se centraliza en `USUARIOS`; perfiles se separan. Roles son catalogo separado.

Excepciones intencionales: `COMPRAS` guarda snapshots de paquete para preservar historial; `SALDOS_SESION.sesiones_disponibles` es generada. `HISTORIAL_ESTADOS`/`AUDITORIA` son polimorficas y `entidad_id` no puede tener FK convencional a todas las entidades.

No fue posible comprobar esta información dentro del código fuente del proyecto.

## 8. Conexion con backend y SQL
`AppConfig` lee `DB_URL`, `DB_USER`, `DB_PASSWORD`, pool max/min y timeout. `DatabaseConfig` crea `HikariDataSource` con MySQL/JDBC, UTF-8 y UTC. Si `DB_PASSWORD` esta vacio, `AppServices` selecciona repositorios InMemory.

JDBC usa `PreparedStatement`; valores no se concatenan directamente. Flujos como alta de estudiante, reemplazo de asignaciones, reserva y control de clase usan transacciones, rollback y en reservas `FOR UPDATE` para proteger disponibilidad/saldo.

Ejemplo conceptual de reserva:
```text
API -> ReservationService -> JdbcReservationRepository
-> bloquea saldo y disponibilidad
-> crea CLASES
-> restricciones/triggers validan
-> commit o rollback
```

### Operaciones comprobables por modulo
| Modulo | Repository JDBC | Tablas consultadas o modificadas | Relacion con API |
|---|---|---|---|
| Autenticacion | `JdbcUserRepository`, `JdbcRefreshTokenRepository`, `JdbcPasswordResetTokenRepository` | `USUARIOS`, `ROLES`, `ESTUDIANTES`, `DOCENTES`, `REFRESH_TOKENS`, `PASSWORD_RESET_TOKENS` | login, registro, refresh, logout y recuperacion |
| Catalogo | `JdbcAcademicRepository` | `NIVELES_ACADEMICOS`, `MATERIAS`, `MATERIA_NIVEL` | `/niveles` y `/materias` |
| Docentes | `JdbcTeacherRepository` | `DOCENTES`, `DOCENTE_MATERIA_NIVEL`, `MATERIA_NIVEL`, `CALIFICACIONES` | `/docentes` |
| Paquetes y compras | `JdbcPackageRepository` | `PAQUETES`, `COMPRAS`, `SALDOS_SESION`, `ESTUDIANTES` | `/paquetes` y compras del estudiante |
| Comprobantes | `JdbcReceiptRepository` | `COMPROBANTES_PAGO`, con joins a `COMPRAS`, usuarios y estudiantes | `/comprobantes` |
| Horarios y clases | `JdbcAvailabilityRepository`, `JdbcReservationRepository` | `DISPONIBILIDADES_DOCENTE`, `CLASES`, `SALDOS_SESION`, `CONTROLES_CLASE`, `MOVIMIENTOS_SALDO` | disponibilidades, `/clases` y control de clase |
| Calificaciones y reportes | `JdbcGradeRepository`, `JdbcReportRepository` | `CALIFICACIONES`, `CLASES`, vistas `VW_*` y tablas operativas | `/calificaciones` y `/reportes/*` |

### Diferencias entre estructura y codigo JDBC
- `COMPROBANTES_PAGO` define `revisado_por_usuario_id`, pero `JdbcReceiptRepository.updateStatus()` actualiza estado, motivo y fecha, sin guardar el revisor.
- La aprobacion de un comprobante ocurre en llamadas separadas de `ReceiptService.reviewReceipt()`: actualiza saldo/compra y despues comprobante. El codigo no muestra una transaccion JDBC que cubra las tres operaciones.
- `CLASES` permite `motivo_rechazo` y `cancelada_por_usuario_id`; `JdbcReservationRepository.updateStatus()` no actualiza esas columnas.
- `HISTORIAL_ESTADOS` y `AUDITORIA` existen en el esquema y datos demo, pero no se encontro un repository JDBC que los lea o escriba.
- `JdbcAvailabilityRepository.create()` toma la primera asignacion activa `DOCENTE_MATERIA_NIVEL` del docente; el esquema permite varias competencias, pero la solicitud no escoge una de forma explicita.

Estas diferencias deben explicarse como implementacion actual, no como comportamiento supuesto.

## 9. Datos demo
`02_datos_demo.sql` crea 3 roles, 4 usuarios, perfiles, 4 niveles, 4 materias, 14 mapeos, 3 paquetes, transferencia, compras, recibos, saldo, disponibilidades, clases, controles, movimientos, calificacion, historial y auditoria. Trunca tablas antes de insertar; solo debe usarse en desarrollo.

## 10. Limites comprobables
Los scripts SQL definen estructura, restricciones, datos demostrativos y una migracion condicional; no contienen evidencia de una instancia concreta, permisos operativos, copias de seguridad ni ejecucion de migraciones.

No fue posible comprobar esta información dentro del código fuente del proyecto.

## 11. Glosario
| Termino | Explicacion |
|---|---|
| PK | Identificador unico de cada fila. |
| FK | Columna que apunta a PK de otra tabla. |
| Cardinalidad | Cuantas filas se relacionan: 1:N o N:M. |
| InnoDB | Motor MySQL con transacciones y FK. |
| Indice | Estructura para buscar mas rapido. |
| Trigger | Codigo SQL automatico ante insert/update. |
| Vista | Consulta SQL guardada como tabla virtual. |
| Normalizacion | Organizacion para reducir duplicados/anomalias. |
| Constraint | Regla de validez aplicada por base de datos. |
| Transaccion | Grupo de cambios que se confirma o revierte completo. |

## 12. 50 preguntas tecnicas con respuestas
1. **Que motor usa?** InnoDB.
2. **Que DB crea?** `capv_edu`.
3. **Que charset usa?** `utf8mb4`.
4. **Que es una PK?** Identificador unico de fila.
5. **Que es FK?** Referencia a una tabla padre.
6. **Que tabla almacena cuentas?** `USUARIOS`.
7. **Que tabla almacena roles?** `ROLES`.
8. **Como se evita correo duplicado?** `correo_normalizado` unico.
9. **Que perfiles separa?** `ESTUDIANTES` y `DOCENTES`.
10. **Que relacion hay materia-nivel?** N:M mediante `MATERIA_NIVEL`.
11. **Que asigna docente a competencia?** `DOCENTE_MATERIA_NIVEL`.
12. **Que vende sesiones?** `PAQUETES`.
13. **Que conserva precio historico?** `COMPRAS.precio_snapshot`.
14. **Que guarda transferencia?** `DATOS_TRANSFERENCIA`.
15. **Que valida CLABE?** CHECK de 18 digitos.
16. **Que guarda metadata de recibo?** `COMPROBANTES_PAGO`.
17. **Se guarda archivo como BLOB?** No se evidencia BLOB; usa storage key.
18. **Que tabla guarda creditos?** `SALDOS_SESION`.
19. **Como calcula disponibles?** Columna generada.
20. **Que tabla guarda horario?** `DISPONIBILIDADES_DOCENTE`.
21. **Que tabla guarda reserva/clase?** `CLASES`.
22. **Que evita doble ocupacion?** Unique generado de disponibilidad activa.
23. **Que controla inicio/final?** `CONTROLES_CLASE`.
24. **Que registra consumo?** `MOVIMIENTOS_SALDO`.
25. **Que guarda estrellas?** `CALIFICACIONES`.
26. **Rango de puntuacion?** 1 a 5.
27. **Que guarda refresh tokens?** `REFRESH_TOKENS`.
28. **Que guarda recuperacion?** `PASSWORD_RESET_TOKENS`.
29. **Que guarda auditoria?** `AUDITORIA`.
30. **Que guarda historial generico?** `HISTORIAL_ESTADOS`.
31. **Que es CHECK?** Regla de valor permitido.
32. **Que es UNIQUE?** Regla de no repeticion.
33. **Que es indice?** Acelerador de consulta.
34. **Que es trigger?** Regla SQL automatica.
35. **Cuantos triggers crea?** Ocho.
36. **Cuantas vistas crea?** Trece.
37. **Que vista da dashboard admin?** `VW_DASHBOARD_ADMINISTRADOR`.
38. **Que vista resume docentes?** `VW_DOCENTES_RESUMEN`.
39. **Que normaliza identidad?** Separar usuarios de perfiles.
40. **Que denormalizacion es intencional?** Snapshots de compras.
41. **Que script recrea todo?** `01_estructura.sql`.
42. **Que script carga demo?** `02_datos_demo.sql`.
43. **Que script agrega URL clase?** `03_url_sesion_clases.sql`.
44. **Que hace seed antes de insertar?** TRUNCATE de tablas.
45. **Que selecciona JDBC?** `DB_PASSWORD` no vacio.
46. **Que pool usa Java?** HikariCP.
47. **Que evita inyeccion SQL?** PreparedStatement.
48. **Que protege reserva concurrente?** Transaccion y `FOR UPDATE`.
49. **Que no se comprobo?** No fue posible comprobar esta información dentro del código fuente del proyecto.
50. **Como explicarlo?** "El esquema separa identidad, catalogo, pagos y clases; FK, checks, triggers e indices mantienen consistencia".
