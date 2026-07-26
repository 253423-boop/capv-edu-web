-- ============================================================================
-- CAPV EDU WEB - DATOS DEMOSTRATIVOS
-- Archivo: 02_datos_demo.sql
-- Motor: MySQL 8.x / Amazon RDS for MySQL
--
-- SOLO PARA DESARROLLO, PRUEBAS O DEMOSTRACIONES.
-- Este script vacia las tablas de capv_edu y carga un escenario reproducible.
-- No debe ejecutarse sobre una base de datos productiva.
-- ============================================================================

SET NAMES utf8mb4 COLLATE utf8mb4_0900_ai_ci;
SET time_zone = '+00:00';
USE capv_edu;

-- --------------------------------------------------------------------------
-- Reinicio de datos. La estructura, vistas y triggers se conservan.
-- --------------------------------------------------------------------------
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE AUDITORIA;
TRUNCATE TABLE HISTORIAL_ESTADOS;
TRUNCATE TABLE PASSWORD_RESET_TOKENS;
TRUNCATE TABLE REFRESH_TOKENS;
TRUNCATE TABLE CALIFICACIONES;
TRUNCATE TABLE CONTROLES_CLASE;
TRUNCATE TABLE MOVIMIENTOS_SALDO;
TRUNCATE TABLE CLASES;
TRUNCATE TABLE DISPONIBILIDADES_DOCENTE;
TRUNCATE TABLE SALDOS_SESION;
TRUNCATE TABLE COMPROBANTES_PAGO;
TRUNCATE TABLE COMPRAS;
TRUNCATE TABLE DATOS_TRANSFERENCIA;
TRUNCATE TABLE PAQUETES;
TRUNCATE TABLE DOCENTE_MATERIA_NIVEL;
TRUNCATE TABLE MATERIA_NIVEL;
TRUNCATE TABLE MATERIAS;
TRUNCATE TABLE NIVELES_ACADEMICOS;
TRUNCATE TABLE DOCENTES;
TRUNCATE TABLE ESTUDIANTES;
TRUNCATE TABLE USUARIOS;
TRUNCATE TABLE ROLES;
SET FOREIGN_KEY_CHECKS = 1;

SET @ahora = UTC_TIMESTAMP(6);
SET @futuro_2_dias_16 = TIMESTAMP(DATE(DATE_ADD(@ahora, INTERVAL 2 DAY)), '16:00:00');
SET @futuro_2_dias_17 = TIMESTAMP(DATE(DATE_ADD(@ahora, INTERVAL 2 DAY)), '17:00:00');
SET @futuro_3_dias_18 = TIMESTAMP(DATE(DATE_ADD(@ahora, INTERVAL 3 DAY)), '18:00:00');
SET @futuro_3_dias_19 = TIMESTAMP(DATE(DATE_ADD(@ahora, INTERVAL 3 DAY)), '19:00:00');
SET @futuro_4_dias_15 = TIMESTAMP(DATE(DATE_ADD(@ahora, INTERVAL 4 DAY)), '15:00:00');
SET @futuro_4_dias_16 = TIMESTAMP(DATE(DATE_ADD(@ahora, INTERVAL 4 DAY)), '16:00:00');
SET @futuro_5_dias_17 = TIMESTAMP(DATE(DATE_ADD(@ahora, INTERVAL 5 DAY)), '17:00:00');
SET @futuro_5_dias_18 = TIMESTAMP(DATE(DATE_ADD(@ahora, INTERVAL 5 DAY)), '18:00:00');
SET @pasado_8_dias_15 = TIMESTAMP(DATE(DATE_SUB(@ahora, INTERVAL 8 DAY)), '15:00:00');
SET @pasado_8_dias_16 = TIMESTAMP(DATE(DATE_SUB(@ahora, INTERVAL 8 DAY)), '16:00:00');
SET @pasado_3_dias_10 = TIMESTAMP(DATE(DATE_SUB(@ahora, INTERVAL 3 DAY)), '10:00:00');
SET @pasado_3_dias_11 = TIMESTAMP(DATE(DATE_SUB(@ahora, INTERVAL 3 DAY)), '11:00:00');

