-- ============================================================================
-- TP Desarrollo de Software 2026 - Grupo 24 (Capit@l Humano)
-- Script 02: Carga Inicial de Datos de Prueba (Seed)
-- Permite probar inmediatamente TODOS los Casos de Uso (CU01 a CU32)
-- ============================================================================

-- 1. Configuración global del sistema
INSERT INTO configuracion (
    id_configuracion,
    tiempo_maximo_cuestionario_minutos,
    accesos_permitidos,
    tiempo_maximo_activo_horas,
    preguntas_por_bloque,
    texto_instrucciones
) VALUES (
    1,
    30,
    3,
    72,
    4,
    'BIENVENIDO AL SISTEMA DE EVALUACION DE PERFILES CAPIT@L HUMANO. LEA ATENTAMENTE CADA PREGUNTA Y SELECCIONE UNA UNICA OPCION DE RESPUESTA POR PREGUNTA. UNA VEZ AVANZADO UN BLOQUE NO PODRA RETROCEDER A MODIFICAR SUS RESPUESTAS ANTERIORES.'
);

-- 2. Usuarios (1 Sistema + 2 Consultores + 7 Candidatos)
INSERT INTO usuario (id_usuario, nombre_usuario, nombre, apellido, tipo_documento, nro_documento, fecha_nacimiento, genero, email, nacionalidad, escolaridad) VALUES
(1,  'SISTEMA',    'SISTEMA',   'AUTOMATICO', 'DNI', '00000000', '2000-01-01', 'H', 'sistema@capitalhumano.com',   'ARGENTINA', 'UNIVERSITARIO'),
(2,  'ADMIN',      'TOMAS',     'SALAS',      'DNI', '42100200', '2001-05-14', 'H', 'tsalas@capitalhumano.com',    'ARGENTINA', 'UNIVERSITARIO'),
(3,  'CONSULTOR1', 'MAIA',      'GONZALEZ',   'DNI', '43200300', '2002-08-22', 'M', 'mgonzalez@capitalhumano.com', 'ARGENTINA', 'UNIVERSITARIO'),
(4,  NULL,         'JUAN',      'PEREZ',      'DNI', '40111222', '1999-03-10', 'H', 'juan.perez@mail.com',         'ARGENTINA', 'UNIVERSITARIO COMPLETO'),
(5,  NULL,         'LUCIA',     'FERNANDEZ',  'DNI', '40222333', '2000-07-19', 'M', 'lucia.fernandez@mail.com',    'ARGENTINA', 'UNIVERSITARIO EN CURSO'),
(6,  NULL,         'MARTIN',    'GOMEZ',      'DNI', '40333444', '1998-11-05', 'H', 'martin.gomez@mail.com',       'ARGENTINA', 'TERCIARIO COMPLETO'),
(7,  NULL,         'SOFIA',     'MARTINEZ',   'DNI', '40444555', '1997-02-28', 'M', 'sofia.martinez@mail.com',     'ARGENTINA', 'UNIVERSITARIO COMPLETO'),
(8,  NULL,         'DIEGO',     'LOPEZ',      'DNI', '40555666', '1999-09-12', 'H', 'diego.lopez@mail.com',        'ARGENTINA', 'UNIVERSITARIO COMPLETO'),
(9,  NULL,         'VALENTINA', 'DIAZ',       'DNI', '40666777', '2001-04-03', 'M', 'valentina.diaz@mail.com',     'ARGENTINA', 'TERCIARIO EN CURSO'),
(10, NULL,         'MATEO',     'SANCHEZ',    'DNI', '40777888', '2000-12-15', 'H', 'mateo.sanchez@mail.com',      'ARGENTINA', 'SECUNDARIO COMPLETO');

-- Roles (1..2 Consultores, 3..9 Candidatos)
INSERT INTO rol (id_rol, id_usuario, tipo_rol, fecha_asignacion, esta_activo) VALUES
(1, 2,  'CONSULTOR', '2026-01-10', TRUE),
(2, 3,  'CONSULTOR', '2026-01-10', TRUE),
(3, 4,  'CANDIDATO', '2026-11-01', TRUE),
(4, 5,  'CANDIDATO', '2026-11-01', TRUE),
(5, 6,  'CANDIDATO', '2026-11-01', TRUE),
(6, 7,  'CANDIDATO', '2026-11-01', TRUE),
(7, 8,  'CANDIDATO', '2026-11-01', TRUE),
(8, 9,  'CANDIDATO', '2026-11-01', TRUE),
(9, 10, 'CANDIDATO', '2026-11-01', TRUE);

