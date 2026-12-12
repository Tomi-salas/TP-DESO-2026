export const API_BASE_URL =
  process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

export class ApiError extends Error {
  status: number;
  fieldErrors?: Record<string, string>;

  constructor(
    message: string,
    status: number,
    fieldErrors?: Record<string, string>
  ) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

async function requestJson<T>(
  path: string,
  options?: RequestInit
): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...(options?.headers ?? {}),
    },
  });

  if (!response.ok) {
    let mensaje = `Error HTTP ${response.status}`;
    let fieldErrors: Record<string, string> | undefined;
    try {
      const errBody = await response.json();
      if (errBody?.message) {
        mensaje = errBody.message;
      }
      if (errBody?.fieldErrors) {
        fieldErrors = errBody.fieldErrors;
      }
    } catch {
      // Ignorar si el cuerpo no es JSON
    }
    throw new ApiError(mensaje, response.status, fieldErrors);
  }

  return (await response.json()) as T;
}

// ============================================================================
// Tipos y cliente REST — CU 25: Evaluar Candidatos
// ============================================================================

export interface CandidatoParaEvaluarDTO {
  legajo: number;
  nombre: string;
  apellido: string;
  tipoDocumento: string;
  nroDocumento: string;
  email?: string;
}

export interface PuestoCompetenciaResumenDTO {
  codigoCompetencia: number;
  nombreCompetencia: string;
  puntajeMinimo: number;
}

export interface PuestoEvaluacionDTO {
  codigo: number;
  nombre: string;
  nombreEmpresa: string;
  descripcion: string;
  competencias: PuestoCompetenciaResumenDTO[];
}

export interface CompetenciaNoEvaluableDTO {
  idCompetencia: number;
  codigo: number;
  nombre: string;
  descripcion: string;
  tipo: "TECNICA" | "ACTITUDINAL";
  estaActivo: boolean;
}

export interface ClavesCandidatoDTO {
  apellido: string;
  nombre: string;
  tipoDocumento: string;
  nroDocumento: string;
  nroCandidato: number;
  claveAcceso: string;
}

export interface EvaluacionCreadaDTO {
  idEvaluacion: number;
  nroEvaluacion: number;
  codigoPuesto: number;
  nombrePuesto: string;
  nombreEmpresa: string;
  cantidadCuestionarios: number;
  mensaje: string;
  nombreArchivoSugerido: string;
  claves: ClavesCandidatoDTO[];
}

export async function buscarCandidatosEvaluacion(filtros: {
  nombre?: string;
  apellido?: string;
  nroCandidato?: string;
}): Promise<CandidatoParaEvaluarDTO[]> {
  const params = new URLSearchParams();
  if (filtros.nombre) params.set("nombre", filtros.nombre);
  if (filtros.apellido) params.set("apellido", filtros.apellido);
  if (filtros.nroCandidato) params.set("nroCandidato", filtros.nroCandidato);
  const qs = params.toString();
  return requestJson<CandidatoParaEvaluarDTO[]>(
    `/api/evaluaciones/candidatos${qs ? `?${qs}` : ""}`
  );
}

export async function verificarCuestionariosActivos(
  legajos: number[]
): Promise<CandidatoParaEvaluarDTO[]> {
  return requestJson<CandidatoParaEvaluarDTO[]>(
    "/api/evaluaciones/candidatos/verificar-activos",
    {
      method: "POST",
      body: JSON.stringify({ legajos }),
    }
  );
}

export async function obtenerPuestosEvaluacion(): Promise<
  PuestoEvaluacionDTO[]
> {
  return requestJson<PuestoEvaluacionDTO[]>("/api/evaluaciones/puestos");
}

export async function verificarCompetenciasNoEvaluables(
  codigoPuesto: number
): Promise<CompetenciaNoEvaluableDTO[]> {
  return requestJson<CompetenciaNoEvaluableDTO[]>(
    `/api/evaluaciones/puestos/${codigoPuesto}/competencias-no-evaluables`
  );
}

