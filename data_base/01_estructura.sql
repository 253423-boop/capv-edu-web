-- ============================================================================
-- CAPV EDU WEB - ESTRUCTURA DE BASE DE DATOS
-- Archivo: 01_estructura.sql
-- Motor: MySQL 8.x / Amazon RDS for MySQL
-- Codificacion: utf8mb4
-- Zona horaria de la aplicacion: UTC
--
-- ADVERTENCIA:
-- Este script reconstruye por completo el esquema capv_edu. Antes de ejecutarlo
-- sobre una base con informacion importante, crea un respaldo.
-- ============================================================================

SET NAMES utf8mb4 COLLATE utf8mb4_0900_ai_ci;
SET time_zone = '+00:00';

CREATE DATABASE IF NOT EXISTS capv_edu
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE capv_edu;

-- --------------------------------------------------------------------------
-- Limpieza controlada para permitir recrear el esquema durante desarrollo.
-- --------------------------------------------------------------------------
SET FOREIGN_KEY_CHECKS = 0;

DROP VIEW IF EXISTS VW_DASHBOARD_ADMINISTRADOR;
DROP VIEW IF EXISTS VW_ESTUDIANTES_SALDO_TOTAL;
DROP VIEW IF EXISTS VW_CLASES_POR_PERIODO;
DROP VIEW IF EXISTS VW_CLASES_POR_ESTADO;
DROP VIEW IF EXISTS VW_COMPROBANTES_POR_ESTADO;
DROP VIEW IF EXISTS VW_PAQUETES_MAS_SELECCIONADOS;
DROP VIEW IF EXISTS VW_DOCENTES_MEJOR_CALIFICADOS;
DROP VIEW IF EXISTS VW_CLASES_COMPLETADAS_POR_DOCENTE;
DROP VIEW IF EXISTS VW_HORARIOS_MAS_SOLICITADOS;
DROP VIEW IF EXISTS VW_DEMANDA_POR_NIVEL;
DROP VIEW IF EXISTS VW_DEMANDA_POR_MATERIA;
DROP VIEW IF EXISTS VW_DOCENTES_RESUMEN;
DROP VIEW IF EXISTS VW_SESIONES_POR_PERIODO;
DROP VIEW IF EXISTS VW_RESERVAS_POR_ESTADO;
DROP VIEW IF EXISTS VW_SESIONES_COMPLETADAS_POR_DOCENTE;

DROP TRIGGER IF EXISTS trg_calificaciones_bi;
DROP TRIGGER IF EXISTS trg_calificaciones_bu;
DROP TRIGGER IF EXISTS trg_clases_au;
DROP TRIGGER IF EXISTS trg_clases_ai;
DROP TRIGGER IF EXISTS trg_clases_bu;
DROP TRIGGER IF EXISTS trg_clases_bi;
DROP TRIGGER IF EXISTS trg_reservas_au;
DROP TRIGGER IF EXISTS trg_reservas_ai;
DROP TRIGGER IF EXISTS trg_reservas_bi;
DROP TRIGGER IF EXISTS trg_disponibilidades_bu;
DROP TRIGGER IF EXISTS trg_disponibilidades_bi;

DROP TABLE IF EXISTS AUDITORIA;
DROP TABLE IF EXISTS HISTORIAL_ESTADOS;
DROP TABLE IF EXISTS PASSWORD_RESET_TOKENS;
DROP TABLE IF EXISTS REFRESH_TOKENS;
DROP TABLE IF EXISTS CALIFICACIONES;
DROP TABLE IF EXISTS CONTROLES_CLASE;
DROP TABLE IF EXISTS MOVIMIENTOS_SALDO;
DROP TABLE IF EXISTS SESIONES;
DROP TABLE IF EXISTS RESERVAS;
DROP TABLE IF EXISTS CLASES;
DROP TABLE IF EXISTS DISPONIBILIDADES_DOCENTE;
DROP TABLE IF EXISTS SALDOS_SESION;
DROP TABLE IF EXISTS COMPROBANTES_PAGO;
DROP TABLE IF EXISTS COMPRAS;
DROP TABLE IF EXISTS DATOS_TRANSFERENCIA;
DROP TABLE IF EXISTS PAQUETES;
DROP TABLE IF EXISTS DOCENTE_MATERIA_NIVEL;
DROP TABLE IF EXISTS MATERIA_NIVEL;
DROP TABLE IF EXISTS MATERIAS;
DROP TABLE IF EXISTS NIVELES_ACADEMICOS;
DROP TABLE IF EXISTS DOCENTES;
DROP TABLE IF EXISTS ESTUDIANTES;
DROP TABLE IF EXISTS USUARIOS;
DROP TABLE IF EXISTS ROLES;

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================================
-- SEGURIDAD E IDENTIDAD
-- ============================================================================

CREATE TABLE ROLES (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  codigo VARCHAR(30) NOT NULL,
  nombre VARCHAR(80) NOT NULL,
  descripcion VARCHAR(255) NULL,
  activo TINYINT(1) NOT NULL DEFAULT 1,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT uq_roles_codigo UNIQUE (codigo),
  CONSTRAINT chk_roles_activo CHECK (activo IN (0, 1))
) ENGINE=InnoDB;