INSERT INTO consultor (id_rol, legajo_consultor) VALUES
(1, 1001),
(2, 1002);

INSERT INTO candidato (id_rol, legajo_candidato) VALUES
(3, 5001), -- JUAN PEREZ (sin cuestionario activo -> ideal CU25)
(4, 5002), -- LUCIA FERNANDEZ (sin cuestionario activo -> ideal CU25)
(5, 5003), -- MARTIN GOMEZ (con cuestionario ACTIVO clave ABCD1234 -> ideal CU01 + CU26)
(6, 5004), -- SOFIA MARTINEZ (cuestionario COMPLETO Aprobado 1° -> ideal CU28)
(7, 5005), -- DIEGO LOPEZ (cuestionario COMPLETO Aprobado 2° -> ideal CU28)
(8, 5006), -- VALENTINA DIAZ (cuestionario COMPLETO No Aprobado -> ideal CU28)
(9, 5007); -- MATEO SANCHEZ (cuestionario SIN_CONTESTAR -> ideal CU28)

-- 3. Opciones de Respuesta e Ítems
INSERT INTO opcion_respuesta (id_opcion_respuesta, nombre, descripcion, esta_activa) VALUES
(1, 'ESCALA NIVEL DE DESEMPENO', 'ESCALA GRADUAL DE CUATRO NIVELES DE DOMINIO O CALIDAD DE RESPUESTA', TRUE),
(2, 'FRECUENCIA DE APLICACION',  'ESCALA DE FRECUENCIA CONDUCTUAL DE CUATRO NIVELES', TRUE),
(3, 'VERDADERO O FALSO',         'OPCION DICOTOMICA SIN PREGUNTAS ASOCIADAS PARA PROBAR BAJA LOGICA', TRUE);

INSERT INTO item_opcion (id_item_opcion, id_opcion_respuesta, orden_visualizacion, descripcion) VALUES
-- Escala 1: Nivel de Desempeño
(1,  1, 1, 'INSUFICIENTE'),
(2,  1, 2, 'REGULAR'),
(3,  1, 3, 'BUENO'),
(4,  1, 4, 'EXCELENTE'),
-- Escala 2: Frecuencia
(5,  2, 1, 'NUNCA'),
(6,  2, 2, 'OCASIONALMENTE'),
(7,  2, 3, 'FRECUENTEMENTE'),
(8,  2, 4, 'SIEMPRE'),
-- Escala 3: Verdadero/Falso (libre para baja)
(9,  3, 1, 'FALSO'),
(10, 3, 2, 'VERDADERO');

-- 4. Competencias y Factores
INSERT INTO competencia (id_competencia, codigo, nombre, descripcion, tipo, esta_activo) VALUES
(1, 101, 'DESARROLLO BACKEND JAVA',         'DOMINIO DE POO, PATRONES DE DISENO, PERSISTENCIA RELACIONAL Y SPRING BOOT', 'TECNICA',     TRUE),
(2, 102, 'TRABAJO EN EQUIPO Y COMUNICACION','CAPACIDAD DE COLABORACION, ESCUCHA ACTIVA Y RESOLUCION DE CONFLICTOS',     'ACTITUDINAL', TRUE),
(3, 103, 'ARQUITECTURA CLOUD',              'DISENO DE INFRAESTRUCTURA Y DESPLIEGUE EN CONTENEDORES',                    'TECNICA',     TRUE);

INSERT INTO factor (id_factor, codigo, id_competencia, nombre, descripcion, nro_orden, esta_activo) VALUES
(1, 201, 1, 'PROGRAMACION ORIENTADA A OBJETOS', 'ENCAPSULAMIENTO, HERENCIA, POLIMORFISMO Y PATRONES GOF', 1, TRUE),
(2, 202, 1, 'PERSISTENCIA Y BASES DE DATOS',    'MODELADO RELACIONAL, SQL, PATRON DAO Y TRANSACCIONES',   2, TRUE),
(3, 203, 2, 'COLABORACION INTERDISCIPLINARIA',  'COMUNICACION EFECTIVA Y ACUERDOS EN EQUIPOS AGILES',     1, TRUE),
(4, 204, 3, 'CONTENEDORES Y DESPLIEGUE',        'USO DE DOCKER Y ENTORNOS REPRODUCIBLES (FACTOR CON 1 SOLA PREGUNTA)', 1, TRUE);

