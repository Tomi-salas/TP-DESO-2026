export const API_BASE_URL =
  process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

const CLAVE_SESION = "capital_humano_sesion";
const CLAVE_SESION_LEGACY = "capitalhumano_usuario";
export const EVENTO_SESION = "capital-humano-sesion-cambio";

export type RolUsuario = "CONSULTOR" | "CANDIDATO";

export interface SesionUsuario {
  idUsuario: number;
  idRol: number;
  rol: RolUsuario;
  nombreUsuario: string | null;
  nombre: string;
  apellido: string;
  tipoDocumento: string;
  nroDocumento: string;
  legajo: number;
  idCuestionario: number | null;
}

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

export async function requestApi<T>(
  path: string,
  options?: RequestInit
): Promise<T> {
  const esFormData = options?.body instanceof FormData;
  const headers: HeadersInit = esFormData
    ? { ...(options?.headers ?? {}) }
    : { "Content-Type": "application/json", ...(options?.headers ?? {}) };

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers,
  });

  if (!response.ok) {
    let mensaje = `Error HTTP ${response.status}`;
    let fieldErrors: Record<string, string> | undefined;
    try {
      const body = await response.json();
      if (body?.message) mensaje = body.message;
      else if (body?.mensaje) mensaje = body.mensaje;
      if (body?.fieldErrors) fieldErrors = body.fieldErrors;
    } catch {
      // Cuerpo no JSON
    }
    throw new ApiError(mensaje, response.status, fieldErrors);
  }

  return (await response.json()) as T;
}

// ============================================================================
// CU 01: Autenticación y gestión de sesión
// ============================================================================

export async function autenticarConsultor(payload: {
  nombreUsuario: string;
  contrasena: string;
}): Promise<SesionUsuario> {
  return requestApi<SesionUsuario>("/api/auth/consultor", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export async function autenticarCandidato(payload: {
  tipoDocumento: string;
  nroDocumento: string;
  claveAcceso: string;
}): Promise<SesionUsuario> {
  return requestApi<SesionUsuario>("/api/auth/candidato", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

function esSesionValida(valor: unknown): valor is SesionUsuario {
  if (!valor || typeof valor !== "object") return false;
  const candidato = valor as Partial<SesionUsuario>;
  return (
    typeof candidato.idUsuario === "number" &&
    (candidato.rol === "CONSULTOR" || candidato.rol === "CANDIDATO") &&
    typeof candidato.nombre === "string" &&
    typeof candidato.apellido === "string" &&
    typeof candidato.legajo === "number"
  );
}

export function obtenerSesion(): SesionUsuario | null {
  if (typeof window === "undefined") return null;
  try {
    const raw =
      window.sessionStorage.getItem(CLAVE_SESION) ??
      window.localStorage.getItem(CLAVE_SESION) ??
      window.localStorage.getItem(CLAVE_SESION_LEGACY);
    if (!raw) return null;
    const parsed: unknown = JSON.parse(raw);
    if (!esSesionValida(parsed)) {
      limpiarAlmacenamientoSesion();
      return null;
    }
    return parsed;
  } catch {
    limpiarAlmacenamientoSesion();
    return null;
  }
}

export function obtenerIdUsuarioActual(): number | null {
  return obtenerSesion()?.idUsuario ?? null;
}

function limpiarAlmacenamientoSesion(): void {
  if (typeof window === "undefined") return;
  window.sessionStorage.removeItem(CLAVE_SESION);
  window.localStorage.removeItem(CLAVE_SESION);
  window.localStorage.removeItem(CLAVE_SESION_LEGACY);
}

export function guardarSesion(sesion: SesionUsuario): void {
  if (typeof window === "undefined") return;
  const serializada = JSON.stringify(sesion);
  window.sessionStorage.setItem(CLAVE_SESION, serializada);
  window.localStorage.setItem(CLAVE_SESION, serializada);
  window.localStorage.setItem(CLAVE_SESION_LEGACY, serializada);
  window.dispatchEvent(new Event(EVENTO_SESION));
}

export function cerrarSesion(): void {
  if (typeof window === "undefined") return;
  limpiarAlmacenamientoSesion();
  window.dispatchEvent(new Event(EVENTO_SESION));
}