CREATE TABLE USUARIOS (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  rol_id BIGINT UNSIGNED NOT NULL,
  nombre_completo VARCHAR(150) NOT NULL,
  correo VARCHAR(190) NOT NULL,
  correo_normalizado VARCHAR(190)
    GENERATED ALWAYS AS (LOWER(TRIM(correo))) STORED,
  contrasena_hash VARCHAR(100) NOT NULL,
  estado VARCHAR(20) NOT NULL DEFAULT 'activo',
  ultimo_acceso_en DATETIME(6) NULL,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  eliminado_en DATETIME(6) NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_usuarios_rol
    FOREIGN KEY (rol_id) REFERENCES ROLES(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT uq_usuarios_correo_normalizado UNIQUE (correo_normalizado),
  CONSTRAINT chk_usuarios_estado
    CHECK (estado IN ('activo', 'inactivo', 'baja')),
  CONSTRAINT chk_usuarios_nombre
    CHECK (CHAR_LENGTH(TRIM(nombre_completo)) >= 3),
  CONSTRAINT chk_usuarios_hash
    CHECK (CHAR_LENGTH(contrasena_hash) >= 59),
  INDEX idx_usuarios_rol_estado (rol_id, estado),
  INDEX idx_usuarios_creado_en (creado_en)
) ENGINE=InnoDB;

CREATE TABLE ESTUDIANTES (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  usuario_id BIGINT UNSIGNED NOT NULL,
  telefono VARCHAR(30) NULL,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  eliminado_en DATETIME(6) NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_estudiantes_usuario
    FOREIGN KEY (usuario_id) REFERENCES USUARIOS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT uq_estudiantes_usuario UNIQUE (usuario_id),
  INDEX idx_estudiantes_eliminado_en (eliminado_en)
) ENGINE=InnoDB;

CREATE TABLE DOCENTES (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  usuario_id BIGINT UNSIGNED NOT NULL,
  perfil_estudio VARCHAR(255) NULL,
  biografia TEXT NULL,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  eliminado_en DATETIME(6) NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_docentes_usuario
    FOREIGN KEY (usuario_id) REFERENCES USUARIOS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT uq_docentes_usuario UNIQUE (usuario_id),
  INDEX idx_docentes_eliminado_en (eliminado_en)
) ENGINE=InnoDB;

-- ============================================================================
-- CATALOGO ACADEMICO
-- ============================================================================

CREATE TABLE NIVELES_ACADEMICOS (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(120) NOT NULL,
  descripcion VARCHAR(255) NULL,
  activo TINYINT(1) NOT NULL DEFAULT 1,
  nombre_activo_normalizado VARCHAR(120)
    GENERATED ALWAYS AS (
      CASE WHEN eliminado_en IS NULL THEN LOWER(TRIM(nombre)) ELSE NULL END
    ) STORED,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  eliminado_en DATETIME(6) NULL,
  PRIMARY KEY (id),
  CONSTRAINT uq_niveles_nombre_activo UNIQUE (nombre_activo_normalizado),
  CONSTRAINT chk_niveles_activo CHECK (activo IN (0, 1)),
  CONSTRAINT chk_niveles_nombre CHECK (CHAR_LENGTH(TRIM(nombre)) >= 2),
  INDEX idx_niveles_estado (activo, eliminado_en)
) ENGINE=InnoDB;

CREATE TABLE MATERIAS (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(120) NOT NULL,
  descripcion VARCHAR(255) NULL,
  activa TINYINT(1) NOT NULL DEFAULT 1,
  nombre_activo_normalizado VARCHAR(120)
    GENERATED ALWAYS AS (
      CASE WHEN eliminado_en IS NULL THEN LOWER(TRIM(nombre)) ELSE NULL END
    ) STORED,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  eliminado_en DATETIME(6) NULL,
  PRIMARY KEY (id),
  CONSTRAINT uq_materias_nombre_activo UNIQUE (nombre_activo_normalizado),
  CONSTRAINT chk_materias_activa CHECK (activa IN (0, 1)),
  CONSTRAINT chk_materias_nombre CHECK (CHAR_LENGTH(TRIM(nombre)) >= 2),
  INDEX idx_materias_estado (activa, eliminado_en)
) ENGINE=InnoDB;

CREATE TABLE MATERIA_NIVEL (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  materia_id BIGINT UNSIGNED NOT NULL,
  nivel_academico_id BIGINT UNSIGNED NOT NULL,
  activo TINYINT(1) NOT NULL DEFAULT 1,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_materia_nivel_materia
    FOREIGN KEY (materia_id) REFERENCES MATERIAS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_materia_nivel_nivel
    FOREIGN KEY (nivel_academico_id) REFERENCES NIVELES_ACADEMICOS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT uq_materia_nivel UNIQUE (materia_id, nivel_academico_id),
  CONSTRAINT chk_materia_nivel_activo CHECK (activo IN (0, 1)),
  INDEX idx_materia_nivel_nivel (nivel_academico_id, activo)
) ENGINE=InnoDB;

CREATE TABLE DOCENTE_MATERIA_NIVEL (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  docente_id BIGINT UNSIGNED NOT NULL,
  materia_nivel_id BIGINT UNSIGNED NOT NULL,
  activo TINYINT(1) NOT NULL DEFAULT 1,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_docente_materia_nivel_docente
    FOREIGN KEY (docente_id) REFERENCES DOCENTES(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_docente_materia_nivel_materia_nivel
    FOREIGN KEY (materia_nivel_id) REFERENCES MATERIA_NIVEL(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT uq_docente_materia_nivel UNIQUE (docente_id, materia_nivel_id),
  CONSTRAINT chk_docente_materia_nivel_activo CHECK (activo IN (0, 1)),
  INDEX idx_docente_materia_nivel_activo (docente_id, activo),
  INDEX idx_docente_materia_nivel_materia (materia_nivel_id, activo)
) ENGINE=InnoDB;

-- ============================================================================
-- PAQUETES, COMPRAS Y COMPROBANTES
-- ============================================================================

CREATE TABLE PAQUETES (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(120) NOT NULL,
  descripcion TEXT NOT NULL,
  sesiones_incluidas INT UNSIGNED NOT NULL,
  duracion_sesion_minutos INT UNSIGNED NOT NULL,
  precio DECIMAL(10,2) NOT NULL,
  activo TINYINT(1) NOT NULL DEFAULT 1,
  nombre_activo_normalizado VARCHAR(120)
    GENERATED ALWAYS AS (
      CASE WHEN eliminado_en IS NULL THEN LOWER(TRIM(nombre)) ELSE NULL END
    ) STORED,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  eliminado_en DATETIME(6) NULL,
  PRIMARY KEY (id),
  CONSTRAINT uq_paquetes_nombre_activo UNIQUE (nombre_activo_normalizado),
  CONSTRAINT chk_paquetes_sesiones CHECK (sesiones_incluidas > 0),
  CONSTRAINT chk_paquetes_duracion CHECK (duracion_sesion_minutos > 0),
  CONSTRAINT chk_paquetes_precio CHECK (precio >= 0),
  CONSTRAINT chk_paquetes_activo CHECK (activo IN (0, 1)),
  INDEX idx_paquetes_estado (activo, eliminado_en)
) ENGINE=InnoDB;

CREATE TABLE DATOS_TRANSFERENCIA (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  banco VARCHAR(120) NOT NULL,
  beneficiario VARCHAR(180) NOT NULL,
  clabe CHAR(18) NOT NULL,
  numero_cuenta VARCHAR(30) NULL,
  instrucciones_referencia VARCHAR(255) NULL,
  vigente TINYINT(1) NOT NULL DEFAULT 1,
  vigente_unica TINYINT
    GENERATED ALWAYS AS (
      CASE WHEN vigente = 1 AND eliminado_en IS NULL THEN 1 ELSE NULL END
    ) STORED,
  vigente_desde DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  vigente_hasta DATETIME(6) NULL,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  eliminado_en DATETIME(6) NULL,
  PRIMARY KEY (id),
  CONSTRAINT uq_datos_transferencia_vigente UNIQUE (vigente_unica),
  CONSTRAINT chk_datos_transferencia_vigente CHECK (vigente IN (0, 1)),
  CONSTRAINT chk_datos_transferencia_clabe
    CHECK (clabe REGEXP '^[0-9]{18}$'),
  CONSTRAINT chk_datos_transferencia_fechas
    CHECK (vigente_hasta IS NULL OR vigente_hasta > vigente_desde)
) ENGINE=InnoDB;

CREATE TABLE COMPRAS (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  estudiante_id BIGINT UNSIGNED NOT NULL,
  paquete_id BIGINT UNSIGNED NOT NULL,
  paquete_nombre_snapshot VARCHAR(120) NOT NULL,
  sesiones_contratadas INT UNSIGNED NOT NULL,
  duracion_sesion_minutos_snapshot INT UNSIGNED NOT NULL,
  precio_snapshot DECIMAL(10,2) NOT NULL,
  estado VARCHAR(30) NOT NULL DEFAULT 'pendiente_comprobante',
  seleccionada_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  activada_en DATETIME(6) NULL,
  rechazada_en DATETIME(6) NULL,
  vence_en DATETIME(6) NULL,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_compras_estudiante
    FOREIGN KEY (estudiante_id) REFERENCES ESTUDIANTES(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_compras_paquete
    FOREIGN KEY (paquete_id) REFERENCES PAQUETES(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT chk_compras_estado CHECK (
    estado IN (
      'pendiente_comprobante', 'en_revision', 'aprobada',
      'rechazada', 'cancelada', 'agotada'
    )
  ),
  CONSTRAINT chk_compras_sesiones CHECK (sesiones_contratadas > 0),
  CONSTRAINT chk_compras_duracion CHECK (duracion_sesion_minutos_snapshot > 0),
  CONSTRAINT chk_compras_precio CHECK (precio_snapshot >= 0),
  INDEX idx_compras_estudiante_estado (estudiante_id, estado),
  INDEX idx_compras_paquete_fecha (paquete_id, seleccionada_en),
  INDEX idx_compras_estado_fecha (estado, seleccionada_en)
) ENGINE=InnoDB;

CREATE TABLE COMPROBANTES_PAGO (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  compra_id BIGINT UNSIGNED NOT NULL,
  estudiante_id BIGINT UNSIGNED NOT NULL,
  storage_key VARCHAR(512) NOT NULL,
  nombre_original VARCHAR(255) NOT NULL,
  mime_type VARCHAR(50) NOT NULL,
  tamano_bytes BIGINT UNSIGNED NOT NULL,
  estado VARCHAR(20) NOT NULL DEFAULT 'en_revision',
  revisado_por_usuario_id BIGINT UNSIGNED NULL,
  motivo_rechazo VARCHAR(500) NULL,
  cargado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  revisado_en DATETIME(6) NULL,
  compra_en_revision_id BIGINT UNSIGNED
    GENERATED ALWAYS AS (
      CASE WHEN estado = 'en_revision' THEN compra_id ELSE NULL END
    ) STORED,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_comprobantes_compra
    FOREIGN KEY (compra_id) REFERENCES COMPRAS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_comprobantes_estudiante
    FOREIGN KEY (estudiante_id) REFERENCES ESTUDIANTES(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_comprobantes_revisor
    FOREIGN KEY (revisado_por_usuario_id) REFERENCES USUARIOS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT uq_comprobantes_compra_en_revision UNIQUE (compra_en_revision_id),
  CONSTRAINT chk_comprobantes_estado
    CHECK (estado IN ('en_revision', 'aprobado', 'rechazado')),
  CONSTRAINT chk_comprobantes_mime
    CHECK (mime_type IN ('image/jpeg', 'image/png')),
  CONSTRAINT chk_comprobantes_tamano
    CHECK (tamano_bytes > 0 AND tamano_bytes <= 5242880),
  CONSTRAINT chk_comprobantes_revision CHECK (
    (estado = 'en_revision' AND revisado_en IS NULL)
    OR
    (estado IN ('aprobado', 'rechazado') AND revisado_en IS NOT NULL)
  ),
  INDEX idx_comprobantes_estado_fecha (estado, cargado_en),
  INDEX idx_comprobantes_estudiante (estudiante_id, cargado_en)
) ENGINE=InnoDB;

CREATE TABLE SALDOS_SESION (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  compra_id BIGINT UNSIGNED NOT NULL,
  estudiante_id BIGINT UNSIGNED NOT NULL,
  sesiones_asignadas INT UNSIGNED NOT NULL,
  sesiones_consumidas INT UNSIGNED NOT NULL DEFAULT 0,
  sesiones_disponibles INT
    GENERATED ALWAYS AS (
      CAST(sesiones_asignadas AS SIGNED)
      - CAST(sesiones_consumidas AS SIGNED)
    ) STORED,
  estado VARCHAR(20) NOT NULL DEFAULT 'activo',
  activado_en DATETIME(6)
    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  vence_en DATETIME(6) NULL,
  creado_en DATETIME(6)
    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6)
    NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_saldos_compra
    FOREIGN KEY (compra_id)
    REFERENCES COMPRAS(id)
    ON UPDATE RESTRICT
    ON DELETE RESTRICT,
  CONSTRAINT fk_saldos_estudiante
    FOREIGN KEY (estudiante_id)
    REFERENCES ESTUDIANTES(id)
    ON UPDATE RESTRICT
    ON DELETE RESTRICT,
  CONSTRAINT uq_saldos_compra
    UNIQUE (compra_id),
  CONSTRAINT uq_saldos_id_estudiante
    UNIQUE (id, estudiante_id),
  CONSTRAINT chk_saldos_cantidades
    CHECK (
      sesiones_asignadas > 0
      AND sesiones_consumidas <= sesiones_asignadas
    ),
  CONSTRAINT chk_saldos_estado
    CHECK (
      estado IN (
        'activo',
        'agotado',
        'vencido',
        'cancelado'
      )
    ),
  INDEX idx_saldos_estudiante_estado (
    estudiante_id,
    estado
  ),
  INDEX idx_saldos_vencimiento (
    vence_en
  )
) ENGINE=InnoDB;

-- ============================================================================
-- DISPONIBILIDAD Y CLASES
-- ============================================================================

CREATE TABLE DISPONIBILIDADES_DOCENTE (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  docente_materia_nivel_id BIGINT UNSIGNED NOT NULL,
  inicio_utc DATETIME(6) NOT NULL,
  fin_utc DATETIME(6) NOT NULL,
  estado VARCHAR(20) NOT NULL DEFAULT 'disponible',
  creado_por_usuario_id BIGINT UNSIGNED NOT NULL,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  eliminado_en DATETIME(6) NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_disponibilidades_competencia
    FOREIGN KEY (docente_materia_nivel_id) REFERENCES DOCENTE_MATERIA_NIVEL(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_disponibilidades_creador
    FOREIGN KEY (creado_por_usuario_id) REFERENCES USUARIOS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT uq_disponibilidades_bloque UNIQUE (
    docente_materia_nivel_id, inicio_utc, fin_utc
  ),
  CONSTRAINT chk_disponibilidades_fechas CHECK (inicio_utc < fin_utc),
  CONSTRAINT chk_disponibilidades_estado CHECK (
    estado IN ('disponible', 'reservada', 'consumida', 'bloqueada', 'cancelada')
  ),
  INDEX idx_disponibilidades_busqueda (
    docente_materia_nivel_id, estado, inicio_utc
  ),
  INDEX idx_disponibilidades_periodo (inicio_utc, fin_utc),
  INDEX idx_disponibilidades_eliminado (eliminado_en)
) ENGINE=InnoDB;

CREATE TABLE CLASES (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  estudiante_id BIGINT UNSIGNED NOT NULL,
  saldo_sesion_id BIGINT UNSIGNED NOT NULL,
  disponibilidad_docente_id BIGINT UNSIGNED NULL,
  docente_materia_nivel_id BIGINT UNSIGNED NOT NULL,
  inicio_programado_utc DATETIME(6) NOT NULL,
  fin_programado_utc DATETIME(6) NOT NULL,
  inicio_real_utc DATETIME(6) NULL,
  fin_real_utc DATETIME(6) NULL,
  estado VARCHAR(20) NOT NULL DEFAULT 'solicitada',
  solicitada_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  respondida_en DATETIME(6) NULL,
  motivo_rechazo VARCHAR(500) NULL,
  cancelada_por_usuario_id BIGINT UNSIGNED NULL,
  url_sesion VARCHAR(2048) NULL,
  observaciones TEXT NULL,
  disponibilidad_ocupada_id BIGINT UNSIGNED
    GENERATED ALWAYS AS (
      CASE
        WHEN disponibilidad_docente_id IS NOT NULL
         AND estado IN ('solicitada', 'confirmada', 'en_curso')
        THEN disponibilidad_docente_id
        ELSE NULL
      END
    ) STORED,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_clases_estudiante
    FOREIGN KEY (estudiante_id) REFERENCES ESTUDIANTES(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_clases_saldo_estudiante
    FOREIGN KEY (saldo_sesion_id, estudiante_id)
    REFERENCES SALDOS_SESION(id, estudiante_id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_clases_disponibilidad
    FOREIGN KEY (disponibilidad_docente_id) REFERENCES DISPONIBILIDADES_DOCENTE(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_clases_competencia
    FOREIGN KEY (docente_materia_nivel_id) REFERENCES DOCENTE_MATERIA_NIVEL(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_clases_cancelada_por
    FOREIGN KEY (cancelada_por_usuario_id) REFERENCES USUARIOS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT uq_clases_disponibilidad_ocupada
    UNIQUE (disponibilidad_ocupada_id),
  CONSTRAINT chk_clases_fechas
    CHECK (inicio_programado_utc < fin_programado_utc),
  CONSTRAINT chk_clases_estado CHECK (
    estado IN (
      'solicitada', 'confirmada', 'rechazada', 'cancelada',
      'en_curso', 'completada', 'no_asistio'
    )
  ),
  INDEX idx_clases_estudiante_estado (estudiante_id, estado),
  INDEX idx_clases_competencia_fecha (
    docente_materia_nivel_id, inicio_programado_utc
  ),
  INDEX idx_clases_estado_fecha (estado, inicio_programado_utc)
) ENGINE=InnoDB;

CREATE TABLE CONTROLES_CLASE (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  clase_id BIGINT UNSIGNED NOT NULL,
  estado VARCHAR(20) NOT NULL DEFAULT 'no_iniciada',
  iniciada_en DATETIME(6) NULL,
  finalizada_en DATETIME(6) NULL,
  iniciada_por_usuario_id BIGINT UNSIGNED NULL,
  finalizada_por_usuario_id BIGINT UNSIGNED NULL,
  notas_docente TEXT NULL,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_controles_clase
    FOREIGN KEY (clase_id) REFERENCES CLASES(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_controles_iniciada_por
    FOREIGN KEY (iniciada_por_usuario_id) REFERENCES USUARIOS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_controles_finalizada_por
    FOREIGN KEY (finalizada_por_usuario_id) REFERENCES USUARIOS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT uq_controles_clase UNIQUE (clase_id),
  CONSTRAINT chk_controles_estado
    CHECK (estado IN ('no_iniciada', 'en_curso', 'finalizada')),
  CONSTRAINT chk_controles_fechas CHECK (
    finalizada_en IS NULL
    OR (iniciada_en IS NOT NULL AND finalizada_en >= iniciada_en)
  )
) ENGINE=InnoDB;

CREATE TABLE MOVIMIENTOS_SALDO (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  saldo_sesion_id BIGINT UNSIGNED NOT NULL,
  clase_id BIGINT UNSIGNED NULL,
  tipo VARCHAR(20) NOT NULL,
  cantidad INT NOT NULL,
  descripcion VARCHAR(255) NULL,
  clase_consumida_id BIGINT UNSIGNED
    GENERATED ALWAYS AS (
      CASE WHEN tipo = 'consumo' THEN clase_id ELSE NULL END
    ) STORED,
  creado_por_usuario_id BIGINT UNSIGNED NULL,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_movimientos_saldo
    FOREIGN KEY (saldo_sesion_id) REFERENCES SALDOS_SESION(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_movimientos_clase
    FOREIGN KEY (clase_id) REFERENCES CLASES(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_movimientos_creador
    FOREIGN KEY (creado_por_usuario_id) REFERENCES USUARIOS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT uq_movimientos_consumo_clase UNIQUE (clase_consumida_id),
  CONSTRAINT chk_movimientos_tipo
    CHECK (tipo IN ('asignacion', 'consumo', 'reposicion', 'ajuste')),
  CONSTRAINT chk_movimientos_cantidad CHECK (cantidad <> 0),
  INDEX idx_movimientos_saldo_fecha (saldo_sesion_id, creado_en)
) ENGINE=InnoDB;

CREATE TABLE CALIFICACIONES (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  clase_id BIGINT UNSIGNED NOT NULL,
  estudiante_id BIGINT UNSIGNED NOT NULL,
  docente_id BIGINT UNSIGNED NOT NULL,
  puntuacion TINYINT UNSIGNED NOT NULL,
  comentario VARCHAR(1000) NULL,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
    ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_calificaciones_clase
    FOREIGN KEY (clase_id) REFERENCES CLASES(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_calificaciones_estudiante
    FOREIGN KEY (estudiante_id) REFERENCES ESTUDIANTES(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT fk_calificaciones_docente
    FOREIGN KEY (docente_id) REFERENCES DOCENTES(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT uq_calificaciones_clase UNIQUE (clase_id),
  CONSTRAINT chk_calificaciones_puntuacion CHECK (puntuacion BETWEEN 1 AND 5),
  INDEX idx_calificaciones_docente_fecha (docente_id, creado_en),
  INDEX idx_calificaciones_estudiante (estudiante_id, creado_en)
) ENGINE=InnoDB;

-- ============================================================================
-- TOKENS, HISTORIAL Y AUDITORIA
-- ============================================================================

CREATE TABLE REFRESH_TOKENS (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  usuario_id BIGINT UNSIGNED NOT NULL,
  token_hash CHAR(64) NOT NULL,
  expira_en DATETIME(6) NOT NULL,
  revocado_en DATETIME(6) NULL,
  ip_creacion VARCHAR(45) NULL,
  user_agent VARCHAR(500) NULL,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_refresh_tokens_usuario
    FOREIGN KEY (usuario_id) REFERENCES USUARIOS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT uq_refresh_tokens_hash UNIQUE (token_hash),
  CONSTRAINT chk_refresh_tokens_expiracion CHECK (expira_en > creado_en),
  INDEX idx_refresh_tokens_usuario (usuario_id, expira_en),
  INDEX idx_refresh_tokens_revocado (revocado_en)
) ENGINE=InnoDB;

CREATE TABLE PASSWORD_RESET_TOKENS (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  usuario_id BIGINT UNSIGNED NOT NULL,
  token_hash CHAR(64) NOT NULL,
  expira_en DATETIME(6) NOT NULL,
  usado_en DATETIME(6) NULL,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_password_reset_usuario
    FOREIGN KEY (usuario_id) REFERENCES USUARIOS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT uq_password_reset_hash UNIQUE (token_hash),
  CONSTRAINT chk_password_reset_expiracion CHECK (expira_en > creado_en),
  INDEX idx_password_reset_usuario (usuario_id, expira_en),
  INDEX idx_password_reset_usado (usado_en)
) ENGINE=InnoDB;

CREATE TABLE HISTORIAL_ESTADOS (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  entidad VARCHAR(50) NOT NULL,
  entidad_id BIGINT UNSIGNED NOT NULL,
  estado_anterior VARCHAR(50) NULL,
  estado_nuevo VARCHAR(50) NOT NULL,
  actor_usuario_id BIGINT UNSIGNED NULL,
  detalle JSON NULL,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_historial_actor
    FOREIGN KEY (actor_usuario_id) REFERENCES USUARIOS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  INDEX idx_historial_entidad (entidad, entidad_id, creado_en),
  INDEX idx_historial_actor (actor_usuario_id, creado_en)
) ENGINE=InnoDB;

CREATE TABLE AUDITORIA (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  request_id VARCHAR(64) NULL,
  usuario_id BIGINT UNSIGNED NULL,
  accion VARCHAR(100) NOT NULL,
  entidad VARCHAR(50) NULL,
  entidad_id BIGINT UNSIGNED NULL,
  resultado VARCHAR(20) NOT NULL DEFAULT 'exito',
  direccion_ip VARCHAR(45) NULL,
  user_agent VARCHAR(500) NULL,
  detalle JSON NULL,
  creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_auditoria_usuario
    FOREIGN KEY (usuario_id) REFERENCES USUARIOS(id)
    ON UPDATE RESTRICT ON DELETE RESTRICT,
  CONSTRAINT chk_auditoria_resultado
    CHECK (resultado IN ('exito', 'error', 'denegado')),
  INDEX idx_auditoria_usuario_fecha (usuario_id, creado_en),
  INDEX idx_auditoria_entidad (entidad, entidad_id, creado_en),
  INDEX idx_auditoria_request (request_id)
) ENGINE=InnoDB;

-- ============================================================================
-- TRIGGERS DE INTEGRIDAD
-- Las reglas de concurrencia tambien deben validarse desde el backend usando
-- transacciones. Los triggers agregan una segunda barrera de seguridad.
-- ============================================================================

DELIMITER $$

CREATE TRIGGER trg_disponibilidades_bi
BEFORE INSERT ON DISPONIBILIDADES_DOCENTE
FOR EACH ROW
BEGIN
  DECLARE v_docente_id BIGINT UNSIGNED;
  DECLARE v_conflictos INT DEFAULT 0;

  IF NEW.inicio_utc <= UTC_TIMESTAMP(6) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'La disponibilidad debe iniciar en una fecha futura';
  END IF;

  SELECT docente_id
    INTO v_docente_id
  FROM DOCENTE_MATERIA_NIVEL
  WHERE id = NEW.docente_materia_nivel_id
    AND activo = 1;

  IF v_docente_id IS NULL THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'La competencia docente seleccionada no esta activa';
  END IF;

  SELECT COUNT(*)
    INTO v_conflictos
  FROM DISPONIBILIDADES_DOCENTE d
  INNER JOIN DOCENTE_MATERIA_NIVEL dmn
    ON dmn.id = d.docente_materia_nivel_id
  WHERE dmn.docente_id = v_docente_id
    AND d.eliminado_en IS NULL
    AND d.estado IN ('disponible', 'reservada')
    AND NEW.inicio_utc < d.fin_utc
    AND NEW.fin_utc > d.inicio_utc;

  IF v_conflictos > 0 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'El horario se traslapa con otra disponibilidad del docente';
  END IF;
END$$

CREATE TRIGGER trg_disponibilidades_bu
BEFORE UPDATE ON DISPONIBILIDADES_DOCENTE
FOR EACH ROW
BEGIN
  DECLARE v_docente_id BIGINT UNSIGNED;
  DECLARE v_conflictos INT DEFAULT 0;
  DECLARE v_clases_activas INT DEFAULT 0;

  IF NEW.inicio_utc <> OLD.inicio_utc
     OR NEW.fin_utc <> OLD.fin_utc
     OR NEW.docente_materia_nivel_id <> OLD.docente_materia_nivel_id THEN

    IF NEW.inicio_utc <= UTC_TIMESTAMP(6) THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'La disponibilidad modificada debe iniciar en una fecha futura';
    END IF;

    SELECT docente_id
      INTO v_docente_id
    FROM DOCENTE_MATERIA_NIVEL
    WHERE id = NEW.docente_materia_nivel_id
      AND activo = 1;

    IF v_docente_id IS NULL THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'La competencia docente seleccionada no esta activa';
    END IF;

    SELECT COUNT(*)
      INTO v_conflictos
    FROM DISPONIBILIDADES_DOCENTE d
    INNER JOIN DOCENTE_MATERIA_NIVEL dmn
      ON dmn.id = d.docente_materia_nivel_id
    WHERE d.id <> OLD.id
      AND dmn.docente_id = v_docente_id
      AND d.eliminado_en IS NULL
      AND d.estado IN ('disponible', 'reservada')
      AND NEW.inicio_utc < d.fin_utc
      AND NEW.fin_utc > d.inicio_utc;

    IF v_conflictos > 0 THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'El horario se traslapa con otra disponibilidad del docente';
    END IF;
  END IF;

  IF NEW.eliminado_en IS NOT NULL OR NEW.estado = 'cancelada' THEN
    SELECT COUNT(*)
      INTO v_clases_activas
    FROM CLASES r
    WHERE r.disponibilidad_docente_id = OLD.id
      AND r.estado IN ('solicitada', 'confirmada', 'en_curso');

    IF v_clases_activas > 0 THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'No se puede eliminar una disponibilidad con clase activa';
    END IF;
  END IF;
END$$

CREATE TRIGGER trg_clases_bi
BEFORE INSERT ON CLASES
FOR EACH ROW
BEGIN
  DECLARE v_competencia_id BIGINT UNSIGNED;
  DECLARE v_inicio DATETIME(6);
  DECLARE v_fin DATETIME(6);
  DECLARE v_estado VARCHAR(20);

  IF NEW.disponibilidad_docente_id IS NOT NULL THEN
    SELECT docente_materia_nivel_id, inicio_utc, fin_utc, estado
      INTO v_competencia_id, v_inicio, v_fin, v_estado
    FROM DISPONIBILIDADES_DOCENTE
    WHERE id = NEW.disponibilidad_docente_id
      AND eliminado_en IS NULL;

    IF v_estado <> 'disponible' THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'La disponibilidad seleccionada ya no esta libre';
    END IF;

    SET NEW.docente_materia_nivel_id = v_competencia_id;
    SET NEW.inicio_programado_utc = v_inicio;
    SET NEW.fin_programado_utc = v_fin;
  END IF;
END$$

CREATE TRIGGER trg_clases_bu
BEFORE UPDATE ON CLASES
FOR EACH ROW
BEGIN
  IF NOT (NEW.disponibilidad_docente_id <=> OLD.disponibilidad_docente_id) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'No se puede cambiar la disponibilidad de una clase existente';
  END IF;
END$$

CREATE TRIGGER trg_clases_ai
AFTER INSERT ON CLASES
FOR EACH ROW
BEGIN
  IF NEW.disponibilidad_docente_id IS NOT NULL
     AND NEW.estado IN ('solicitada', 'confirmada', 'en_curso') THEN
    UPDATE DISPONIBILIDADES_DOCENTE
    SET estado = 'reservada'
    WHERE id = NEW.disponibilidad_docente_id;
  END IF;
END$$

CREATE TRIGGER trg_clases_au
AFTER UPDATE ON CLASES
FOR EACH ROW
BEGIN
  IF NEW.disponibilidad_docente_id IS NOT NULL
     AND NEW.estado <> OLD.estado THEN
    IF NEW.estado IN ('rechazada', 'cancelada') THEN
      UPDATE DISPONIBILIDADES_DOCENTE
      SET estado = 'disponible'
      WHERE id = NEW.disponibilidad_docente_id;
    ELSEIF NEW.estado IN ('completada', 'no_asistio') THEN
      UPDATE DISPONIBILIDADES_DOCENTE
      SET estado = 'consumida'
      WHERE id = NEW.disponibilidad_docente_id;
    ELSEIF NEW.estado IN ('solicitada', 'confirmada', 'en_curso') THEN
      UPDATE DISPONIBILIDADES_DOCENTE
      SET estado = 'reservada'
      WHERE id = NEW.disponibilidad_docente_id;
    END IF;
  END IF;
END$$

CREATE TRIGGER trg_calificaciones_bi
BEFORE INSERT ON CALIFICACIONES
FOR EACH ROW
BEGIN
  DECLARE v_estado_clase VARCHAR(20);
  DECLARE v_estudiante_id BIGINT UNSIGNED;
  DECLARE v_docente_id BIGINT UNSIGNED;

  SELECT c.estado, c.estudiante_id, dmn.docente_id
    INTO v_estado_clase, v_estudiante_id, v_docente_id
  FROM CLASES c
  INNER JOIN DOCENTE_MATERIA_NIVEL dmn
    ON dmn.id = c.docente_materia_nivel_id
  WHERE c.id = NEW.clase_id;

  IF v_estado_clase <> 'completada' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Solo se puede calificar una clase completada';
  END IF;

  IF NEW.estudiante_id <> v_estudiante_id OR NEW.docente_id <> v_docente_id THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'La calificacion no corresponde a la clase indicada';
  END IF;
END$$

CREATE TRIGGER trg_calificaciones_bu
BEFORE UPDATE ON CALIFICACIONES
FOR EACH ROW
BEGIN
  DECLARE v_estado_clase VARCHAR(20);
  DECLARE v_estudiante_id BIGINT UNSIGNED;
  DECLARE v_docente_id BIGINT UNSIGNED;

  SELECT c.estado, c.estudiante_id, dmn.docente_id
    INTO v_estado_clase, v_estudiante_id, v_docente_id
  FROM CLASES c
  INNER JOIN DOCENTE_MATERIA_NIVEL dmn
    ON dmn.id = c.docente_materia_nivel_id
  WHERE c.id = NEW.clase_id;

  IF v_estado_clase <> 'completada' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Solo se puede calificar una clase completada';
  END IF;

  IF NEW.estudiante_id <> v_estudiante_id OR NEW.docente_id <> v_docente_id THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'La calificacion no corresponde a la clase indicada';
  END IF;
END$$

DELIMITER ;

-- ============================================================================
-- VISTAS DE CONSULTA Y REPORTES
-- ============================================================================

CREATE OR REPLACE VIEW VW_DOCENTES_RESUMEN AS
SELECT
  d.id AS docente_id,
  u.nombre_completo,
  u.correo,
  u.estado,
  ROUND(COALESCE(AVG(c.puntuacion), 0), 2) AS promedio_calificacion,
  COUNT(c.id) AS total_calificaciones
FROM DOCENTES d
INNER JOIN USUARIOS u ON u.id = d.usuario_id
LEFT JOIN CALIFICACIONES c ON c.docente_id = d.id
WHERE d.eliminado_en IS NULL
GROUP BY d.id, u.nombre_completo, u.correo, u.estado;

CREATE OR REPLACE VIEW VW_DEMANDA_POR_MATERIA AS
SELECT
  m.id AS materia_id,
  m.nombre AS materia,
  COUNT(r.id) AS total_clases
FROM MATERIAS m
LEFT JOIN MATERIA_NIVEL mn ON mn.materia_id = m.id
LEFT JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.materia_nivel_id = mn.id
LEFT JOIN CLASES r ON r.docente_materia_nivel_id = dmn.id
WHERE m.eliminado_en IS NULL
GROUP BY m.id, m.nombre;

CREATE OR REPLACE VIEW VW_DEMANDA_POR_NIVEL AS
SELECT
  n.id AS nivel_academico_id,
  n.nombre AS nivel_academico,
  COUNT(r.id) AS total_clases
FROM NIVELES_ACADEMICOS n
LEFT JOIN MATERIA_NIVEL mn ON mn.nivel_academico_id = n.id
LEFT JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.materia_nivel_id = mn.id
LEFT JOIN CLASES r ON r.docente_materia_nivel_id = dmn.id
WHERE n.eliminado_en IS NULL
GROUP BY n.id, n.nombre;

CREATE OR REPLACE VIEW VW_HORARIOS_MAS_SOLICITADOS AS
SELECT
  DAYOFWEEK(inicio_programado_utc) AS numero_dia_semana,
  HOUR(inicio_programado_utc) AS hora_inicio,
  COUNT(*) AS total_clases
FROM CLASES
GROUP BY DAYOFWEEK(inicio_programado_utc), HOUR(inicio_programado_utc);

CREATE OR REPLACE VIEW VW_CLASES_COMPLETADAS_POR_DOCENTE AS
SELECT
  d.id AS docente_id,
  u.nombre_completo AS docente,
  COUNT(s.id) AS clases_completadas
FROM DOCENTES d
INNER JOIN USUARIOS u ON u.id = d.usuario_id
LEFT JOIN DOCENTE_MATERIA_NIVEL dmn ON dmn.docente_id = d.id
LEFT JOIN CLASES s ON s.docente_materia_nivel_id = dmn.id AND s.estado = 'completada'
WHERE d.eliminado_en IS NULL
GROUP BY d.id, u.nombre_completo;

CREATE OR REPLACE VIEW VW_DOCENTES_MEJOR_CALIFICADOS AS
SELECT
  d.id AS docente_id,
  u.nombre_completo AS docente,
  ROUND(AVG(c.puntuacion), 2) AS promedio_calificacion,
  COUNT(c.id) AS total_calificaciones
FROM DOCENTES d
INNER JOIN USUARIOS u ON u.id = d.usuario_id
INNER JOIN CALIFICACIONES c ON c.docente_id = d.id
WHERE d.eliminado_en IS NULL
GROUP BY d.id, u.nombre_completo;

CREATE OR REPLACE VIEW VW_PAQUETES_MAS_SELECCIONADOS AS
SELECT
  p.id AS paquete_id,
  p.nombre AS paquete,
  COUNT(c.id) AS total_selecciones,
  SUM(CASE WHEN c.estado IN ('aprobada', 'agotada') THEN 1 ELSE 0 END)
    AS compras_aprobadas
FROM PAQUETES p
LEFT JOIN COMPRAS c ON c.paquete_id = p.id
WHERE p.eliminado_en IS NULL
GROUP BY p.id, p.nombre;

CREATE OR REPLACE VIEW VW_COMPROBANTES_POR_ESTADO AS
SELECT estado, COUNT(*) AS total
FROM COMPROBANTES_PAGO
GROUP BY estado;

CREATE OR REPLACE VIEW VW_CLASES_POR_ESTADO AS
SELECT estado, COUNT(*) AS total
FROM CLASES
GROUP BY estado;

CREATE OR REPLACE VIEW VW_CLASES_POR_PERIODO AS
SELECT
  DATE(inicio_programado_utc) AS fecha,
  estado,
  COUNT(*) AS total
FROM CLASES
GROUP BY DATE(inicio_programado_utc), estado;

CREATE OR REPLACE VIEW VW_ESTUDIANTES_SALDO_TOTAL AS
SELECT
  e.id AS estudiante_id,
  u.nombre_completo AS estudiante,
  COALESCE(SUM(ss.sesiones_disponibles), 0) AS sesiones_disponibles
FROM ESTUDIANTES e
INNER JOIN USUARIOS u ON u.id = e.usuario_id
LEFT JOIN SALDOS_SESION ss
  ON ss.estudiante_id = e.id
 AND ss.estado = 'activo'
 AND (ss.vence_en IS NULL OR ss.vence_en > UTC_TIMESTAMP(6))
WHERE e.eliminado_en IS NULL
GROUP BY e.id, u.nombre_completo;

CREATE OR REPLACE VIEW VW_DASHBOARD_ADMINISTRADOR AS
SELECT
  (SELECT COUNT(*) FROM ESTUDIANTES WHERE eliminado_en IS NULL) AS estudiantes,
  (SELECT COUNT(*) FROM DOCENTES WHERE eliminado_en IS NULL) AS docentes,
  (SELECT COUNT(*) FROM PAQUETES WHERE activo = 1 AND eliminado_en IS NULL)
    AS paquetes_activos,
  (SELECT COUNT(*) FROM CLASES) AS clases_registradas,
  (SELECT COUNT(*) FROM COMPROBANTES_PAGO WHERE estado = 'en_revision')
    AS comprobantes_en_revision;

-- --------------------------------------------------------------------------
-- Verificacion rapida del esquema.
-- --------------------------------------------------------------------------
SELECT
  'Estructura CAPV EDU creada correctamente' AS resultado,
  DATABASE() AS base_datos,
  UTC_TIMESTAMP(6) AS fecha_utc;