-- 5. Preguntas y sus Opciones ponderadas (todas suman exactamente 10.0)
-- En preguntas con Escala 1 y 2 usamos ponderaciones 0.0 + 1.0 + 3.0 + 6.0 = 10.0 (máximo por pregunta = 6.0)
INSERT INTO pregunta (id_pregunta, id_factor, id_opcion_respuesta, nombre, pregunta, descripcion, esta_activa) VALUES
(1, 1, 1, 'POLIMORFISMO EN JAVA',
   '¿COMO APLICA EL POLIMORFISMO Y LAS INTERFACES PARA DESACOPLAR COMPONENTES EN JAVA?',
   'EVALUA COMPRENSION DE ABSTRACCIONES Y PRINCIPIOS SOLID', TRUE),
(2, 1, 1, 'PATRONES DE COMPORTAMIENTO',
   '¿CUAL ES SU NIVEL DE EXPERIENCIA IMPLEMENTANDO PATRONES COMO STRATEGY Y STATE?',
   'EVALUA APLICACION PRACTICA DE PATRONES DE DISENO', TRUE),
(3, 1, 1, 'MANEJO DE EXCEPCIONES',
   '¿COMO ESTRUCTURA EL MANEJO DE EXCEPCIONES PROPIAS Y CIERRE DE RECURSOS EN JAVA?',
   'EVALUA USO DE JERARQUIAS DE EXCEPCIONES Y TRY-WITH-RESOURCES', TRUE),
(4, 2, 1, 'PATRON DAO Y SEPARACION DE CAPAS',
   '¿COMO IMPLEMENTA EL PATRON DAO PARA AISLAR LA LOGICA DE NEGOCIO DEL ACCESO A DATOS?',
   'EVALUA ARQUITECTURA EN CAPAS E INDEPENDENCIA DE PERSISTENCIA', TRUE),
(5, 2, 1, 'INTEGRIDAD REFERENCIAL SQL',
   '¿COMO GESTIONA CLAVES FORANEAS, TRANSACCIONES Y BAJAS LOGICAS EN BASES RELACIONALES?',
   'EVALUA DISENO DE BASES DE DATOS RELACIONALES', TRUE),
(6, 3, 2, 'ESCUCHA ACTIVA EN REVISIONES',
   '¿CON QUE FRECUENCIA INCORPORA FEEDBACK CONSTRUCTIVO DURANTE REVISIONES DE CODIGO EN EQUIPO?',
   'EVALUA APERTURA Y COMUNICACION EN EQUIPO', TRUE),
(7, 3, 2, 'RESOLUCION DE BLOQUEOS GRUPALES',
   '¿CON QUE FRECUENCIA COMUNICA TEMPRANAMENTE BLOQUEOS TECNICOS Y COLABORA EN SU SOLUCION?',
   'EVALUA PROACTIVIDAD Y RESPONSABILIDAD COMPARTIDA', TRUE),
(8, 4, 1, 'ORQUESTACION CON DOCKER COMPOSE',
   '¿CUAL ES SU DOMINIO DEFINIENDO SERVICIOS Y VOLUMENES CON DOCKER COMPOSE?',
   'UNICA PREGUNTA DEL FACTOR 204 PARA PROBAR REGLA DE COMPETENCIA NO EVALUABLE', TRUE);

INSERT INTO opcion (id_opcion, id_pregunta, id_item_opcion, ponderacion, esta_activa) VALUES
-- Pregunta 1 (Escala 1: items 1..4)
(1,  1, 1, 0.0, TRUE), (2,  1, 2, 1.0, TRUE), (3,  1, 3, 3.0, TRUE), (4,  1, 4, 6.0, TRUE),
-- Pregunta 2 (Escala 1: items 1..4)
(5,  2, 1, 0.0, TRUE), (6,  2, 2, 1.0, TRUE), (7,  2, 3, 3.0, TRUE), (8,  2, 4, 6.0, TRUE),
-- Pregunta 3 (Escala 1: items 1..4)
(9,  3, 1, 0.0, TRUE), (10, 3, 2, 1.0, TRUE), (11, 3, 3, 3.0, TRUE), (12, 3, 4, 6.0, TRUE),
-- Pregunta 4 (Escala 1: items 1..4)
(13, 4, 1, 0.0, TRUE), (14, 4, 2, 1.0, TRUE), (15, 4, 3, 3.0, TRUE), (16, 4, 4, 6.0, TRUE),
-- Pregunta 5 (Escala 1: items 1..4)
(17, 5, 1, 0.0, TRUE), (18, 5, 2, 1.0, TRUE), (19, 5, 3, 3.0, TRUE), (20, 5, 4, 6.0, TRUE),
-- Pregunta 6 (Escala 2: items 5..8)
(21, 6, 5, 0.0, TRUE), (22, 6, 6, 1.0, TRUE), (23, 6, 7, 3.0, TRUE), (24, 6, 8, 6.0, TRUE),
-- Pregunta 7 (Escala 2: items 5..8)
(25, 7, 5, 0.0, TRUE), (26, 7, 6, 1.0, TRUE), (27, 7, 7, 3.0, TRUE), (28, 7, 8, 6.0, TRUE),
-- Pregunta 8 (Escala 1: items 1..4)
(29, 8, 1, 0.0, TRUE), (30, 8, 2, 1.0, TRUE), (31, 8, 3, 3.0, TRUE), (32, 8, 4, 6.0, TRUE);

