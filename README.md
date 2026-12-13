# Capit@l Humano — Sistema de Gestión de Evaluaciones de Perfiles

**Trabajo Práctico — Desarrollo de Software 2026 · Grupo 24**

Aplicación web full-stack para la gestión integral de evaluaciones de perfiles laborales por competencias técnicas y actitudinales. Permite administrar catálogos de configuración (competencias, factores, opciones de respuesta y preguntas ponderadas), importar nóminas de candidatos vía CSV, definir puestos con puntajes mínimos requeridos, generar evaluaciones con claves únicas exportables a Excel (`.xls`), administrar cuestionarios cronometrados por bloques sin retroceso y emitir el Orden de Mérito clasificatorio e imprimible.

---

## Tabla de Contenidos

1. [Tecnologías y Requisitos Previos](#1-tecnologías-y-requisitos-previos)
2. [Estructura del Repositorio y Arquitectura](#2-estructura-del-repositorio-y-arquitectura)
3. [Patrones de Diseño Implementados](#3-patrones-de-diseño-implementados)
4. [Diagramas de Diseño de Sistemas](#4-diagramas-de-diseño-de-sistemas)
5. [Instrucciones de Ejecución Local](#5-instrucciones-de-ejecución-local)
   - [5.1. Base de Datos PostgreSQL y Ejecución del Seed](#51-base-de-datos-postgresql-y-ejecución-del-seed)
   - [5.2. Backend (API REST Spring Boot)](#52-backend-api-rest-spring-boot)
   - [5.3. Frontend (Aplicación Web Next.js)](#53-frontend-aplicación-web-nextjs)
6. [Credenciales y Datos de Prueba del Seed](#6-credenciales-y-datos-de-prueba-del-seed)
7. [Pruebas Unitarias y Cobertura (JUnit 5, Mockito y JaCoCo)](#7-pruebas-unitarias-y-cobertura-junit-5-mockito-y-jacoco)
8. [Endpoints de la API REST por Caso de Uso](#8-endpoints-de-la-api-rest-por-caso-de-uso)
9. [Ejemplos Prácticos de Prueba por Caso de Uso (cURL)](#9-ejemplos-prácticos-de-prueba-por-caso-de-uso-curl)

---

## 1. Tecnologías y Requisitos Previos

### Stack Tecnológico
- **Backend (`/api`):** Java 21, Spring Boot 4.2.0 (`webmvc`, `data-jpa`, `validation`), Hibernate/JPA con **Patrón DAO**, Apache POI 5.4.0 (exportación `.xls`), SpringDoc OpenAPI 3.0.0 (**Swagger UI**), Lombok, Maven Wrapper (`mvnw`).
- **Base de Datos (`/database`):** PostgreSQL 16 (orquestado con Docker Compose o instalación local).
- **Frontend (`/frontend`):** Next.js 16 (App Router), React 19, TypeScript 5, Tailwind CSS 4.
- **Testing:** JUnit 5, Mockito y JaCoCo 0.8.12.

### Requisitos Previos para Ejecutar Localmente
- **JDK 21** instalado y variable `JAVA_HOME` configurada apuntando al JDK 21.
- **Docker y Docker Compose** (recomendado para levantar PostgreSQL 16 en un comando) o una instancia local de **PostgreSQL 16+** en el puerto `5432`.
- **Node.js 20+** y **npm**.

---

## 2. Estructura del Repositorio y Arquitectura

El sistema separa estrictamente la capa de presentación web (`/frontend`), la lógica de negocio y API REST (`/api`) y el acceso a datos mediante el **Patrón DAO** sobre PostgreSQL (`/database`):

```text
TP-DESO-2026/
├── api/                                # Backend Spring Boot (Java 21)
│   ├── pom.xml                         # Dependencias Maven y plugin JaCoCo
│   └── src/
│       ├── main/java/com/deso/api/
│       │   ├── auditoria/              # Entidades, DAOs y GestorDeAuditoria
│       │   ├── common/                 # Configuración CORS, OpenAPI/Swagger, Scheduling
│       │   ├── competencia/            # CU12, CU13 (+ subpaquete dto/)
│       │   ├── configuracion/          # Parámetros globales del sistema (DAO + Entidad)
│       │   ├── cuestionario/           # CU26, CU32 (+ dto/, builder/, state/)
│       │   ├── evaluacion/             # CU25 (+ dto/, exportacion/ Adapter Excel)
│       │   ├── excepciones/            # Manejo centralizado REST (@RestControllerAdvice)
│       │   ├── factor/                 # CU16, CU17 (+ subpaquete dto/)
│       │   ├── opcionrespuesta/        # CU24, CU29, CU30, CU31 (+ subpaquete dto/)
│       │   ├── ordenmerito/            # CU28 (+ dto/, builder/, reporte/)
│       │   ├── pregunta/               # CU20, CU21, CU22, CU23 (+ subpaquete dto/)
│       │   ├── puesto/                 # CU09 (+ subpaquete dto/)
│       │   └── usuario/                # CU01, CU06 (+ dto/, strategy/, adapter/)
│       └── test/java/com/deso/api/     # Tests unitarios de servicios con JUnit 5 + Mockito
├── database/
│   ├── 01_schema.sql                   # Script DDL de creación de tablas, restricciones e índices
│   ├── 02_seed.sql                     # Script DML de datos iniciales para probar todos los CUs
│   └── ejemplo_candidatos.csv          # Archivo CSV de ejemplo (11 columnas) para probar CU06
├── docs/
│   └── diagramas/                      # Diagramas UML (Clases, Secuencia, Despliegue) y DER
├── frontend/                           # Aplicación web Next.js (App Router + TypeScript)
│   ├── app/                            # Pantallas por Caso de Uso (/ingreso, /candidatos, etc.)
│   ├── components/                     # Barra de navegación por rol y alertas reutilizables
│   └── lib/                            # Clientes HTTP desacoplados hacia la API REST
└── docker-compose.yml                  # Servicio PostgreSQL 16 con carga automática de schema + seed
```

Cada módulo de dominio dentro de `com.deso.api` respeta una convención uniforme:
- **Raíz del paquete:** Entidades JPA, enumeraciones de dominio, interfaces `I*DAO` con sus implementaciones `*DAOImpl`, servicio de negocio (`Gestor*`) y controlador REST (`*Controller` / `*Controlador`).
- **`dto/`:** Objetos de transferencia de datos de entrada (con validaciones `jakarta.validation`) y salida.
- **Subpaquetes de patrones (`strategy/`, `adapter/`, `builder/`, `state/`, `exportacion/`, `reporte/`):** Interfaces e implementaciones de los patrones de diseño aplicados.

---

## 3. Patrones de Diseño Implementados

Además del **Patrón DAO** exigido para toda la capa de persistencia, se seleccionaron e implementaron **cuatro patrones de diseño GoF** (abarcando categorías creacional, estructural y de comportamiento):

| Patrón | Categoría | Ubicación en el Código | Propósito en el Sistema |
| :--- | :--- | :--- | :--- |
| **DAO (Data Access Object)** | Persistencia | `I*DAO` y `*DAOImpl` en todos los módulos | Aísla por completo a los gestores de negocio de las consultas JPQL y operaciones de `EntityManager`. |
| **Strategy** | Comportamiento | `com.deso.api.usuario.strategy` (`EstrategiaAutenticacion`, `EstrategiaAutenticacionConsultor`, `EstrategiaAutenticacionCandidato`) | Resuelve polimórficamente la autenticación en **CU01** según `TipoDeLogueo` (validación LDAP + rol activo para Consultor vs. documento + clave + cupo de accesos para Candidato). |
| **Adapter** | Estructural | `com.deso.api.evaluacion.exportacion` (`Exportable`, `AdaptadorExcel`) y `com.deso.api.usuario.adapter` (`IAdaptadorLDAP`, `AdaptadorLDAPImpl`) | Desacopla el dominio de librerías y servicios externos: adapta Apache POI (`HSSFWorkbook`) para exportar planillas `.xls` en **CU25** y adapta la autenticación contra el directorio LDAP en **CU01**. |
| **State** | Comportamiento | `com.deso.api.cuestionario.state` (`EstadoCuestionarioState`, `EstadoCuestionarioStateFactory` y 5 estados concretos) | Encapsula las reglas y transiciones válidas del ciclo de vida del cuestionario (`ACTIVO` → `EN_PROCESO` → `COMPLETO` / `INCOMPLETO` / `SIN_CONTESTAR`) en **CU26** y **CU32**. |
| **Builder** | Creacional | `com.deso.api.cuestionario.builder.CuestionarioBuilder` y `com.deso.api.ordenmerito.builder.OrdenDeMeritoBuilder` | Ensambla paso a paso estructuras complejas: el sorteo aleatorio de 2 preguntas por factor particionado en bloques (**CU26**) y la clasificación/ordenamiento con desempates del Orden de Mérito en escala 0–100 (**CU28**). |

---

## 4. Diagramas de Diseño de Sistemas

Los artefactos elaborados para el Trabajo Práctico de Diseño de Sistemas se encuentran incluidos dentro del repositorio en [`docs/diagramas/`](docs/diagramas) (tanto en formato vectorial `.svg` como en código fuente PlantUML `.txt`):

- **Diagrama de Clases (con DAO y DTO):** [`docs/diagramas/Diagrama_Clases/Diagrama_Clases.svg`](docs/diagramas/Diagrama_Clases/Diagrama_Clases.svg)
- **Diagrama Entidad-Relación (DER):** [`docs/diagramas/Diagrama_ER/Diagrama_ER.svg`](docs/diagramas/Diagrama_ER/Diagrama_ER.svg)
- **Diagrama de Despliegue:** [`docs/diagramas/Diagrama_Despliegue/DiagramaDeDespliegue.svg`](docs/diagramas/Diagrama_Despliegue/DiagramaDeDespliegue.svg)
- **Diagramas de Secuencia:**
  - **CU20 — Gestionar Preguntas:** [`docs/diagramas/Diagrama_Secuencia/CU020/CU020_GestionarPreguntas.svg`](docs/diagramas/Diagrama_Secuencia/CU020/CU020_GestionarPreguntas.svg)
  - **CU21 — Dar de Alta Pregunta:** [`docs/diagramas/Diagrama_Secuencia/CU021/CU021_DarAltaPregunta.svg`](docs/diagramas/Diagrama_Secuencia/CU021/CU021_DarAltaPregunta.svg)
  - **CU25 — Evaluar Candidatos:** [`docs/diagramas/Diagrama_Secuencia/CU025/CU025_EvaluarCandidatos.svg`](docs/diagramas/Diagrama_Secuencia/CU025/CU025_EvaluarCandidatos.svg)
  - **CU26 — Completar Cuestionario:** [`docs/diagramas/Diagrama_Secuencia/CU026/CU026_CompletarCuestionario.svg`](docs/diagramas/Diagrama_Secuencia/CU026/CU026_CompletarCuestionario.svg)
  - **CU28 — Emitir Orden de Mérito:** [`docs/diagramas/Diagrama_Secuencia/CU028/CU028_EmitirOrdenDeMerito.svg`](docs/diagramas/Diagrama_Secuencia/CU028/CU028_EmitirOrdenDeMerito.svg)

---

## 5. Instrucciones de Ejecución Local

### 5.1. Base de Datos PostgreSQL y Ejecución del Seed

#### Opción A — Con Docker Compose (Recomendada)

Desde la raíz del repositorio (`TP-DESO-2026/`), levantar el contenedor de PostgreSQL 16:

```bash
docker compose up -d
```

> Al inicializarse por primera vez el volumen `postgres_data`, el contenedor `capitalhumano-deso-db` ejecuta automáticamente en orden:
> 1. `database/01_schema.sql` (creación de las 22 tablas, constraints e índices).
> 2. `database/02_seed.sql` (carga completa de datos iniciales para probar todos los CUs).

**Comando para re-ejecutar manualmente el esquema y el archivo de seed sobre el contenedor activo:**

- En **Linux / macOS / Git Bash**:
  ```bash
  docker exec -i capitalhumano-deso-db psql -U postgres -d capitalhumano < database/01_schema.sql
  docker exec -i capitalhumano-deso-db psql -U postgres -d capitalhumano < database/02_seed.sql
  ```
- En **Windows PowerShell**:
  ```powershell
  Get-Content .\database\01_schema.sql -Encoding UTF8 | docker exec -i capitalhumano-deso-db psql -U postgres -d capitalhumano
  Get-Content .\database\02_seed.sql -Encoding UTF8 | docker exec -i capitalhumano-deso-db psql -U postgres -d capitalhumano
  ```
- O bien recreando el volumen desde cero:
  ```bash
  docker compose down -v
  docker compose up -d
  ```

#### Opción B — Con PostgreSQL Local (sin Docker)

1. Crear la base de datos `capitalhumano` (usuario `postgres`, contraseña `password`, puerto `5432`, o configurar las variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
2. Ejecutar los scripts de esquema y seed mediante `psql`:

```bash
createdb -h localhost -p 5432 -U postgres capitalhumano
psql -h localhost -p 5432 -U postgres -d capitalhumano -f database/01_schema.sql
psql -h localhost -p 5432 -U postgres -d capitalhumano -f database/02_seed.sql
```

---

### 5.2. Backend (API REST Spring Boot)

Posicionarse en la carpeta `api/` y ejecutar con Maven Wrapper:

- En **Linux / macOS**:
  ```bash
  cd api
  ./mvnw spring-boot:run
  ```
- En **Windows PowerShell / CMD**:
  ```powershell
  cd api
  .\mvnw.cmd spring-boot:run
  ```

La API quedará escuchando en **`http://localhost:8080`** (con validación automática del esquema relacional `spring.jpa.hibernate.ddl-auto=validate`).

- **Documentación interactiva Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
- **Especificación OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

*(Variables de entorno opcionales admitidas por `application.properties`: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `CORS_ORIGINS`, `OUTPUT_DIR`).*

---

### 5.3. Frontend (Aplicación Web Next.js)

En otra terminal, posicionarse en la carpeta `frontend/`, instalar dependencias e iniciar el servidor de desarrollo:

- En **Linux / macOS / CMD**:
  ```bash
  cd frontend
  npm install
  npm run dev
  ```
- En **Windows PowerShell** *(si la política de ejecución restringe scripts `.ps1`, usar `npm.cmd`)*:
  ```powershell
  cd frontend
  npm.cmd install
  npm.cmd run dev
  ```

Abrir en el navegador **`http://localhost:3000`**.

*(Por defecto consume `http://localhost:8080`; puede personalizarse definiendo `NEXT_PUBLIC_API_URL`).*

#### Mapa de Pantallas en Next.js

| Ruta Frontend | Casos de Uso Cubiertos | Perfil |
| :--- | :--- | :--- |
| `/ingreso` | **CU01** — Autenticar usuario (Consultor LDAP y Candidato con documento + clave) | Público |
| `/candidatos` | **CU06** — Importar candidatos desde CSV + búsqueda filtrada de nómina | Consultor |
| `/puestos` | **CU09** — Dar de alta puesto/función con competencias ponderadas (0 a 10) y búsqueda | Consultor |
| `/competencias` | **CU12 / CU13** — Consultar y dar de alta competencias técnicas o actitudinales | Consultor |
| `/factores` | **CU16 / CU17** — Consultar y dar de alta factores vinculados a competencias | Consultor |
| `/opciones-respuesta` | **CU24 / CU29 / CU30 / CU31** — Gestionar, crear, modificar y dar de baja opciones de respuesta | Consultor |
| `/preguntas` | **CU20 / CU21 / CU22 / CU23** — Buscar, crear, modificar y dar de baja lógica preguntas | Consultor |
| `/evaluaciones` | **CU25** — Evaluar candidatos, validar competencias evaluables, generar claves y exportar `.xls` | Consultor |
| `/cuestionario` | **CU26** — Completar cuestionario por bloques sin retroceso con cronómetro en vivo | Candidato |
| `/orden-merito` | **CU28** — Emitir Orden de Mérito (escala 0–100) y vista HTML imprimible | Consultor |

---

## 6. Credenciales y Datos de Prueba del Seed

El archivo `database/02_seed.sql` deja precargados todos los escenarios listos para probar sin pasos manuales previos:

### Usuarios Consultores (LDAP — CU01)
| Usuario | Contraseña | Rol | `idUsuario` |
| :--- | :--- | :--- | :--- |
| `ADMIN` | `admin123` | `CONSULTOR` (Tomás Salas, Legajo `1001`) | `2` |
| `CONSULTOR1` | `consultor123` | `CONSULTOR` (Maia González, Legajo `1002`) | `3` |

### Candidato con Cuestionario Activo (CU01 + CU26)
| Candidato | Tipo Doc | Nro Documento | Clave de Acceso | Legajo | Estado Cuestionario |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `MARTIN GOMEZ` | `DNI` | `40333444` | `ABCD1234` | `5003` | `ACTIVO` (`idCuestionario = 5`, Puesto `301`) |

### Escenarios Adicionales Precargados
- **CU06 (Importación CSV):** Archivo listo para subir en [`database/ejemplo_candidatos.csv`](database/ejemplo_candidatos.csv) (actualiza candidatos existentes y da de alta nuevos legajos `5008`, `5009`, `5010`).
- **CU25 (Evaluar Candidatos):**
  - Candidatos activos libres (sin cuestionario en curso): Legajo `5001` (`JUAN PEREZ`) y Legajo `5002` (`LUCIA FERNANDEZ`).
  - Puesto **`301` (`DESARROLLADOR JAVA SSR`)**: Todas sus competencias (`101` y `102`) poseen factores con $\ge 2$ preguntas activas → **100% evaluable**.
  - Puesto **`302` (`ARQUITECTO DEVOPS`)**: Requiere la competencia `103` (`ARQUITECTURA CLOUD`), cuyo factor `204` tiene una sola pregunta → permite verificar la alerta de **competencia no evaluable**.
- **CU28 (Emitir Orden de Mérito):**
  - El Puesto **`301`** ya cuenta con la **Evaluación `#1`** (`idEvaluacion = 1`) cerrada con 4 postulantes en distintos estados:
    1. `SOFIA MARTINEZ` (`COMPLETO` — **Aprobada 1°**, puntaje `100.00`).
    2. `DIEGO LOPEZ` (`COMPLETO` — **Aprobado 2°**, puntaje `75.00`).
    3. `VALENTINA DIAZ` (`COMPLETO` — **No Aprobada**, no alcanza el mínimo en Backend Java).
    4. `MATEO SANCHEZ` (`SIN_CONTESTAR` — listado en sección **Resto de Candidatos**).

---

## 7. Pruebas Unitarias y Cobertura (JUnit 5, Mockito y JaCoCo)

La capa de servicios (`Gestor*`) cuenta con **64 tests unitarios** aislados con **JUnit 5** y **Mockito**, configurados junto con el plugin **JaCoCo** para generar automáticamente el reporte de cobertura en la fase `test`.

### Comandos para Ejecutar las Pruebas Unitarias

- **Ejecutar todos los tests unitarios de la capa de servicios (no requiere PostgreSQL encendido):**
  - Linux / macOS:
    ```bash
    cd api
    ./mvnw clean test -Dtest="*Gestor*Test"
    ```
  - Windows PowerShell:
    ```powershell
    cd api
    .\mvnw.cmd clean test "-Dtest=*Gestor*Test"
    ```

- **Ejecutar la suite completa incluyendo el test de integración de contexto JPA (`ApiApplicationTests`, con PostgreSQL levantado):**
  - Linux / macOS:
    ```bash
    cd api
    ./mvnw clean test
    ```
  - Windows PowerShell:
    ```powershell
    cd api
    .\mvnw.cmd clean test
    ```

### Reporte de Cobertura JaCoCo

Al finalizar el comando anterior, JaCoCo genera el reporte HTML interactivo y el CSV en:
- **HTML:** `api/target/site/jacoco/index.html`
- **CSV:** `api/target/site/jacoco/jacoco.csv`

El enunciado exige un mínimo de **80% de cobertura en al menos 3 archivos de la capa de servicio**; el proyecto supera el **80% en 11 clases de servicio (`Gestor*`)**:

| Servicio (`Gestor`) | Cobertura de Instrucciones | Cobertura de Líneas | Líneas Cubiertas |
| :--- | :---: | :---: | :---: |
| `GestorAutenticacion` (+ `EstrategiaAutenticacion*`) | **100.00%** | **100.00%** | 49 / 49 |
| `GestorDeCompetencias` | **100.00%** | **100.00%** | 49 / 49 |
| `GestorDeFinalizacionCuestionarios` | **100.00%** | **100.00%** | 34 / 34 |
| `GestorDeFactores` | **99.09%** | **100.00%** | 77 / 77 |
| `GestorPuestos` | **97.99%** | **98.84%** | 85 / 86 |
| `GestorOpcionesDeRespuestas` | **96.45%** | **97.08%** | 133 / 137 |
| `GestorDeEvaluaciones` | **94.13%** | **95.71%** | 223 / 233 |
| `GestorDeOrdenDeMerito` | **92.54%** | **94.78%** | 218 / 230 |
| `GestorCandidatos` | **93.25%** | **92.50%** | 222 / 240 |
| `GestorDeCuestionario` | **85.42%** | **87.47%** | 321 / 367 |
| `GestorDePreguntas` | **82.87%** | **84.02%** | 163 / 194 |

---

## 8. Endpoints de la API REST por Caso de Uso

Base URL local: `http://localhost:8080`

| Caso de Uso | Método | Endpoint | Descripción |
| :--- | :---: | :--- | :--- |
| **CU01** · Autenticar usuario | `POST` | `/api/auth/consultor` | Autentica un Consultor contra LDAP y verifica rol activo. |
| **CU01** · Autenticar usuario | `POST` | `/api/auth/candidato` | Autentica un Candidato por documento y clave de cuestionario activo. |
| **CU01** · Sesión de usuario | `GET` | `/api/auth/usuarios/{idUsuario}` | Obtiene los datos del usuario y su rol activo por ID. |
| **CU06** · Importar candidatos | `POST` | `/api/candidatos/importar` | Importa archivo CSV (`multipart/form-data`, campo `archivo`, `idUsuario` opcional). |
| **CU06** · Consultar candidatos | `GET` | `/api/candidatos` | Lista candidatos filtrando opcionalmente por `nombre`, `apellido`, `nroCandidato`. |
| **CU09** · Dar de alta puesto | `POST` | `/api/puestos` | Registra un puesto activo con empresa y competencias ponderadas (0 a 10). |
| **CU09** · Consultar puestos | `GET` | `/api/puestos` | Busca puestos activos por `codigo`, `nombre` y `empresa`. |
| **CU09** · Detalle / Empresas | `GET` | `/api/puestos/{codigo}` · `/api/puestos/empresas` | Obtiene detalle de un puesto por código o listado de empresas activas. |
| **CU12** · Consultar competencias | `GET` | `/api/competencias` · `/api/competencias/{codigo}` | Lista competencias activas (filtro opcional `nombre`) o busca por código. |
| **CU13** · Dar de alta competencia | `POST` | `/api/competencias` | Crea una nueva competencia (`TECNICA` o `ACTITUDINAL`) con auditoría. |
| **CU16** · Consultar factores | `GET` | `/api/factores` · `/api/factores/competencia/{cod}` | Lista factores activos filtrando por `nombre` y/o `codigoCompetencia`. |
| **CU17** · Dar de alta factor | `POST` | `/api/factores` | Crea un factor asociado a una competencia activa validando unicidad y orden. |
| **CU24** · Gestionar opciones resp. | `GET` | `/api/opciones-respuesta` · `/api/opciones-respuesta/{id}` | Lista escalas de opciones de respuesta activas y sus ítems ordenados. |
| **CU29** · Alta opción de respuesta | `POST` | `/api/opciones-respuesta` | Crea una opción de respuesta con al menos 2 ítems consecutivos desde 1. |
| **CU30** · Modificar opción resp. | `PUT` | `/api/opciones-respuesta/{id}` | Modifica descripción e ítems (bloquea cantidad si ya está en uso). |
| **CU31** · Baja opción de respuesta | `DELETE` | `/api/opciones-respuesta/{id}` | Ejecuta baja lógica con auditoría si no está asociada a preguntas activas. |
| **CU20** · Gestionar preguntas | `GET` | `/api/preguntas` | Busca preguntas activas por `codigoCompetencia`, `codigoFactor` y/o `nombre`. |
| **CU20** · Catálogos auxiliares | `GET` | `/api/preguntas/catalogos/competencias` (y `.../factores`, `.../opciones-respuesta`) | Endpoints de soporte para poblar selectores del módulo de preguntas. |
| **CU21** · Dar de alta pregunta | `POST` | `/api/preguntas` | Crea una pregunta verificando que las ponderaciones de sus opciones sumen `10.0`. |
| **CU22** · Modificar pregunta | `PUT` | `/api/preguntas/{idPregunta}` | Modifica una pregunta preservando trazabilidad histórica de opciones. |
| **CU23** · Dar de baja pregunta | `DELETE` | `/api/preguntas/{idPregunta}` | Realiza la baja lógica de la pregunta y registra auditoría (`idUsuario`). |
| **CU25** · Evaluar candidatos | `GET` | `/api/evaluaciones/candidatos` | Busca candidatos activos disponibles para evaluar. |
| **CU25** · Verificar cuestionarios | `POST` | `/api/evaluaciones/candidatos/verificar-activos` | Detecta cuáles legajos ya poseen un cuestionario `ACTIVO` o `EN_PROCESO`. |
| **CU25** · Puestos y evaluabilidad | `GET` | `/api/evaluaciones/puestos` · `/api/evaluaciones/puestos/{codigo}/competencias-no-evaluables` | Lista puestos y verifica si alguna competencia carece de factores con $\ge 2$ preguntas. |
| **CU25** · Previsualizar claves | `POST` | `/api/evaluaciones/claves` | Genera claves alfanuméricas únicas de 8 caracteres para los legajos indicados. |
| **CU25** · Confirmar evaluación | `POST` | `/api/evaluaciones` | Persiste la evaluación y sus cuestionarios en estado `ACTIVO` con auditoría. |
| **CU25** · Exportar claves a Excel | `POST` | `/api/evaluaciones/exportar-excel` | Descarga planilla binaria `.xls` con los candidatos evaluados y sus claves. |
| **CU26** · Acceso a cuestionario | `POST` | `/api/cuestionarios/acceso` (o `GET /api/cuestionarios/activo/{legajo}`) | Valida acceso del candidato y devuelve instrucciones, intentos y tiempo límite. |
| **CU26** · Iniciar / Retomar | `POST` | `/api/cuestionarios/{idCuestionario}/iniciar` | Construye los bloques aleatorios (primer ingreso) y entrega el bloque pendiente. |
| **CU26** · Guardar bloque | `POST` | `/api/cuestionarios/{idCuestionario}/bloques/{nroBloque}/respuestas` | Persiste respuestas del bloque sin permitir retroceso; al terminar calcula puntajes. |
| **CU26** · Finalizar por tiempo | `POST` | `/api/cuestionarios/{idCuestionario}/finalizar` | Fuerza el cierre cuando expira el cronómetro del cuestionario. |
| **CU32** · Procesar vencidos | `POST` | `/api/cuestionarios/procesar-vencidos` | Cierra cuestionarios vencidos (`SIN_CONTESTAR` / `INCOMPLETO`) y audita el proceso. |
| **CU28** · Puestos y evaluaciones | `GET` | `/api/orden-merito/puestos` · `/api/orden-merito/puestos/{codigoPuesto}/evaluaciones` | Consulta puestos evaluados y sus lotes de evaluación disponibles. |
| **CU28** · Emitir Orden de Mérito | `POST` | `/api/orden-merito/puestos/{codigoPuesto}/generar` | Calcula el Orden de Mérito (Aprobados, No Aprobados y Resto) en escala 0–100. |
| **CU28** · Imprimir reporte | `POST` | `/api/orden-merito/imprimir` | Genera documento HTML autocontenido listo para impresión o guardado en PDF. |

---

## 9. Ejemplos Prácticos de Prueba por Caso de Uso (cURL)

Con la base de datos inicializada con `02_seed.sql` y el backend corriendo en `http://localhost:8080`, pueden ejecutarse directamente los siguientes ejemplos:

### CU01 — Autenticar Usuario (Consultor y Candidato)

```bash
# Ingreso de Consultor (LDAP)
curl -X POST http://localhost:8080/api/auth/consultor \
  -H "Content-Type: application/json" \
  -d '{"nombreUsuario":"ADMIN","contrasena":"admin123"}'

# Ingreso de Candidato con cuestionario ACTIVO
curl -X POST http://localhost:8080/api/auth/candidato \
  -H "Content-Type: application/json" \
  -d '{"tipoDocumento":"DNI","nroDocumento":"40333444","claveAcceso":"ABCD1234"}'
```

### CU06 — Importar Candidatos desde CSV

```bash
curl -X POST "http://localhost:8080/api/candidatos/importar?idUsuario=2" \
  -F "archivo=@database/ejemplo_candidatos.csv"
```

### CU13 — Dar de Alta Competencia

```bash
curl -X POST http://localhost:8080/api/competencias \
  -H "Content-Type: application/json" \
  -d '{
    "codigo": 104,
    "nombre": "SEGURIDAD DE APLICACIONES",
    "descripcion": "APLICACION DE BUENAS PRACTICAS OWASP Y VALIDACION DE ENTRADAS",
    "tipo": "TECNICA",
    "idUsuario": 2
  }'
```

### CU17 — Dar de Alta Factor

```bash
curl -X POST http://localhost:8080/api/factores \
  -H "Content-Type: application/json" \
  -d '{
    "codigoCompetencia": 101,
    "codigo": 205,
    "nombre": "TESTING UNITARIO CON JUNIT Y MOCKITO",
    "descripcion": "DISENO DE PRUEBAS AISLADAS CON DOBLES DE PRUEBA Y ALTA COBERTURA",
    "nroOrden": 3,
    "idUsuario": 2
  }'
```

### CU24 y CU29 — Gestionar y Dar de Alta Opción de Respuesta

```bash
# CU24 - Listar opciones de respuesta activas
curl "http://localhost:8080/api/opciones-respuesta?nombre=ESCALA"

# CU29 - Dar de alta nueva opción de respuesta
curl -X POST http://localhost:8080/api/opciones-respuesta \
  -H "Content-Type: application/json" \
  -d '{
    "nombre": "GRADO DE ACUERDO",
    "descripcion": "ESCALA DE TRES NIVELES DE ACUERDO",
    "idUsuario": 2,
    "items": [
      {"ordenVisualizacion": 1, "descripcion": "EN DESACUERDO"},
      {"ordenVisualizacion": 2, "descripcion": "NEUTRAL"},
      {"ordenVisualizacion": 3, "descripcion": "DE ACUERDO"}
    ]
  }'
```

### CU09 — Dar de Alta Puesto

```bash
curl -X POST http://localhost:8080/api/puestos \
  -H "Content-Type: application/json" \
  -d '{
    "codigo": 304,
    "nombre": "LIDER TECNICO BACKEND",
    "nombreEmpresa": "TECHSOLUTIONS SA",
    "descripcion": "LIDERAZGO DE ARQUITECTURA SPRING BOOT Y MENTORIA DE EQUIPO",
    "idUsuario": 2,
    "competencias": [
      {"codigoCompetencia": 101, "puntajeMinimo": 4.5},
      {"codigoCompetencia": 102, "puntajeMinimo": 4.0}
    ]
  }'
```

### CU20, CU21, CU22 y CU23 — Gestión Completa de Preguntas

```bash
# CU20 - Buscar preguntas por competencia
curl "http://localhost:8080/api/preguntas?codigoCompetencia=101"

# CU21 - Dar de alta pregunta (la suma de ponderaciones debe ser exactamente 10.0)
curl -X POST http://localhost:8080/api/preguntas \
  -H "Content-Type: application/json" \
  -d '{
    "codigoFactor": 201,
    "nombre": "ENCAPSULAMIENTO Y SOLID",
    "pregunta": "¿COMO APLICA LOS PRINCIPIOS SOLID EN EL DISENO DE SERVICIOS?",
    "descripcion": "EVALUA DISENO ORIENTADO A OBJETOS",
    "idOpcionDeRespuesta": 1,
    "idUsuario": 2,
    "opciones": [
      {"idItemOpcion": 1, "ponderacion": 0.0},
      {"idItemOpcion": 2, "ponderacion": 1.0},
      {"idItemOpcion": 3, "ponderacion": 3.0},
      {"idItemOpcion": 4, "ponderacion": 6.0}
    ]
  }'

# CU22 - Modificar pregunta existente (ejemplo idPregunta = 9 recién creada)
curl -X PUT http://localhost:8080/api/preguntas/9 \
  -H "Content-Type: application/json" \
  -d '{
    "codigoFactor": 201,
    "nombre": "ENCAPSULAMIENTO Y PRINCIPIOS SOLID",
    "pregunta": "¿COMO APLICA ENCAPSULAMIENTO Y SOLID EN LA CAPA DE NEGOCIO?",
    "descripcion": "EVALUA CALIDAD DE DISENO OO",
    "idOpcionDeRespuesta": 1,
    "idUsuario": 2,
    "opciones": [
      {"idItemOpcion": 1, "ponderacion": 0.0},
      {"idItemOpcion": 2, "ponderacion": 2.0},
      {"idItemOpcion": 3, "ponderacion": 3.0},
      {"idItemOpcion": 4, "ponderacion": 5.0}
    ]
  }'

# CU23 - Dar de baja lógica una pregunta con auditoría
curl -X DELETE "http://localhost:8080/api/preguntas/9?idUsuario=2"
```

### CU25 — Evaluar Candidatos y Exportar Claves a Excel

```bash
# 1. Generar claves únicas de 8 caracteres para los candidatos libres (legajos 5001 y 5002)
curl -X POST http://localhost:8080/api/evaluaciones/claves \
  -H "Content-Type: application/json" \
  -d '{"legajos":[5001,5002]}'

# 2. Confirmar la evaluación para el puesto 301
curl -X POST http://localhost:8080/api/evaluaciones \
  -H "Content-Type: application/json" \
  -d '{
    "codigoPuesto": 301,
    "idUsuario": 2,
    "claves": [
      {
        "apellido": "PEREZ",
        "nombre": "JUAN",
        "tipoDocumento": "DNI",
        "nroDocumento": "40111222",
        "nroCandidato": 5001,
        "claveAcceso": "CLAV5001"
      },
      {
        "apellido": "FERNANDEZ",
        "nombre": "LUCIA",
        "tipoDocumento": "DNI",
        "nroDocumento": "40222333",
        "nroCandidato": 5002,
        "claveAcceso": "CLAV5002"
      }
    ]
  }'

# 3. Exportar planilla Excel (.xls) de candidatos con sus claves
curl -X POST http://localhost:8080/api/evaluaciones/exportar-excel \
  -H "Content-Type: application/json" \
  -o candidatos_claves.xls \
  -d '{
    "nombreFuncion": "DESARROLLADOR JAVA SSR",
    "claves": [
      {
        "apellido": "PEREZ",
        "nombre": "JUAN",
        "tipoDocumento": "DNI",
        "nroDocumento": "40111222",
        "nroCandidato": 5001,
        "claveAcceso": "CLAV5001"
      }
    ]
  }'
```

### CU26 — Completar Cuestionario

```bash
# 1. Acceder al cuestionario activo del candidato Martín Gómez (idCuestionario = 5)
curl -X POST http://localhost:8080/api/cuestionarios/acceso \
  -H "Content-Type: application/json" \
  -d '{"tipoDocumento":"DNI","nroDocumento":"40333444","claveAcceso":"ABCD1234"}'

# 2. Iniciar el cuestionario y obtener las preguntas e idOpcion del Bloque 1
curl -X POST http://localhost:8080/api/cuestionarios/5/iniciar

# 3. Enviar las respuestas del Bloque 1 (reemplazar idBloquePregunta e idOpcion según lo devuelto en el paso 2)
curl -X POST http://localhost:8080/api/cuestionarios/5/bloques/1/respuestas \
  -H "Content-Type: application/json" \
  -d '{
    "respuestas": [
      {"idBloquePregunta": 19, "idOpcion": 4},
      {"idBloquePregunta": 20, "idOpcion": 8},
      {"idBloquePregunta": 21, "idOpcion": 16},
      {"idBloquePregunta": 22, "idOpcion": 24}
    ]
  }'
```

### CU28 — Emitir e Imprimir Orden de Mérito

```bash
# 1. Consultar las evaluaciones disponibles del puesto 301
curl http://localhost:8080/api/orden-merito/puestos/301/evaluaciones

# 2. Generar el Orden de Mérito para la Evaluación #1 (idEvaluacion = 1)
curl -X POST http://localhost:8080/api/orden-merito/puestos/301/generar \
  -H "Content-Type: application/json" \
  -d '{"idsEvaluaciones":[1],"idUsuario":2}'
```
