-- ============================================================================
-- TP Desarrollo de Software 2026 - Grupo 24 (Capit@l Humano)
-- Script 01: Creación de Esquema Relacional (PostgreSQL 16)
-- Alineado con Diagrama_ER y Diagrama_Clases del proyecto
-- ============================================================================

DROP TABLE IF EXISTS registro_ejecucion_proceso CASCADE;
DROP TABLE IF EXISTS registro_auditoria CASCADE;
DROP TABLE IF EXISTS respuesta_candidato CASCADE;
DROP TABLE IF EXISTS resultado_competencia CASCADE;
DROP TABLE IF EXISTS resultado_factor CASCADE;
DROP TABLE IF EXISTS bloque_pregunta CASCADE;
DROP TABLE IF EXISTS bloque_cuestionario CASCADE;
DROP TABLE IF EXISTS cuestionario CASCADE;
DROP TABLE IF EXISTS evaluacion CASCADE;
DROP TABLE IF EXISTS opcion CASCADE;
DROP TABLE IF EXISTS pregunta CASCADE;
DROP TABLE IF EXISTS item_opcion CASCADE;
DROP TABLE IF EXISTS opcion_respuesta CASCADE;
DROP TABLE IF EXISTS factor CASCADE;
DROP TABLE IF EXISTS puesto_competencia CASCADE;
DROP TABLE IF EXISTS competencia CASCADE;
DROP TABLE IF EXISTS puesto CASCADE;
DROP TABLE IF EXISTS candidato CASCADE;
DROP TABLE IF EXISTS consultor CASCADE;
DROP TABLE IF EXISTS rol CASCADE;
DROP TABLE IF EXISTS usuario CASCADE;
DROP TABLE IF EXISTS configuracion CASCADE;

-- 1. Configuración global del sistema
CREATE TABLE configuracion (
    id_configuracion SERIAL PRIMARY KEY,
    tiempo_maximo_cuestionario_minutos INTEGER NOT NULL CHECK (tiempo_maximo_cuestionario_minutos > 0),
    accesos_permitidos INTEGER NOT NULL CHECK (accesos_permitidos > 0),
    tiempo_maximo_activo_horas INTEGER NOT NULL CHECK (tiempo_maximo_activo_horas > 0),
    preguntas_por_bloque INTEGER NOT NULL CHECK (preguntas_por_bloque > 0),
    texto_instrucciones TEXT NOT NULL
);

-- 2. Usuarios y jerarquía de Roles (Herencia JOINED: Rol -> Consultor / Candidato)
CREATE TABLE usuario (
    id_usuario SERIAL PRIMARY KEY,
    nombre_usuario VARCHAR(30) UNIQUE,
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL,
    tipo_documento VARCHAR(10) NOT NULL,
    nro_documento VARCHAR(20) NOT NULL,
    fecha_nacimiento DATE,
    genero CHAR(1),
    email VARCHAR(150),
    nacionalidad VARCHAR(80),
    escolaridad VARCHAR(100),
    CONSTRAINT uq_usuario_documento UNIQUE (tipo_documento, nro_documento)
);

