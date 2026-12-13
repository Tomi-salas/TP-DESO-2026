import {
    CompetenciaDTO,
    FactorDTO,
    OpcionRespuestaDTO,
    RespuestaErrorApi,
    SolicitudCompetenciaDTO,
    SolicitudFactorDTO,
    SolicitudOpcionRespuestaDTO,
} from "./tipos-catalogos";

const URL_BASE_API =
    process.env.NEXT_PUBLIC_API_URL?.replace(/\/$/, "") ?? "http://localhost:8080";

export class ErrorApi extends Error {
    estadoHttp: number;
    erroresPorCampo: Record<string, string> | null;

    constructor(
        mensaje: string,
        estadoHttp = 500,
        erroresPorCampo: Record<string, string> | null = null
    ) {
        super(mensaje);
        this.name = "ErrorApi";
        this.estadoHttp = estadoHttp;
        this.erroresPorCampo = erroresPorCampo;
    }
}

async function consultarApi<T>(ruta: string, opciones?: RequestInit): Promise<T> {
    let respuesta: Response;

    try {
        respuesta = await fetch(`${URL_BASE_API}${ruta}`, {
            ...opciones,
            cache: "no-store",
            headers: {
                "Content-Type": "application/json",
                ...(opciones?.headers ?? {}),
            },
        });
    } catch {
        throw new ErrorApi(
            "No se pudo conectar con el servidor (verificá que el backend esté encendido en http://localhost:8080).",
            0
        );
    }

    if (!respuesta.ok) {
        let detalle: RespuestaErrorApi | null = null;
        try {
            detalle = (await respuesta.json()) as RespuestaErrorApi;
        } catch {
            // Si el cuerpo no es JSON válido
        }
        throw new ErrorApi(
            detalle?.message ??
                detalle?.mensaje ??
                `Error del servidor (${respuesta.status}).`,
            respuesta.status,
            detalle?.fieldErrors ?? detalle?.erroresPorCampo ?? null
        );
    }

    if (respuesta.status === 204) {
        return undefined as T;
    }

    return (await respuesta.json()) as T;
}

// --- COMPETENCIAS (CU13 y consulta) ---

export function listarCompetencias(nombre?: string): Promise<CompetenciaDTO[]> {
    const parametros = new URLSearchParams();
    if (nombre && nombre.trim()) {
        parametros.set("nombre", nombre.trim());
    }
    const consulta = parametros.toString();
    return consultarApi<CompetenciaDTO[]>(
        `/api/competencias${consulta ? `?${consulta}` : ""}`
    );
}

export function buscarCompetenciaPorCodigo(
    codigo: number
): Promise<CompetenciaDTO> {
    return consultarApi<CompetenciaDTO>(`/api/competencias/${codigo}`);
}

export function registrarCompetencia(
    datos: SolicitudCompetenciaDTO
): Promise<CompetenciaDTO> {
    return consultarApi<CompetenciaDTO>("/api/competencias", {
        method: "POST",
        body: JSON.stringify(datos),
    });
}

// --- FACTORES (CU17 y consulta) ---

export function listarFactores(filtros?: {
    nombre?: string;
    codigoCompetencia?: number | null;
}): Promise<FactorDTO[]> {
    const parametros = new URLSearchParams();
    if (filtros?.nombre && filtros.nombre.trim()) {
        parametros.set("nombre", filtros.nombre.trim());
    }
    if (
        filtros?.codigoCompetencia !== undefined &&
        filtros?.codigoCompetencia !== null
    ) {
        parametros.set("codigoCompetencia", String(filtros.codigoCompetencia));
    }
    const consulta = parametros.toString();
    return consultarApi<FactorDTO[]>(`/api/factores${consulta ? `?${consulta}` : ""}`);
}

export function registrarFactor(datos: SolicitudFactorDTO): Promise<FactorDTO> {
    return consultarApi<FactorDTO>("/api/factores", {
        method: "POST",
        body: JSON.stringify(datos),
    });
}

// --- OPCIONES DE RESPUESTA (CU24, CU29, CU30, CU31) ---

export function listarOpcionesRespuesta(
    nombre?: string
): Promise<OpcionRespuestaDTO[]> {
    const parametros = new URLSearchParams();
    if (nombre && nombre.trim()) {
        parametros.set("nombre", nombre.trim());
    }
    const consulta = parametros.toString();
    return consultarApi<OpcionRespuestaDTO[]>(
        `/api/opciones-respuesta${consulta ? `?${consulta}` : ""}`
    );
}

export function obtenerOpcionRespuestaPorId(
    id: number
): Promise<OpcionRespuestaDTO> {
    return consultarApi<OpcionRespuestaDTO>(`/api/opciones-respuesta/${id}`);
}

export function registrarOpcionRespuesta(
    datos: SolicitudOpcionRespuestaDTO
): Promise<OpcionRespuestaDTO> {
    return consultarApi<OpcionRespuestaDTO>("/api/opciones-respuesta", {
        method: "POST",
        body: JSON.stringify(datos),
    });
}

export function modificarOpcionRespuesta(
    id: number,
    datos: SolicitudOpcionRespuestaDTO
): Promise<OpcionRespuestaDTO> {
    return consultarApi<OpcionRespuestaDTO>(`/api/opciones-respuesta/${id}`, {
        method: "PUT",
        body: JSON.stringify(datos),
    });
}

export function eliminarOpcionRespuesta(
    id: number,
    idUsuario?: number | null
): Promise<void> {
    const qs = idUsuario != null ? `?idUsuario=${idUsuario}` : "";
    return consultarApi<void>(`/api/opciones-respuesta/${id}${qs}`, {
        method: "DELETE",
    });
}