-- --------------------------------------------------------------------------
-- Roles y usuarios.
-- Los hashes son BCrypt con costo 12. Las claves de texto claro aparecen
-- solamente en los tutoriales para facilitar las pruebas locales.
-- --------------------------------------------------------------------------
INSERT INTO ROLES (id, codigo, nombre, descripcion) VALUES
  (1, 'ADMINISTRADOR', 'Administrador', 'Gestion completa de CAPV EDU'),
  (2, 'DOCENTE', 'Docente', 'Gestion de horarios y clases'),
  (3, 'ESTUDIANTE', 'Estudiante', 'Compra paquetes y solicita clases');

INSERT INTO USUARIOS (
  id, rol_id, nombre_completo, correo, contrasena_hash, estado, creado_en
) VALUES
  (1, 1, 'Ana Administradora', 'admin@capvedu.local',
   '$2y$12$lKpfbykis0wx/xdGpxcQGe.bTFtjr4G5DBBE6USuBG5oDbeS7yAYW',
   'activo', @ahora),
  (2, 2, 'Mario Gomez', 'docente@capvedu.local',
   '$2y$12$vHs0lZsE/XKOC857XschlOmkhFgJrvsgnQDlk/8qmpiUmaHfDtM.W',
   'activo', @ahora),
  (3, 2, 'Carla Ruiz', 'carla@capvedu.local',
   '$2y$12$OGX4yDbs4WsX2gCfcW5kfOwEXw6WtKgHUl223PLDjWKy2ikuCHys6',
   'activo', @ahora),
  (4, 3, 'Elena Torres', 'estudiante@capvedu.local',
   '$2y$12$Y95xFbm2q4UiLLCVt.fwZ.2lqlHFumZfJA2A.QoUzMwqTxViUG3j2',
   'activo', @ahora);

INSERT INTO ESTUDIANTES (id, usuario_id, telefono) VALUES
  (1, 4, '9610000000');

INSERT INTO DOCENTES (id, usuario_id, perfil_estudio, biografia) VALUES
  (1, 2, 'Licenciatura en Matematicas y Fisica',
   'Docente de ciencias exactas con experiencia en asesorias personalizadas.'),
  (2, 3, 'Licenciatura en Ensenanza del Ingles y Quimica',
   'Docente enfocada en explicaciones practicas y seguimiento individual.');

-- --------------------------------------------------------------------------
-- Catalogo academico.
-- --------------------------------------------------------------------------
INSERT INTO NIVELES_ACADEMICOS (id, nombre, descripcion) VALUES
  (1, 'Primaria', 'Educacion primaria'),
  (2, 'Secundaria', 'Educacion secundaria'),
  (3, 'Preparatoria', 'Educacion media superior'),
  (4, 'Universidad', 'Educacion superior');

INSERT INTO MATERIAS (id, nombre, descripcion) VALUES
  (1, 'Matematicas', 'Aritmetica, algebra, geometria y calculo'),
  (2, 'Fisica', 'Mecanica, energia, ondas y electricidad'),
  (3, 'Quimica', 'Quimica general, organica e inorganica'),
  (4, 'Ingles', 'Comprension, gramatica y conversacion');

INSERT INTO MATERIA_NIVEL (id, materia_id, nivel_academico_id) VALUES
  (1, 1, 1), (2, 1, 2), (3, 1, 3), (4, 1, 4),
  (5, 2, 2), (6, 2, 3), (7, 2, 4),
  (8, 3, 2), (9, 3, 3), (10, 3, 4),
  (11, 4, 1), (12, 4, 2), (13, 4, 3), (14, 4, 4);

INSERT INTO DOCENTE_MATERIA_NIVEL (id, docente_id, materia_nivel_id) VALUES
  (1, 1, 2),
  (2, 1, 3),
  (3, 1, 5),
  (4, 1, 6),
  (5, 2, 8),
  (6, 2, 9),
  (7, 2, 11),
  (8, 2, 12),
  (9, 2, 13);

-- --------------------------------------------------------------------------
-- Paquetes, transferencia y compras.
-- --------------------------------------------------------------------------
INSERT INTO PAQUETES (
  id, nombre, descripcion, sesiones_incluidas,
  duracion_sesion_minutos, precio, activo
) VALUES
  (1, 'Impulso', 'Paquete inicial de asesorias', 4, 60, 850.00, 1),
  (2, 'Avance', 'Seguimiento academico continuo', 8, 60, 1550.00, 1),
  (3, 'Dominio', 'Plan intensivo personalizado', 12, 60, 2200.00, 1);

