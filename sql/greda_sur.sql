-- =====================================================================
--  Taller de Cerámica Greda Sur  -  Script de base de datos (MySQL 8)
--  Ejecutar completo en MySQL Workbench (o: mysql -u root -p < greda_sur.sql)
-- =====================================================================

SET NAMES utf8mb4;   -- para que las tildes se guarden bien

DROP DATABASE IF EXISTS greda_sur;
CREATE DATABASE greda_sur CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci;
USE greda_sur;

-- ---------------------------------------------------------------------
-- Entidad relacionada (C4): un cliente tiene 0..N encargos
-- ---------------------------------------------------------------------
CREATE TABLE cliente (
    codigo  VARCHAR(7)  NOT NULL,              -- formato CLI-001
    nombre  VARCHAR(80) NOT NULL,
    CONSTRAINT pk_cliente PRIMARY KEY (codigo)
);

-- ---------------------------------------------------------------------
-- Elemento principal: datos COMUNES a todos los tipos (clase abstracta)
-- ---------------------------------------------------------------------
CREATE TABLE encargo (
    codigo          VARCHAR(8)   NOT NULL,     -- formato CER-0001 (C5)
    descripcion     VARCHAR(150) NOT NULL,
    fecha_registro  DATE         NOT NULL,
    unidades        INT          NOT NULL,
    estado          VARCHAR(12)  NOT NULL DEFAULT 'REGISTRADO',
    tipo            VARCHAR(10)  NOT NULL,     -- 'Vajilla' | 'Escultura'
    codigo_cliente  VARCHAR(7)   NOT NULL,     -- FK: lado "muchos" de la relación 1:N
    CONSTRAINT pk_encargo PRIMARY KEY (codigo),
    CONSTRAINT fk_encargo_cliente FOREIGN KEY (codigo_cliente)
        REFERENCES cliente (codigo),
    CONSTRAINT ck_encargo_unidades CHECK (unidades BETWEEN 1 AND 20),
    CONSTRAINT ck_encargo_estado   CHECK (estado IN ('REGISTRADO','EN_PROCESO','LISTO','CERRADO')),
    CONSTRAINT ck_encargo_tipo     CHECK (tipo IN ('Vajilla','Escultura'))
);

-- ---------------------------------------------------------------------
-- Subtipos: solo los datos PROPIOS de cada tipo (herencia "tabla por subclase").
-- La PK es a la vez FK a encargo: relación 1 a 1 con su fila común.
-- ---------------------------------------------------------------------
CREATE TABLE vajilla (
    codigo             VARCHAR(8)  NOT NULL,
    piezas_por_unidad  INT         NOT NULL,
    esmalte            VARCHAR(10) NOT NULL,
    CONSTRAINT pk_vajilla PRIMARY KEY (codigo),
    CONSTRAINT fk_vajilla_encargo FOREIGN KEY (codigo)
        REFERENCES encargo (codigo) ON DELETE CASCADE,
    CONSTRAINT ck_vajilla_piezas  CHECK (piezas_por_unidad BETWEEN 2 AND 12),
    CONSTRAINT ck_vajilla_esmalte CHECK (esmalte IN ('MATE','BRILLANTE','TEXTURADO'))
);

CREATE TABLE escultura (
    codigo       VARCHAR(8) NOT NULL,
    altura_cm    INT        NOT NULL,
    complejidad  INT        NOT NULL,
    CONSTRAINT pk_escultura PRIMARY KEY (codigo),
    CONSTRAINT fk_escultura_encargo FOREIGN KEY (codigo)
        REFERENCES encargo (codigo) ON DELETE CASCADE,
    CONSTRAINT ck_escultura_altura      CHECK (altura_cm BETWEEN 10 AND 80),
    CONSTRAINT ck_escultura_complejidad CHECK (complejidad BETWEEN 1 AND 3)
);

-- ---------------------------------------------------------------------
-- Usuario propio de la aplicación (no usar root desde Java)
-- ---------------------------------------------------------------------
CREATE USER IF NOT EXISTS 'greda_app'@'localhost' IDENTIFIED BY 'greda123';
GRANT SELECT, INSERT, UPDATE, DELETE ON greda_sur.* TO 'greda_app'@'localhost';
FLUSH PRIVILEGES;

-- ---------------------------------------------------------------------
-- Datos ficticios de prueba (C8)
-- ---------------------------------------------------------------------
INSERT INTO cliente (codigo, nombre) VALUES
    ('CLI-001', 'Café Las Tazas Ficticias'),
    ('CLI-002', 'Ana Pérez Demo'),
    ('CLI-003', 'Hotel Bahía Inventada');

INSERT INTO encargo (codigo, descripcion, fecha_registro, unidades, estado, tipo, codigo_cliente) VALUES
    ('CER-0001', 'Set de tazas para cafetería',        '2026-11-20', 10, 'EN_PROCESO', 'Vajilla',   'CLI-001'),
    ('CER-0002', 'Platos de fondo con borde rústico',  '2026-11-25',  6, 'REGISTRADO', 'Vajilla',   'CLI-003'),
    ('CER-0003', 'Figura de zorro culpeo',             '2026-11-28',  1, 'LISTO',      'Escultura', 'CLI-002'),
    ('CER-0004', 'Trofeos para campeonato',            '2026-12-01',  4, 'CERRADO',    'Escultura', 'CLI-003');

INSERT INTO vajilla (codigo, piezas_por_unidad, esmalte) VALUES
    ('CER-0001', 2, 'BRILLANTE'),
    ('CER-0002', 4, 'TEXTURADO');

INSERT INTO escultura (codigo, altura_cm, complejidad) VALUES
    ('CER-0003', 35, 3),
    ('CER-0004', 20, 1);
