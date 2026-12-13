const API_BASE_URL =
    process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

async function reqJson<T>(path: string, options?: RequestInit): Promise<T> {
    const res = await fetch(`${API_BASE_URL}${path}`, {
        ...options,
        headers: { "Content-Type": "application/json", ...(options?.headers ?? {}) },
    });
    const data = await res.json().catch(() => null);
    if (!res.ok) {
        throw new Error(data?.message ?? data?.mensaje ?? `Error HTTP ${res.status}`);
    }
    return data as T;
}

export interface CompetenciaItem {
    codigo: number;
    nombre: string;
}

export interface FactorItem {
    codigo: number;
    nombre: string;
    codigoCompetencia: number;
}

export interface ItemOpcionItem {
    idItemOpcion: number;
    ordenVisualizacion: number;
    descripcion: string;
}

export interface OpcionRespuestaItem {
    idOpcionRespuesta: number;
    nombre: string;
    descripcion: string;
    items: ItemOpcionItem[];
}

export interface OpcionPonderada {
    idItemOpcion: number;
    ordenVisualizacion?: number;
    descripcion?: string;
    ponderacion: number;
}

export interface PreguntaDTO {
    idPregunta: number;
    nombre: string;
    pregunta: string;
    descripcion?: string | null;
    codigoCompetencia: number;
    nombreCompetencia: string;
    codigoFactor: number;
    nombreFactor: string;
    idOpcionDeRespuesta: number;
    nombreOpcionDeRespuesta: string;
    opciones: OpcionPonderada[];
}

export interface OperacionPreguntaResp {
    resultado: "OK" | "PONDERACIONES_INVALIDAS" | "PREGUNTA_DUPLICADA";
    mensaje: string;
    pregunta?: PreguntaDTO;
}

export const getCompetenciasPreguntas = () =>
    reqJson<CompetenciaItem[]>("/api/preguntas/catalogos/competencias");

export const getFactoresDeCompetencia = (codigoCompetencia: number) =>
    reqJson<FactorItem[]>(
        `/api/preguntas/catalogos/competencias/${codigoCompetencia}/factores`
    );

export const getOpcionesRespuestaPreguntas = () =>
    reqJson<OpcionRespuestaItem[]>("/api/preguntas/catalogos/opciones-respuesta");

export const buscarPreguntasApi = (filtros: {
    codigoCompetencia?: number;
    codigoFactor?: number;
    nombre?: string;
}) => {
    const p = new URLSearchParams();
    if (filtros.codigoCompetencia != null)
        p.set("codigoCompetencia", String(filtros.codigoCompetencia));
    if (filtros.codigoFactor != null)
        p.set("codigoFactor", String(filtros.codigoFactor));
    if (filtros.nombre) p.set("nombre", filtros.nombre);
    return reqJson<PreguntaDTO[]>(`/api/preguntas?${p.toString()}`);
};

export async function crearPreguntaApi(payload: {
    codigoFactor: number;
    nombre: string;
    pregunta: string;
    descripcion?: string;
    idOpcionDeRespuesta: number;
    opciones: OpcionPonderada[];
    idUsuario?: number | null;
}): Promise<OperacionPreguntaResp> {
    const res = await fetch(`${API_BASE_URL}/api/preguntas`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
    });
    const data = await res.json();
    if (!res.ok && !data?.resultado) {
        throw new Error(data?.message ?? `Error HTTP ${res.status}`);
    }
    return data as OperacionPreguntaResp;
}

export async function modificarPreguntaApi(
    idPregunta: number,
    payload: {
        nombre: string;
        pregunta: string;
        descripcion?: string;
        idOpcionDeRespuesta: number;
        opciones: OpcionPonderada[];
        idUsuario?: number | null;
    }
): Promise<OperacionPreguntaResp> {
    const res = await fetch(`${API_BASE_URL}/api/preguntas/${idPregunta}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
    });
    const data = await res.json();
    if (!res.ok && !data?.resultado) {
        throw new Error(data?.message ?? `Error HTTP ${res.status}`);
    }
    return data as OperacionPreguntaResp;
}

export const bajaPreguntaApi = (idPregunta: number, idUsuario?: number | null) =>
    reqJson<{ mensaje: string }>(
        `/api/preguntas/${idPregunta}${idUsuario ? `?idUsuario=${idUsuario}` : ""}`,
        { method: "DELETE" }
    );