INSERT INTO DATOS_TRANSFERENCIA (
  id, banco, beneficiario, clabe, numero_cuenta,
  instrucciones_referencia, vigente, vigente_desde
) VALUES
  (1, 'Banco demostrativo', 'CAPV EDU', '000000000000000000',
   '0000000000', 'Escribir nombre completo y paquete seleccionado', 1, @ahora);

INSERT INTO COMPRAS (
  id, estudiante_id, paquete_id, paquete_nombre_snapshot,
  sesiones_contratadas, duracion_sesion_minutos_snapshot,
  precio_snapshot, estado, seleccionada_en, activada_en, vence_en
) VALUES
  (1, 1, 1, 'Impulso', 4, 60, 850.00, 'aprobada',
   DATE_SUB(@ahora, INTERVAL 10 DAY), DATE_SUB(@ahora, INTERVAL 9 DAY),
   DATE_ADD(@ahora, INTERVAL 90 DAY)),
  (2, 1, 2, 'Avance', 8, 60, 1550.00, 'rechazada',
   DATE_SUB(@ahora, INTERVAL 4 DAY), NULL, NULL);

INSERT INTO COMPROBANTES_PAGO (
  id, compra_id, estudiante_id, storage_key, nombre_original,
  mime_type, tamano_bytes, estado, revisado_por_usuario_id,
  motivo_rechazo, cargado_en, revisado_en
) VALUES
  (1, 1, 1, 'comprobantes/demo/compra-1-aprobado.jpg',
   'comprobante_impulso.jpg', 'image/jpeg', 245760, 'aprobado', 1,
   NULL, DATE_SUB(@ahora, INTERVAL 10 DAY), DATE_SUB(@ahora, INTERVAL 9 DAY)),
  (2, 2, 1, 'comprobantes/demo/compra-2-rechazado.png',
   'captura_incompleta.png', 'image/png', 153600, 'rechazado', 1,
   'La imagen no permite verificar el monto de la transferencia.',
   DATE_SUB(@ahora, INTERVAL 4 DAY), DATE_SUB(@ahora, INTERVAL 3 DAY));

INSERT INTO SALDOS_SESION (
  id, compra_id, estudiante_id, sesiones_asignadas,
  sesiones_consumidas, estado, activado_en, vence_en
) VALUES
  (1, 1, 1, 4, 1, 'activo',
   DATE_SUB(@ahora, INTERVAL 9 DAY), DATE_ADD(@ahora, INTERVAL 90 DAY));

-- --------------------------------------------------------------------------
-- Horarios y clases.
-- Los horarios se calculan de forma relativa para que siempre sean futuros.
-- --------------------------------------------------------------------------
INSERT INTO DISPONIBILIDADES_DOCENTE (
  id, docente_materia_nivel_id, inicio_utc, fin_utc,
  estado, creado_por_usuario_id
) VALUES
  (1, 1, @futuro_2_dias_16, @futuro_2_dias_17, 'disponible', 2),
  (2, 1, @futuro_3_dias_18, @futuro_3_dias_19, 'disponible', 2),
  (3, 4, @futuro_5_dias_17, @futuro_5_dias_18, 'disponible', 2),
  (4, 8, @futuro_4_dias_15, @futuro_4_dias_16, 'disponible', 3);

-- Clase futura confirmada. El trigger marca la disponibilidad 2 como reservada.
INSERT INTO CLASES (
  id, estudiante_id, saldo_sesion_id, disponibilidad_docente_id,
  docente_materia_nivel_id, inicio_programado_utc,
  fin_programado_utc, url_sesion, estado, solicitada_en, respondida_en
) VALUES
  (1, 1, 1, 2, 1, @futuro_3_dias_18, @futuro_3_dias_19, 'https://meet.google.com/capv-edu-demo',
   'confirmada', DATE_SUB(@ahora, INTERVAL 1 DAY), @ahora);

-- Clases historicas sin disponibilidad activa. Esta forma permite conservar
-- registros importados aunque el bloque original ya no exista.
INSERT INTO CLASES (
  id, estudiante_id, saldo_sesion_id, disponibilidad_docente_id,
  docente_materia_nivel_id, inicio_programado_utc,
  fin_programado_utc, inicio_real_utc, fin_real_utc, url_sesion, estado, solicitada_en, respondida_en,
  motivo_rechazo
) VALUES
  (2, 1, 1, NULL, 8, @pasado_8_dias_15, @pasado_8_dias_16, @pasado_8_dias_15, @pasado_8_dias_16, 'https://zoom.us/j/123456789',
   'completada', DATE_SUB(@pasado_8_dias_15, INTERVAL 2 DAY),
   DATE_SUB(@pasado_8_dias_15, INTERVAL 1 DAY), NULL),
  (3, 1, 1, NULL, 3, @pasado_3_dias_10, @pasado_3_dias_11, NULL, NULL,
   NULL, 'rechazada', DATE_SUB(@pasado_3_dias_10, INTERVAL 1 DAY),
   @pasado_3_dias_10, 'El horario ya no se encontraba disponible.');