-- 6. Puestos y PuestoCompetencia
INSERT INTO puesto (id_puesto, codigo, nombre, nombre_empresa, descripcion, esta_activo) VALUES
(1, 301, 'DESARROLLADOR JAVA SSR', 'TECHSOLUTIONS SA', 'DESARROLLO Y MANTENIMIENTO DE APIS REST CON SPRING BOOT Y POSTGRESQL', TRUE),
(2, 302, 'ARQUITECTO DEVOPS',      'CLOUDCORP SRL',    'AUTOMATIZACION DE INFRAESTRUCTURA CLOUD (REQUIERE COMPETENCIA 103 NO EVALUABLE)', TRUE),
(3, 303, 'ANALISTA QA FUNCIONAL',  'TECHSOLUTIONS SA', 'DISEÑO Y EJECUCION DE CASOS DE PRUEBA (SIN EVALUACIONES PARA PROBAR BAJA)', TRUE);

INSERT INTO puesto_competencia (id_puesto_competencia, id_puesto, id_competencia, puntaje_minimo) VALUES
(1, 1, 1, 3.5), -- Puesto 301 exige >= 3.5 en Desarrollo Backend Java (sobre máx 6.0)
(2, 1, 2, 3.5), -- Puesto 301 exige >= 3.5 en Trabajo en Equipo (sobre máx 6.0)
(3, 2, 1, 4.0),
(4, 2, 3, 4.0), -- Competencia 103 tiene solo 1 pregunta -> dispara flujo 9.A en CU25
(5, 3, 2, 3.0);

-- 7. Evaluaciones y Cuestionarios de prueba para CU01, CU26 y CU28
INSERT INTO evaluacion (id_evaluacion, nro_evaluacion, id_puesto, fecha_creacion, hora_creacion) VALUES
(1, 1, 1, '2026-11-25', '10:00:00'),
(2, 2, 1, CURRENT_DATE, '09:00:00');

INSERT INTO cuestionario (
    id_cuestionario, id_evaluacion, id_candidato, clave_acceso, estado,
    fecha_creacion, hora_creacion, fecha_finalizacion, hora_finalizacion,
    fecha_hora_inicio, fecha_hora_ultimo_ingreso, fecha_hora_cambio_estado,
    cantidad_accesos, accesos_permitidos, tiempo_maximo_minutos
) VALUES
-- Evaluación #1 (histórica cerrada para probar Orden de Mérito CU28 de inmediato):
(1, 1, 6, 'SOFI2026', 'COMPLETO',      '2026-11-25', '10:00:00', '2026-11-25', '11:20:00',
   '2026-11-25 11:00:00', '2026-11-25 11:00:00', '2026-11-25 11:20:00', 1, 3, 30),
(2, 1, 7, 'DIEG2026', 'COMPLETO',      '2026-11-25', '10:00:00', '2026-11-25', '14:25:00',
   '2026-11-25 14:00:00', '2026-11-25 14:10:00', '2026-11-25 14:25:00', 2, 3, 30),
(3, 1, 8, 'VALE2026', 'COMPLETO',      '2026-11-25', '10:00:00', '2026-11-25', '16:18:00',
   '2026-11-25 16:00:00', '2026-11-25 16:00:00', '2026-11-25 16:18:00', 1, 3, 30),
(4, 1, 9, 'MATE2026', 'SIN_CONTESTAR', '2026-11-25', '10:00:00', NULL, NULL,
   NULL, NULL, '2026-11-28 10:05:00', 0, 3, 30),
