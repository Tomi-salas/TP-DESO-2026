"use client";

import Link from "next/link";
import { FormEvent, useCallback, useEffect, useRef, useState } from "react";
import {
  ApiError,
  EVENTO_SESION,
  SesionUsuario,
  obtenerSesion,
} from "../../lib/acceso-api";
import {
  CandidatoDTO,
  ResultadoImportacionCandidatosDTO,
  buscarCandidatos,
  importarCandidatosCsv,
} from "../../lib/candidatos-api";

export default function CandidatosPage() {
  const [sesion, setSesion] = useState<SesionUsuario | null>(null);

  const inputArchivoRef = useRef<HTMLInputElement | null>(null);
  const [archivo, setArchivo] = useState<File | null>(null);
  const [importando, setImportando] = useState(false);
  const [errorImportacion, setErrorImportacion] = useState<string | null>(null);
  const [resultado, setResultado] =
    useState<ResultadoImportacionCandidatosDTO | null>(null);

  const [filtroApellido, setFiltroApellido] = useState("");
  const [filtroNombre, setFiltroNombre] = useState("");
  const [filtroNroCandidato, setFiltroNroCandidato] = useState("");
  const [candidatos, setCandidatos] = useState<CandidatoDTO[]>([]);
  const [cargandoListado, setCargandoListado] = useState(false);
  const [errorListado, setErrorListado] = useState<string | null>(null);

  useEffect(() => {
    const sincronizar = () => setSesion(obtenerSesion());
    sincronizar();
    window.addEventListener(EVENTO_SESION, sincronizar);
    window.addEventListener("storage", sincronizar);
    return () => {
      window.removeEventListener(EVENTO_SESION, sincronizar);
      window.removeEventListener("storage", sincronizar);
    };
  }, []);

  const cargarCandidatos = useCallback(
    async (filtros?: {
      nombre?: string;
      apellido?: string;
      nroCandidato?: string;
    }) => {
      setCargandoListado(true);
      setErrorListado(null);
      try {
        const lista = await buscarCandidatos(filtros);
        setCandidatos(lista);
      } catch (err) {
        if (err instanceof ApiError) {
          setErrorListado(err.message);
        } else {
          setErrorListado("No se pudo obtener la nómina de candidatos.");
        }
      } finally {
        setCargandoListado(false);
      }
    },
    []
  );

  useEffect(() => {
    if (sesion?.rol !== "CANDIDATO") {
      void Promise.resolve().then(() => cargarCandidatos());
    }
  }, [sesion?.rol, cargarCandidatos]);

  const handleImportar = async (e: FormEvent) => {
    e.preventDefault();
    setErrorImportacion(null);
    setResultado(null);

    if (!archivo) {
      setErrorImportacion("Debe seleccionar un archivo CSV antes de importar.");
      return;
    }

    if (!archivo.name.toLowerCase().endsWith(".csv")) {
      setErrorImportacion("El archivo seleccionado debe tener extensión .csv.");
      return;
    }

    setImportando(true);
    try {
      const resp = await importarCandidatosCsv(archivo, sesion?.idUsuario);
      setResultado(resp);
      setArchivo(null);
      if (inputArchivoRef.current) {
        inputArchivoRef.current.value = "";
      }
      await cargarCandidatos({
        apellido: filtroApellido,
        nombre: filtroNombre,
        nroCandidato: filtroNroCandidato,
      });
    } catch (err) {
      if (err instanceof ApiError) {
        setErrorImportacion(err.message);
      } else {
        setErrorImportacion(
          "No se pudo conectar con el servidor para importar el archivo."
        );
      }
    } finally {
      setImportando(false);
    }
  };

  const handleLimpiarArchivo = () => {
    setArchivo(null);
    setErrorImportacion(null);
    setResultado(null);
    if (inputArchivoRef.current) {
      inputArchivoRef.current.value = "";
    }
  };

  const handleBuscar = async (e: FormEvent) => {
    e.preventDefault();
    await cargarCandidatos({
      apellido: filtroApellido,
      nombre: filtroNombre,
      nroCandidato: filtroNroCandidato,
    });
  };

  const handleLimpiarFiltros = async () => {
    setFiltroApellido("");
    setFiltroNombre("");
    setFiltroNroCandidato("");
    await cargarCandidatos();
  };

  if (sesion?.rol === "CANDIDATO") {
    const hrefCuestionario = sesion.legajo
      ? `/cuestionario?legajo=${sesion.legajo}`
      : "/cuestionario";
    return (
      <div className="mx-auto max-w-2xl px-6 py-12">
        <div className="rounded-2xl border border-amber-200 bg-amber-50 p-8 shadow-sm">
          <h1 className="text-xl font-bold text-amber-950">
            Acceso restringido a Consultores
          </h1>
          <p className="mt-2 text-sm text-amber-800">
            Su sesión actual corresponde al perfil de Candidato. La importación
            y administración de candidatos está habilitada únicamente para
            Consultores.
          </p>
          <div className="mt-5 flex flex-wrap gap-3">
            <Link
              href={hrefCuestionario}
              className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 transition-colors"
            >
              Ir a Realizar Cuestionario
            </Link>
            <Link
              href="/ingreso"
              className="rounded-lg border border-amber-300 bg-white px-4 py-2 text-sm font-semibold text-amber-900 hover:bg-amber-100 transition-colors"
            >
              Cambiar de usuario
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-6xl space-y-6 px-6 py-8">
      <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <span className="inline-block rounded-full bg-sky-100 px-3 py-1 text-xs font-semibold uppercase tracking-wide text-sky-800">
          CU 06 · Consultor
        </span>
        <h1 className="mt-2 text-2xl font-bold tracking-tight text-slate-900">
          Importar Candidatos desde CSV
        </h1>
        <p className="mt-1 text-sm text-slate-600">
          Suba el archivo CSV con la nómina de candidatos. El sistema identifica
          cada registro por número de candidato (legajo), dando de alta los
          nuevos, actualizando los existentes y dando de baja lógica los
          eliminados.
        </p>

        <form onSubmit={handleImportar} className="mt-6 space-y-4">
          <div className="flex flex-col gap-4 rounded-xl border border-dashed border-slate-300 bg-slate-50 p-5 sm:flex-row sm:items-center sm:justify-between">
            <div className="space-y-1">
              <label
                htmlFor="archivoCsv"
                className="block text-sm font-semibold text-slate-800"
              >
                Archivo de candidatos (.csv)
              </label>
              <input
                ref={inputArchivoRef}
                id="archivoCsv"
                type="file"
                accept=".csv,text/csv"
                disabled={importando}
                onChange={(e) => {
                  const seleccionado = e.target.files?.[0] ?? null;
                  setArchivo(seleccionado);
                  setErrorImportacion(null);
                }}
                className="block w-full text-sm text-slate-600 file:mr-4 file:rounded-lg file:border-0 file:bg-sky-600 file:px-4 file:py-2 file:text-sm file:font-semibold file:text-white hover:file:bg-sky-700 disabled:opacity-50"
              />
              {archivo && (
                <p className="text-xs text-slate-600">
                  Seleccionado:{" "}
                  <span className="font-semibold text-slate-900">
                    {archivo.name}
                  </span>{" "}
                  ({Math.max(1, Math.round(archivo.size / 1024))} KB)
                </p>
              )}
            </div>

            <div className="flex shrink-0 items-center gap-2">
              <button
                type="submit"
                disabled={importando || !archivo}
                className="rounded-lg bg-sky-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-sky-700 disabled:opacity-50 transition-colors"
              >
                {importando ? "Importando..." : "Importar CSV"}
              </button>
              {(archivo || resultado || errorImportacion) && (
                <button
                  type="button"
                  onClick={handleLimpiarArchivo}
                  disabled={importando}
                  className="rounded-lg border border-slate-300 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-100 disabled:opacity-50 transition-colors"
                >
                  Limpiar
                </button>
              )}
            </div>
          </div>

          {importando && (
            <div
              role="status"
              aria-live="polite"
              className="rounded-xl border border-sky-200 bg-sky-50 p-4"
            >
              <div className="flex items-center justify-between text-xs font-semibold text-sky-900">
                <span>Procesando archivo CSV y validando candidatos...</span>
                <span className="animate-pulse">En curso</span>
              </div>
              <div className="mt-2 h-2.5 w-full overflow-hidden rounded-full bg-sky-200">
                <div className="h-full w-2/3 animate-pulse rounded-full bg-sky-600" />
              </div>
            </div>
          )}

          {errorImportacion && (
            <div
              role="alert"
              className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm font-medium text-red-800"
            >
              {errorImportacion}
            </div>
          )}
        </form>

        {resultado && (
          <div className="mt-6 space-y-4 rounded-xl border border-slate-200 bg-slate-50 p-5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="text-base font-bold text-slate-900">
                Resultado de la importación
              </h2>
              <span
                className={`rounded-full px-3 py-0.5 text-xs font-semibold ${
                  resultado.cantidadErrores === 0
                    ? "bg-emerald-100 text-emerald-800"
                    : "bg-amber-100 text-amber-800"
                }`}
              >
                {resultado.cantidadErrores === 0
                  ? "Completado sin errores"
                  : `Completado con ${resultado.cantidadErrores} observación(es)`}
              </span>
            </div>

            <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
              <div className="rounded-lg border border-slate-200 bg-white p-3 text-center">
                <p className="text-xs font-medium uppercase text-slate-500">
                  Total filas
                </p>
                <p className="mt-1 text-2xl font-bold text-slate-900">
                  {resultado.totalFilas}
                </p>
              </div>
              <div className="rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-center">
                <p className="text-xs font-medium uppercase text-emerald-700">
                  Creados
                </p>
                <p className="mt-1 text-2xl font-bold text-emerald-800">
                  {resultado.creados}
                </p>
              </div>
              <div className="rounded-lg border border-sky-200 bg-sky-50 p-3 text-center">
                <p className="text-xs font-medium uppercase text-sky-700">
                  Actualizados
                </p>
                <p className="mt-1 text-2xl font-bold text-sky-800">
                  {resultado.actualizados}
                </p>
              </div>
              <div className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-center">
                <p className="text-xs font-medium uppercase text-amber-700">
                  Eliminados
                </p>
                <p className="mt-1 text-2xl font-bold text-amber-800">
                  {resultado.eliminados}
                </p>
              </div>
              <div className="rounded-lg border border-slate-300 bg-slate-100 p-3 text-center">
                <p className="text-xs font-medium uppercase text-slate-600">
                  Sin cambios
                </p>
                <p className="mt-1 text-2xl font-bold text-slate-800">
                  {resultado.sinCambios ?? 0}
                </p>
              </div>
              <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-center">
                <p className="text-xs font-medium uppercase text-red-700">
                  Errores
                </p>
                <p className="mt-1 text-2xl font-bold text-red-800">
                  {resultado.cantidadErrores}
                </p>
              </div>
            </div>

            {resultado.errores && resultado.errores.length > 0 && (
              <div className="rounded-lg border border-red-200 bg-white p-4">
                <p className="text-xs font-bold uppercase tracking-wide text-red-700">
                  Detalle de errores detectados
                </p>
                <ul className="mt-2 max-h-48 list-disc space-y-1 overflow-y-auto pl-5 text-sm text-red-800">
                  {resultado.errores.map((errMsg, idx) => (
                    <li key={idx}>{errMsg}</li>
                  ))}
                </ul>
              </div>
            )}
          </div>
        )}
      </section>

      <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-lg font-bold text-slate-900">
              Nómina de Candidatos
            </h2>
            <p className="text-sm text-slate-600">
              Filtre por apellido, nombre o número de candidato.
            </p>
          </div>
          <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-700">
            {candidatos.length} registro(s)
          </span>
        </div>

        <form
          onSubmit={handleBuscar}
          className="mt-4 grid gap-3 sm:grid-cols-4 sm:items-end"
        >
          <div>
            <label
              htmlFor="filtroApellido"
              className="block text-xs font-semibold uppercase text-slate-600"
            >
              Apellido
            </label>
            <input
              id="filtroApellido"
              type="text"
              value={filtroApellido}
              onChange={(e) => setFiltroApellido(e.target.value.toUpperCase())}
              placeholder="Ej: PEREZ"
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
            />
          </div>

          <div>
            <label
              htmlFor="filtroNombre"
              className="block text-xs font-semibold uppercase text-slate-600"
            >
              Nombre
            </label>
            <input
              id="filtroNombre"
              type="text"
              value={filtroNombre}
              onChange={(e) => setFiltroNombre(e.target.value.toUpperCase())}
              placeholder="Ej: JUAN"
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
            />
          </div>

          <div>
            <label
              htmlFor="filtroNro"
              className="block text-xs font-semibold uppercase text-slate-600"
            >
              Nro. Candidato
            </label>
            <input
              id="filtroNro"
              type="text"
              value={filtroNroCandidato}
              onChange={(e) => setFiltroNroCandidato(e.target.value)}
              placeholder="Ej: 2001"
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
            />
          </div>

          <div className="flex gap-2">
            <button
              type="submit"
              disabled={cargandoListado}
              className="flex-1 rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-800 disabled:opacity-50 transition-colors"
            >
              {cargandoListado ? "Buscando..." : "Buscar"}
            </button>
            <button
              type="button"
              onClick={handleLimpiarFiltros}
              disabled={cargandoListado}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-100 transition-colors"
            >
              Limpiar
            </button>
          </div>
        </form>

        {errorListado && (
          <div
            role="alert"
            className="mt-4 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm font-medium text-red-800"
          >
            {errorListado}
          </div>
        )}

        <div className="mt-5 overflow-x-auto rounded-xl border border-slate-200">
          <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
            <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-600">
              <tr>
                <th className="px-4 py-3">Nro. Candidato</th>
                <th className="px-4 py-3">Apellido y Nombre</th>
                <th className="px-4 py-3">Documento</th>
                <th className="px-4 py-3">Email</th>
                <th className="px-4 py-3">Escolaridad</th>
                <th className="px-4 py-3">Estado</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 bg-white">
              {cargandoListado ? (
                <tr>
                  <td
                    colSpan={6}
                    className="px-4 py-8 text-center text-slate-500"
                  >
                    Cargando candidatos...
                  </td>
                </tr>
              ) : candidatos.length === 0 ? (
                <tr>
                  <td
                    colSpan={6}
                    className="px-4 py-8 text-center text-slate-500"
                  >
                    No se encontraron candidatos para los filtros ingresados.
                  </td>
                </tr>
              ) : (
                candidatos.map((c) => (
                  <tr
                    key={`${c.idUsuario}-${c.legajoCandidato}`}
                    className="hover:bg-slate-50"
                  >
                    <td className="px-4 py-3 font-mono font-semibold text-slate-900">
                      {c.legajoCandidato}
                    </td>
                    <td className="px-4 py-3 font-medium text-slate-900">
                      {c.apellido}, {c.nombre}
                    </td>
                    <td className="px-4 py-3 text-slate-700">
                      {c.tipoDocumento} {c.nroDocumento}
                    </td>
                    <td className="px-4 py-3 text-slate-600">
                      {c.email || "—"}
                    </td>
                    <td className="px-4 py-3 text-slate-600">
                      {c.escolaridad || "—"}
                    </td>
                    <td className="px-4 py-3">
                      <span
                        className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                          c.estaActivo
                            ? "bg-emerald-100 text-emerald-800"
                            : "bg-slate-200 text-slate-700"
                        }`}
                      >
                        {c.estaActivo ? "Activo" : "Inactivo"}
                      </span>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}