export async function generarClavesCandidatos(
  legajos: number[]
): Promise<ClavesCandidatoDTO[]> {
  return requestJson<ClavesCandidatoDTO[]>("/api/evaluaciones/claves", {
    method: "POST",
    body: JSON.stringify({ legajos }),
  });
}

export async function confirmarEvaluacion(payload: {
  codigoPuesto: number;
  idUsuario?: number | null;
  claves: ClavesCandidatoDTO[];
}): Promise<EvaluacionCreadaDTO> {
  return requestJson<EvaluacionCreadaDTO>("/api/evaluaciones", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function descargarExcelClaves(payload: {
  nombreFuncion: string;
  claves: ClavesCandidatoDTO[];
}): Promise<{ blob: Blob; filename: string }> {
  const response = await fetch(
    `${API_BASE_URL}/api/evaluaciones/exportar-excel`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    }
  );

  if (!response.ok) {
    throw new ApiError(
      "No se pudo exportar el archivo Excel de candidatos",
      response.status
    );
  }

  const disposition = response.headers.get("Content-Disposition") ?? "";
  const match = disposition.match(/filename="?([^"]+)"?/i);
  const filename = match?.[1] ?? "candidatos-claves.xls";
  const blob = await response.blob();
  return { blob, filename };
}

// ============================================================================
// Tipos y cliente REST — CU 26: Completar Cuestionario
// ============================================================================

export type EstadoCuestionario =
  | "ACTIVO"
  | "EN_PROCESO"
  | "COMPLETO"
  | "INCOMPLETO"
  | "SIN_CONTESTAR";

export interface CuestionarioDTO {
  idCuestionario: number;
  legajoCandidato: number;
  nombreCandidato: string;
  apellidoCandidato: string;
  nombrePuesto: string;
  nombreEmpresa: string;
  estado: EstadoCuestionario;
  tiempoMaximoMinutos: number;
  fechaReferencia: string;
  segundosRestantes: number;
  cantidadAccesos: number;
  accesosPermitidos: number;
  textoInstrucciones: string;
  mensajeEstado?: string | null;
}

export interface OpcionCuestionarioDTO {
  idOpcion: number;
  ordenVisualizacion: number;
  descripcion: string;
}

export interface PreguntaCuestionarioDTO {
  idBloquePregunta: number;
  orden: number;
  texto: string;
  descripcion?: string | null;
  opciones: OpcionCuestionarioDTO[];
}

export interface BloqueCuestionarioDTO {
  idCuestionario: number;
  numeroBloque: number;
  totalBloques: number;
  esUltimoBloque: boolean;
  segundosRestantes: number;
  preguntas: PreguntaCuestionarioDTO[];
}

export interface RespuestaCandidatoDTO {
  idBloquePregunta: number;
  idOpcion: number | null;
}

export interface ResultadoGuardadoBloqueDTO {
  preguntasSinResponder: boolean;
  cuestionarioFinalizado: boolean;
  tiempoExpirado: boolean;
  estadoFinal: EstadoCuestionario;
  mensaje: string;
  siguienteBloque?: BloqueCuestionarioDTO | null;
}

export async function accederCuestionarioCandidato(credenciales: {
  tipoDocumento: string;
  nroDocumento: string;
  claveAcceso: string;
}): Promise<CuestionarioDTO> {
  return requestJson<CuestionarioDTO>("/api/cuestionarios/acceso", {
    method: "POST",
    body: JSON.stringify(credenciales),
  });
}

export async function obtenerCuestionarioPorLegajo(
  legajo: number
): Promise<CuestionarioDTO> {
  return requestJson<CuestionarioDTO>(`/api/cuestionarios/activo/${legajo}`);
}

export async function iniciarCuestionario(
  idCuestionario: number
): Promise<BloqueCuestionarioDTO> {
  return requestJson<BloqueCuestionarioDTO>(
    `/api/cuestionarios/${idCuestionario}/iniciar`,
    { method: "POST" }
  );
}