-- Evaluación #2 (vigente hoy para ingresar como Candidato DNI 40333444 + clave ABCD1234 en CU01/CU26):
(5, 2, 5, 'ABCD1234', 'ACTIVO',        CURRENT_DATE, '09:00:00', NULL, NULL,
   NULL, NULL, NULL, 0, 3, 30);

-- Bloques, preguntas y respuestas de los 3 cuestionarios COMPLETOS (id_cuestionario 1, 2, 3)
INSERT INTO bloque_cuestionario (id_bloque_cuestionario, id_cuestionario, numero_bloque, esta_completo) VALUES
(1, 1, 1, TRUE), (2, 1, 2, TRUE),
(3, 2, 1, TRUE), (4, 2, 2, TRUE),
(5, 3, 1, TRUE), (6, 3, 2, TRUE);

INSERT INTO bloque_pregunta (id_bloque_pregunta, id_bloque_cuestionario, id_pregunta, orden) VALUES
-- Cuestionario 1 (SOFIA MARTINEZ: preguntas 1,2 [F1], 4,5 [F2], 6,7 [F3])
(1,  1, 1, 1), (2,  1, 4, 2), (3,  1, 6, 3), (4,  1, 2, 4),
(5,  2, 5, 1), (6,  2, 7, 2),
-- Cuestionario 2 (DIEGO LOPEZ)
(7,  3, 1, 1), (8,  3, 4, 2), (9,  3, 6, 3), (10, 3, 2, 4),
(11, 4, 5, 1), (12, 4, 7, 2),
-- Cuestionario 3 (VALENTINA DIAZ)
(13, 5, 1, 1), (14, 5, 4, 2), (15, 5, 6, 3), (16, 5, 2, 4),
(17, 6, 5, 1), (18, 6, 7, 2);

INSERT INTO respuesta_candidato (id_respuesta_candidato, id_bloque_pregunta, id_opcion, fecha_hora_respuesta) VALUES
-- SOFIA MARTINEZ: elige todas EXCELENTE / SIEMPRE (6.0 en todas -> 100.0 pts, Aprobada 1°)
(1,  1, 4,  '2026-11-25 11:05:00'),
(2,  2, 16, '2026-11-25 11:08:00'),
(3,  3, 24, '2026-11-25 11:10:00'),
(4,  4, 8,  '2026-11-25 11:12:00'),
(5,  5, 20, '2026-11-25 11:16:00'),
(6,  6, 28, '2026-11-25 11:19:00'),
-- DIEGO LOPEZ: mezcla EXCELENTE (6.0) y BUENO/FRECUENTEMENTE (3.0) -> promedio 4.5 en cada competencia (>= 3.5 -> Aprobado 2°, 75.0 pts)
(7,  7,  4,  '2026-11-25 14:05:00'),
(8,  8,  16, '2026-11-25 14:09:00'),
(9,  9,  24, '2026-11-25 14:14:00'),
(10, 10, 7,  '2026-11-25 14:17:00'),
(11, 11, 19, '2026-11-25 14:21:00'),
(12, 12, 27, '2026-11-25 14:24:00'),
-- VALENTINA DIAZ: REGULAR (1.0) y BUENO (3.0) en Backend (2.0 < 3.5 -> No Aprobada) y 4.5 en Trabajo en Equipo
(13, 13, 2,  '2026-11-25 16:04:00'),
(14, 14, 15, '2026-11-25 16:07:00'),
(15, 15, 24, '2026-11-25 16:10:00'),
(16, 16, 7,  '2026-11-25 16:12:00'),
(17, 17, 18, '2026-11-25 16:15:00'),
(18, 18, 27, '2026-11-25 16:17:00');

INSERT INTO resultado_factor (id_resultado_factor, id_cuestionario, id_factor, puntaje_obtenido) VALUES
-- SOFIA: F1=6.0, F2=6.0, F3=6.0
(1, 1, 1, 6.0), (2, 1, 2, 6.0), (3, 1, 3, 6.0),
-- DIEGO: F1=4.5, F2=4.5, F3=4.5
(4, 2, 1, 4.5), (5, 2, 2, 4.5), (6, 2, 3, 4.5),
-- VALENTINA: F1=2.0, F2=2.0, F3=4.5
(7, 3, 1, 2.0), (8, 3, 2, 2.0), (9, 3, 3, 4.5);

