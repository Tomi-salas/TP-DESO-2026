export type TipoCompetencia = "TECNICA" | "ACTITUDINAL";

export interface SolicitudCompetenciaDTO {
    codigo: number;
    nombre: string;
    descripcion: string;
    tipo: TipoCompetencia;
    idUsuario?: number | null;
}

export interface CompetenciaDTO {
    idCompetencia: number;
    codigo: number;
    nombre: string;
    descripcion: string;
    tipo: TipoCompetencia;
    estaActivo: boolean;
}

export interface SolicitudFactorDTO {
    codigoCompetencia: number;
    codigo: number;
    nombre: string;
    descripcion: string;
    nroOrden: number;
    idUsuario?: number | null;
}

export interface FactorDTO {
    idFactor: number;
    codigo: number;
    nombre: string;
    descripcion: string;
    codigoCompetencia: number;
    nombreCompetencia: string;
    nroOrden: number;
    cantidadPreguntas: number;
    estaActivo: boolean;
}

export interface ItemOpcionDTO {
    idItemOpcion?: number | null;
    ordenVisualizacion: number;
    descripcion: string;
}

export interface SolicitudOpcionRespuestaDTO {
    nombre?: string;
    descripcion: string;
    items: ItemOpcionDTO[];
    idUsuario?: number | null;
}

export interface OpcionRespuestaDTO {
    idOpcionRespuesta: number;
    nombre: string;
    descripcion: string;
    estaActiva: boolean;
    cantidadPreguntas: number;
    estructuraBloqueada: boolean;
    items: ItemOpcionDTO[];
}

export interface RespuestaErrorApi {
    timestamp?: string;
    status?: number;
    error?: string;
    message?: string;
    path?: string;
    fieldErrors?: Record<string, string> | null;
    mensaje?: string;
    erroresPorCampo?: Record<string, string> | null;
}