export async function guardarRespuestasBloque(
  idCuestionario: number,
  nroBloque: number,
  respuestas: RespuestaCandidatoDTO[]
): Promise<ResultadoGuardadoBloqueDTO> {
  return requestJson<ResultadoGuardadoBloqueDTO>(
    `/api/cuestionarios/${idCuestionario}/bloques/${nroBloque}/respuestas`,
    {
      method: "POST",
      body: JSON.stringify({ respuestas }),
    }
  );
}

export async function finalizarCuestionarioPorTiempo(
  idCuestionario: number
): Promise<CuestionarioDTO> {
  return requestJson<CuestionarioDTO>(
    `/api/cuestionarios/${idCuestionario}/finalizar`,
    { method: "POST" }
  );
}

// ============================================================================
// Tipos y cliente REST — CU 28: Emitir Orden de Mérito
// ============================================================================

export interface PuestoOrdenMeritoDTO {
  codigo: number;
  nombre: string;
  nombreEmpresa: string;
  cantidadCandidatos: number;
  cantidadEvaluacionesCompletas: number;
  candidatos: string[];
  evaluacionesCompletas: string[];
}

export interface EvaluacionMeritoDTO {
  idEvaluacion: number;
  nroEvaluacion: number;
  nombrePuesto: string;
  fechaCreacion: string;
  cantidadCuestionarios: number;
  cantidadCompletos: number;
}

export interface LineaOrdenDeMeritoDTO {
  posicionRanking?: number | null;
  nroEvaluacion?: number | null;
  tipoDocumento: string;
  nroDocumento: string;
  nombreCandidato: string;
  apellidoCandidato: string;
  puntajeFinal?: number | null;
  estadoFinal: string;
  aprobado: boolean;
  fechaInicio?: string | null;
  fechaFin?: string | null;
  fechaUltimoIngreso?: string | null;
  accesos: number;
}

export interface OrdenDeMeritoDTO {
  codigoPuesto: number;
  nombrePuesto: string;
  nombreEmpresa: string;
  fechaGeneracion: string;
  emitidoPor: string;
  cantidadPostulantes: number;
  evaluaciones: string[];
  aprobados: LineaOrdenDeMeritoDTO[];
  noAprobados: LineaOrdenDeMeritoDTO[];
  resto: LineaOrdenDeMeritoDTO[];
  lineasRanking: LineaOrdenDeMeritoDTO[];
}

export async function buscarPuestosOrdenMerito(filtros: {
  codigo?: string;
  nombre?: string;
  empresa?: string;
}): Promise<PuestoOrdenMeritoDTO[]> {
  const params = new URLSearchParams();
  if (filtros.codigo) params.set("codigo", filtros.codigo);
  if (filtros.nombre) params.set("nombre", filtros.nombre);
  if (filtros.empresa) params.set("empresa", filtros.empresa);
  const qs = params.toString();
  return requestJson<PuestoOrdenMeritoDTO[]>(
    `/api/orden-merito/puestos${qs ? `?${qs}` : ""}`
  );
}

export async function obtenerEvaluacionesDePuesto(
  codigoPuesto: number
): Promise<EvaluacionMeritoDTO[]> {
  return requestJson<EvaluacionMeritoDTO[]>(
    `/api/orden-merito/puestos/${codigoPuesto}/evaluaciones`
  );
}

export async function generarOrdenMerito(
  codigoPuesto: number,
  idsEvaluaciones: number[],
  idUsuario?: number | null
): Promise<OrdenDeMeritoDTO> {
  return requestJson<OrdenDeMeritoDTO>(
    `/api/orden-merito/puestos/${codigoPuesto}/generar`,
    {
      method: "POST",
      body: JSON.stringify({ idsEvaluaciones, idUsuario }),
    }
  );
}

export async function obtenerHtmlImprimibleOrdenMerito(
  orden: OrdenDeMeritoDTO
): Promise<string> {
  const response = await fetch(`${API_BASE_URL}/api/orden-merito/imprimir`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(orden),
  });
  if (!response.ok) {
    throw new ApiError("No se pudo generar la vista de impresión", response.status);
  }
  return response.text();
}