INSERT INTO resultado_competencia (id_resultado_competencia, id_cuestionario, id_competencia, puntaje_obtenido) VALUES
-- SOFIA: C1=6.0, C2=6.0
(1, 1, 1, 6.0), (2, 1, 2, 6.0),
-- DIEGO: C1=4.5, C2=4.5
(3, 2, 1, 4.5), (4, 2, 2, 4.5),
-- VALENTINA: C1=2.0 (< 3.5 requerido), C2=4.5
(5, 3, 1, 2.0), (6, 3, 2, 4.5);

-- Auditoría inicial de referencia
INSERT INTO registro_auditoria (id_registro, id_usuario, fecha, hora, accion, entidad_afectada, id_entidad_afectada) VALUES
(1, 2, '2026-11-25', '10:00:00', 'ALTA', 'Evaluacion', 1),
(2, 2, CURRENT_DATE, '09:00:00', 'ALTA', 'Evaluacion', 2);

-- Sincronizar todas las secuencias SERIAL con los IDs insertados explícitamente
SELECT setval(pg_get_serial_sequence('configuracion', 'id_configuracion'), COALESCE((SELECT MAX(id_configuracion) FROM configuracion), 1));
SELECT setval(pg_get_serial_sequence('usuario', 'id_usuario'), COALESCE((SELECT MAX(id_usuario) FROM usuario), 1));
SELECT setval(pg_get_serial_sequence('rol', 'id_rol'), COALESCE((SELECT MAX(id_rol) FROM rol), 1));
SELECT setval(pg_get_serial_sequence('puesto', 'id_puesto'), COALESCE((SELECT MAX(id_puesto) FROM puesto), 1));
SELECT setval(pg_get_serial_sequence('competencia', 'id_competencia'), COALESCE((SELECT MAX(id_competencia) FROM competencia), 1));
SELECT setval(pg_get_serial_sequence('puesto_competencia', 'id_puesto_competencia'), COALESCE((SELECT MAX(id_puesto_competencia) FROM puesto_competencia), 1));
SELECT setval(pg_get_serial_sequence('factor', 'id_factor'), COALESCE((SELECT MAX(id_factor) FROM factor), 1));
SELECT setval(pg_get_serial_sequence('opcion_respuesta', 'id_opcion_respuesta'), COALESCE((SELECT MAX(id_opcion_respuesta) FROM opcion_respuesta), 1));
SELECT setval(pg_get_serial_sequence('item_opcion', 'id_item_opcion'), COALESCE((SELECT MAX(id_item_opcion) FROM item_opcion), 1));
SELECT setval(pg_get_serial_sequence('pregunta', 'id_pregunta'), COALESCE((SELECT MAX(id_pregunta) FROM pregunta), 1));
SELECT setval(pg_get_serial_sequence('opcion', 'id_opcion'), COALESCE((SELECT MAX(id_opcion) FROM opcion), 1));
SELECT setval(pg_get_serial_sequence('evaluacion', 'id_evaluacion'), COALESCE((SELECT MAX(id_evaluacion) FROM evaluacion), 1));
SELECT setval(pg_get_serial_sequence('cuestionario', 'id_cuestionario'), COALESCE((SELECT MAX(id_cuestionario) FROM cuestionario), 1));
SELECT setval(pg_get_serial_sequence('bloque_cuestionario', 'id_bloque_cuestionario'), COALESCE((SELECT MAX(id_bloque_cuestionario) FROM bloque_cuestionario), 1));
SELECT setval(pg_get_serial_sequence('bloque_pregunta', 'id_bloque_pregunta'), COALESCE((SELECT MAX(id_bloque_pregunta) FROM bloque_pregunta), 1));
SELECT setval(pg_get_serial_sequence('respuesta_candidato', 'id_respuesta_candidato'), COALESCE((SELECT MAX(id_respuesta_candidato) FROM respuesta_candidato), 1));
SELECT setval(pg_get_serial_sequence('resultado_factor', 'id_resultado_factor'), COALESCE((SELECT MAX(id_resultado_factor) FROM resultado_factor), 1));
SELECT setval(pg_get_serial_sequence('resultado_competencia', 'id_resultado_competencia'), COALESCE((SELECT MAX(id_resultado_competencia) FROM resultado_competencia), 1));
SELECT setval(pg_get_serial_sequence('registro_auditoria', 'id_registro'), COALESCE((SELECT MAX(id_registro) FROM registro_auditoria), 1));
SELECT setval('registro_ejecucion_proceso_id_registro_seq', 1, false);
