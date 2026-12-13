export type TipoCompetencia = "TECNICA" | "ACTITUDINAL";

export interface SolicitudCompetenciaDTO {
    codigo: number;
    nombre: string;
    descripcion: string;
    tipo: TipoCompetencia;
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
    nombre: string;
    descripcion: string;
    items: ItemOpcionDTO[];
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
    fechaHora: string;
    estadoHttp: number;
    motivo: string;
    mensaje: string;
    ruta: string;
    erroresPorCampo: Record<string, string> | null;
}