import { requestApi } from "./acceso-api";

export interface CompetenciaCatalogoItem {
  codigo: number;
  nombre: string;
}

export interface CompetenciaPuestoSolicitudDTO {
  idCompetencia?: number | null;
  codigoCompetencia: number;
  puntajeMinimo: number;
}

export interface CompetenciaPuestoDTO {
  idCompetencia?: number | null;
  codigoCompetencia: number;
  nombreCompetencia: string;
  puntajeMinimo: number;
}

export interface SolicitudAltaPuestoDTO {
  codigo: number;
  nombre: string;
  nombreEmpresa: string;
  descripcion: string;
  competencias: CompetenciaPuestoSolicitudDTO[];
  idUsuario?: number | null;
}

export interface PuestoDTO {
  idPuesto?: number;
  codigo: number;
  nombre: string;
  nombreEmpresa: string;
  descripcion: string;
  estaActivo?: boolean;
  competencias: CompetenciaPuestoDTO[];
}

export async function listarCompetenciasCatalogo(): Promise<
  CompetenciaCatalogoItem[]
> {
  return requestApi<CompetenciaCatalogoItem[]>(
    "/api/preguntas/catalogos/competencias"
  );
}

export async function listarEmpresasActivas(): Promise<string[]> {
  return requestApi<string[]>("/api/puestos/empresas");
}

export async function buscarPuestos(filtros?: {
  codigo?: string;
  nombre?: string;
  empresa?: string;
}): Promise<PuestoDTO[]> {
  const params = new URLSearchParams();
  if (filtros?.codigo?.trim()) params.set("codigo", filtros.codigo.trim());
  if (filtros?.nombre?.trim()) params.set("nombre", filtros.nombre.trim());
  if (filtros?.empresa?.trim()) params.set("empresa", filtros.empresa.trim());
  const qs = params.toString();
  return requestApi<PuestoDTO[]>(`/api/puestos${qs ? `?${qs}` : ""}`);
}

export async function crearPuesto(
  payload: SolicitudAltaPuestoDTO
): Promise<PuestoDTO> {
  return requestApi<PuestoDTO>("/api/puestos", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}