CREATE TABLE rol (
    id_rol SERIAL PRIMARY KEY,
    id_usuario INTEGER NOT NULL REFERENCES usuario(id_usuario) ON DELETE CASCADE,
    tipo_rol VARCHAR(20) NOT NULL CHECK (tipo_rol IN ('CONSULTOR', 'CANDIDATO')),
    fecha_asignacion DATE NOT NULL DEFAULT CURRENT_DATE,
    esta_activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE consultor (
    id_rol INTEGER PRIMARY KEY REFERENCES rol(id_rol) ON DELETE CASCADE,
    legajo_consultor INTEGER NOT NULL UNIQUE
);

CREATE TABLE candidato (
    id_rol INTEGER PRIMARY KEY REFERENCES rol(id_rol) ON DELETE CASCADE,
    legajo_candidato INTEGER NOT NULL UNIQUE
);

-- 3. Puestos, Competencias y relación asociativa PuestoCompetencia
CREATE TABLE puesto (
    id_puesto SERIAL PRIMARY KEY,
    codigo INTEGER NOT NULL UNIQUE,
    nombre VARCHAR(100) NOT NULL,
    nombre_empresa VARCHAR(100) NOT NULL,
    descripcion VARCHAR(500) NOT NULL,
    esta_activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE competencia (
    id_competencia SERIAL PRIMARY KEY,
    codigo INTEGER NOT NULL UNIQUE,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(500) NOT NULL,
    tipo VARCHAR(20) NOT NULL DEFAULT 'TECNICA' CHECK (tipo IN ('TECNICA', 'ACTITUDINAL')),
    esta_activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE puesto_competencia (
    id_puesto_competencia SERIAL PRIMARY KEY,
    id_puesto INTEGER NOT NULL REFERENCES puesto(id_puesto) ON DELETE CASCADE,
    id_competencia INTEGER NOT NULL REFERENCES competencia(id_competencia),
    puntaje_minimo DOUBLE PRECISION NOT NULL CHECK (puntaje_minimo >= 0 AND puntaje_minimo <= 10),
    CONSTRAINT uq_puesto_competencia UNIQUE (id_puesto, id_competencia)
);

-- 4. Factores, Opciones de Respuesta, Ítems, Preguntas y Opciones ponderadas
CREATE TABLE factor (
    id_factor SERIAL PRIMARY KEY,
    codigo INTEGER NOT NULL UNIQUE,
    id_competencia INTEGER NOT NULL REFERENCES competencia(id_competencia),
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(500) NOT NULL,
    nro_orden INTEGER NOT NULL CHECK (nro_orden > 0),
    esta_activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE opcion_respuesta (
    id_opcion_respuesta SERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(500) NOT NULL,
    esta_activa BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE item_opcion (
    id_item_opcion SERIAL PRIMARY KEY,
    id_opcion_respuesta INTEGER NOT NULL REFERENCES opcion_respuesta(id_opcion_respuesta) ON DELETE CASCADE,
    orden_visualizacion INTEGER NOT NULL CHECK (orden_visualizacion > 0),
    descripcion VARCHAR(250) NOT NULL
);

CREATE TABLE pregunta (
    id_pregunta SERIAL PRIMARY KEY,
    id_factor INTEGER NOT NULL REFERENCES factor(id_factor),
    id_opcion_respuesta INTEGER NOT NULL REFERENCES opcion_respuesta(id_opcion_respuesta),
    nombre VARCHAR(100) NOT NULL,
    pregunta VARCHAR(500) NOT NULL,
    descripcion VARCHAR(500),
    esta_activa BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE opcion (
    id_opcion SERIAL PRIMARY KEY,
    id_pregunta INTEGER NOT NULL REFERENCES pregunta(id_pregunta) ON DELETE CASCADE,
    id_item_opcion INTEGER NOT NULL REFERENCES item_opcion(id_item_opcion),
    ponderacion DOUBLE PRECISION NOT NULL CHECK (ponderacion >= 0 AND ponderacion <= 10),
    esta_activa BOOLEAN NOT NULL DEFAULT TRUE
);

-- 5. Evaluaciones, Cuestionarios, Bloques, Respuestas y Resultados
CREATE TABLE evaluacion (
    id_evaluacion SERIAL PRIMARY KEY,
    nro_evaluacion INTEGER NOT NULL,
    id_puesto INTEGER NOT NULL REFERENCES puesto(id_puesto),
    fecha_creacion DATE NOT NULL,
    hora_creacion TIME NOT NULL,
    CONSTRAINT uq_evaluacion_puesto_nro UNIQUE (id_puesto, nro_evaluacion)
);

CREATE TABLE cuestionario (
    id_cuestionario SERIAL PRIMARY KEY,
    id_evaluacion INTEGER NOT NULL REFERENCES evaluacion(id_evaluacion) ON DELETE CASCADE,
    id_candidato INTEGER NOT NULL REFERENCES candidato(id_rol),
    clave_acceso VARCHAR(8) NOT NULL UNIQUE,
    estado VARCHAR(20) NOT NULL CHECK (estado IN ('ACTIVO', 'EN_PROCESO', 'COMPLETO', 'INCOMPLETO', 'SIN_CONTESTAR')),
    fecha_creacion DATE NOT NULL,
    hora_creacion TIME NOT NULL,
    fecha_finalizacion DATE,
    hora_finalizacion TIME,
    fecha_hora_inicio TIMESTAMP,
    fecha_hora_ultimo_ingreso TIMESTAMP,
    fecha_hora_cambio_estado TIMESTAMP,
    cantidad_accesos INTEGER NOT NULL DEFAULT 0,
    accesos_permitidos INTEGER NOT NULL,
    tiempo_maximo_minutos INTEGER NOT NULL
);

CREATE TABLE bloque_cuestionario (
    id_bloque_cuestionario SERIAL PRIMARY KEY,
    id_cuestionario INTEGER NOT NULL REFERENCES cuestionario(id_cuestionario) ON DELETE CASCADE,
    numero_bloque INTEGER NOT NULL CHECK (numero_bloque > 0),
    esta_completo BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_bloque_cuestionario_nro UNIQUE (id_cuestionario, numero_bloque)
);

CREATE TABLE bloque_pregunta (
    id_bloque_pregunta SERIAL PRIMARY KEY,
    id_bloque_cuestionario INTEGER NOT NULL REFERENCES bloque_cuestionario(id_bloque_cuestionario) ON DELETE CASCADE,
    id_pregunta INTEGER NOT NULL REFERENCES pregunta(id_pregunta),
    orden INTEGER NOT NULL CHECK (orden > 0),
    CONSTRAINT uq_bloque_pregunta UNIQUE (id_bloque_cuestionario, id_pregunta)
);

CREATE TABLE respuesta_candidato (
    id_respuesta_candidato SERIAL PRIMARY KEY,
    id_bloque_pregunta INTEGER NOT NULL UNIQUE REFERENCES bloque_pregunta(id_bloque_pregunta) ON DELETE CASCADE,
    id_opcion INTEGER NOT NULL REFERENCES opcion(id_opcion),
    fecha_hora_respuesta TIMESTAMP NOT NULL
);

CREATE TABLE resultado_factor (
    id_resultado_factor SERIAL PRIMARY KEY,
    id_cuestionario INTEGER NOT NULL REFERENCES cuestionario(id_cuestionario) ON DELETE CASCADE,
    id_factor INTEGER NOT NULL REFERENCES factor(id_factor),
    puntaje_obtenido DOUBLE PRECISION NOT NULL,
    CONSTRAINT uq_resultado_factor UNIQUE (id_cuestionario, id_factor)
);

CREATE TABLE resultado_competencia (
    id_resultado_competencia SERIAL PRIMARY KEY,
    id_cuestionario INTEGER NOT NULL REFERENCES cuestionario(id_cuestionario) ON DELETE CASCADE,
    id_competencia INTEGER NOT NULL REFERENCES competencia(id_competencia),
    puntaje_obtenido DOUBLE PRECISION NOT NULL,
    CONSTRAINT uq_resultado_competencia UNIQUE (id_cuestionario, id_competencia)
);

-- 6. Auditoría de Usuario y Registro de Procesos Automáticos
CREATE TABLE registro_auditoria (
    id_registro SERIAL PRIMARY KEY,
    id_usuario INTEGER NOT NULL REFERENCES usuario(id_usuario),
    fecha DATE NOT NULL,
    hora TIME NOT NULL,
    accion VARCHAR(50) NOT NULL,
    entidad_afectada VARCHAR(80) NOT NULL,
    id_entidad_afectada INTEGER NOT NULL
);

CREATE TABLE registro_ejecucion_proceso (
    id_registro SERIAL PRIMARY KEY,
    proceso VARCHAR(100) NOT NULL,
    accion VARCHAR(50) NOT NULL,
    fecha DATE NOT NULL,
    hora TIME NOT NULL,
    detalle VARCHAR(500)
);

-- Índices para acelerar búsquedas frecuentes de los CUs
CREATE INDEX idx_puesto_activo ON puesto(esta_activo);
CREATE INDEX idx_competencia_activo ON competencia(esta_activo);
CREATE INDEX idx_factor_competencia ON factor(id_competencia, esta_activo);
CREATE INDEX idx_pregunta_factor ON pregunta(id_factor, esta_activa);
CREATE INDEX idx_cuestionario_candidato_estado ON cuestionario(id_candidato, estado);
CREATE INDEX idx_cuestionario_evaluacion ON cuestionario(id_evaluacion);