INSERT INTO CONTROLES_CLASE (
  id, clase_id, estado, iniciada_en, finalizada_en,
  iniciada_por_usuario_id, finalizada_por_usuario_id, notas_docente
) VALUES
  (1, 2, 'finalizada', @pasado_8_dias_15, @pasado_8_dias_16,
    3, 3, 'Se revisaron ejercicios de comprension y gramatica.'),
  (2, 1, 'no_iniciada', NULL, NULL, NULL, NULL, NULL);

INSERT INTO MOVIMIENTOS_SALDO (
  id, saldo_sesion_id, clase_id, tipo, cantidad,
  descripcion, creado_por_usuario_id, creado_en
) VALUES
  (1, 1, NULL, 'asignacion', 4,
   'Sesiones asignadas al aprobar el comprobante de la compra 1.', 1,
   DATE_SUB(@ahora, INTERVAL 9 DAY)),
  (2, 1, 2, 'consumo', -1,
   'Credito descontado al completar la clase 2.', 3,
   @pasado_8_dias_16);

INSERT INTO CALIFICACIONES (
  id, clase_id, estudiante_id, docente_id,
  puntuacion, comentario, creado_en
) VALUES
  (1, 2, 1, 2, 5, 'Explicacion clara y util.',
   DATE_ADD(@pasado_8_dias_16, INTERVAL 10 MINUTE));

-- --------------------------------------------------------------------------
-- Historial y auditoria de ejemplo.
-- --------------------------------------------------------------------------
INSERT INTO HISTORIAL_ESTADOS (
  id, entidad, entidad_id, estado_anterior,
  estado_nuevo, actor_usuario_id, detalle, creado_en
) VALUES
  (1, 'compra', 1, 'en_revision', 'aprobada', 1,
   JSON_OBJECT('comprobante_id', 1), DATE_SUB(@ahora, INTERVAL 9 DAY)),
  (2, 'clase', 1, 'solicitada', 'confirmada', 2,
   JSON_OBJECT('mensaje', 'Clase confirmada por el docente'), @ahora),
  (3, 'clase', 2, 'en_curso', 'completada', 3,
   JSON_OBJECT('saldo_consumido', 1), @pasado_8_dias_16),
  (4, 'comprobante_pago', 2, 'en_revision', 'rechazado', 1,
   JSON_OBJECT('motivo', 'Monto no visible'), DATE_SUB(@ahora, INTERVAL 3 DAY));

INSERT INTO AUDITORIA (
  id, request_id, usuario_id, accion, entidad,
  entidad_id, resultado, direccion_ip, user_agent, detalle, creado_en
) VALUES
  (1, 'demo-request-001', 1, 'APROBAR_COMPROBANTE',
   'comprobante_pago', 1, 'exito', '127.0.0.1',
   'CAPV EDU Demo', JSON_OBJECT('compra_id', 1),
   DATE_SUB(@ahora, INTERVAL 9 DAY)),
   (2, 'demo-request-002', 4, 'CREAR_CLASE',
    'clase', 1, 'exito', '127.0.0.1',
   'CAPV EDU Demo', JSON_OBJECT('disponibilidad_id', 2), @ahora);

-- --------------------------------------------------------------------------
-- Resultado y verificaciones de la carga.
-- --------------------------------------------------------------------------
SELECT 'Datos demo cargados correctamente' AS resultado;

SELECT codigo, nombre FROM ROLES ORDER BY id;
SELECT id, nombre_completo, correo, estado FROM USUARIOS ORDER BY id;
SELECT * FROM VW_DASHBOARD_ADMINISTRADOR;
SELECT * FROM VW_ESTUDIANTES_SALDO_TOTAL;
SELECT * FROM VW_DOCENTES_RESUMEN ORDER BY docente_id;
SELECT * FROM VW_CLASES_POR_ESTADO ORDER BY estado;
