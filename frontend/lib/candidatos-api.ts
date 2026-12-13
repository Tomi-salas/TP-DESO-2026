import { requestApi } from "./acceso-api";

export interface CandidatoDTO {
  idRol: number | null;
  idUsuario: number;
  legajoCandidato: number;
  nombre: string;
  apellido: string;
  tipoDocumento: string;
  nroDocumento: string;
  fechaNacimiento: string | null;
  genero: string | null;
  nacionalidad: string | null;
  email: string | null;
  escolaridad: string | null;
  estaActivo: boolean;
}

export interface ResultadoImportacionCandidatosDTO {
  totalFilas: number;
  creados: number;
  actualizados: number;
  eliminados: number;
  sinCambios: number;
  cantidadErrores: number;
  errores: string[];
}

export async function importarCandidatosCsv(
  archivo: File,
  idUsuario?: number | null
): Promise<ResultadoImportacionCandidatosDTO> {
  const formData = new FormData();
  formData.append("archivo", archivo);
  if (idUsuario != null) {
    formData.append("idUsuario", String(idUsuario));
  }

  return requestApi<ResultadoImportacionCandidatosDTO>(
    "/api/candidatos/importar",
    {
      method: "POST",
      body: formData,
    }
  );
}

export async function buscarCandidatos(filtros?: {
  nombre?: string;
  apellido?: string;
  nroCandidato?: string;
}): Promise<CandidatoDTO[]> {
  const params = new URLSearchParams();
  if (filtros?.nombre?.trim()) params.set("nombre", filtros.nombre.trim());
  if (filtros?.apellido?.trim()) params.set("apellido", filtros.apellido.trim());
  if (filtros?.nroCandidato?.trim()) {
    params.set("nroCandidato", filtros.nroCandidato.trim());
  }
  const qs = params.toString();
  return requestApi<CandidatoDTO[]>(`/api/candidatos${qs ? `?${qs}` : ""}`);
}