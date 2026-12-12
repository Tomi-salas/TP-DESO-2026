"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import {
  buscarCandidatosEvaluacion,
  CandidatoParaEvaluarDTO,
  ClavesCandidatoDTO,
  confirmarEvaluacion,
  descargarExcelClaves,
  EvaluacionCreadaDTO,
  generarClavesCandidatos,
  obtenerPuestosEvaluacion,
  PuestoEvaluacionDTO,
  verificarCompetenciasNoEvaluables,
  verificarCuestionariosActivos,
} from "@/lib/evaluaciones-api";

type PasoWizard = 1 | 2 | 3;

export default function EvaluarCandidatosPage() {
  const router = useRouter();
  const [paso, setPaso] = useState<PasoWizard>(1);
  const [cargando, setCargando] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [infoMsg, setInfoMsg] = useState<string | null>(null);

  // Paso 1: Búsqueda y selección de candidatos
  const [filtroApellido, setFiltroApellido] = useState("");
  const [filtroNombre, setFiltroNombre] = useState("");
  const [filtroNroCandidato, setFiltroNroCandidato] = useState("");
  const [resultadosBusqueda, setResultadosBusqueda] = useState<
    CandidatoParaEvaluarDTO[]
  >([]);
  const [seleccionadosResultados, setSeleccionadosResultados] = useState<
    number[]
  >([]);
  const [candidatosAEvaluar, setCandidatosAEvaluar] = useState<
    CandidatoParaEvaluarDTO[]
  >([]);
  const [seleccionadosAEvaluar, setSeleccionadosAEvaluar] = useState<number[]>(
    []
  );

  // Paso 2: Selección de puesto / función
  const [puestos, setPuestos] = useState<PuestoEvaluacionDTO[]>([]);
  const [codigoPuestoSeleccionado, setCodigoPuestoSeleccionado] = useState<
    number | ""
  >("");
  const [modalNoEvaluables, setModalNoEvaluables] = useState<string | null>(
    null
  );

  // Paso 3: Claves generadas, confirmación y exportación Excel
  const [clavesGeneradas, setClavesGeneradas] = useState<ClavesCandidatoDTO[]>(
    []
  );
  const [evaluacionCreada, setEvaluacionCreada] =
    useState<EvaluacionCreadaDTO | null>(null);

  useEffect(() => {
    void ejecutarBusquedaInicial();
  }, []);

  async function ejecutarBusquedaInicial() {
    try {
      setCargando(true);
      const lista = await buscarCandidatosEvaluacion({});
      setResultadosBusqueda(lista);
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : "No se pudieron cargar los candidatos activos"
      );
    } finally {
      setCargando(false);
    }
  }

  async function manejarBuscar(e?: React.FormEvent) {
    e?.preventDefault();
    setErrorMsg(null);
    setInfoMsg(null);
    try {
      setCargando(true);
      const lista = await buscarCandidatosEvaluacion({
        nombre: filtroNombre.trim(),
        apellido: filtroApellido.trim(),
        nroCandidato: filtroNroCandidato.trim(),
      });
      setResultadosBusqueda(lista);
      setSeleccionadosResultados([]);
    } catch (err) {
      setErrorMsg(
        err instanceof Error ? err.message : "Error al buscar candidatos"
      );
    } finally {
      setCargando(false);
    }
  }

  function alternarSeleccionResultado(legajo: number) {
    setSeleccionadosResultados((prev) =>
      prev.includes(legajo)
        ? prev.filter((id) => id !== legajo)
        : [...prev, legajo]
    );
  }

  function alternarSeleccionAEvaluar(legajo: number) {
    setSeleccionadosAEvaluar((prev) =>
      prev.includes(legajo)
        ? prev.filter((id) => id !== legajo)
        : [...prev, legajo]
    );
  }

  function manejarAgregarCandidatos() {
    setErrorMsg(null);
    setInfoMsg(null);
    if (seleccionadosResultados.length === 0) {
      setErrorMsg(
        "No ha seleccionado ningún candidato. Para continuar, seleccione al menos uno."
      );
      return;
    }

    const existentes = new Set(candidatosAEvaluar.map((c) => c.legajo));
    const nuevos = resultadosBusqueda.filter(
      (c) =>
        seleccionadosResultados.includes(c.legajo) && !existentes.has(c.legajo)
    );
    setCandidatosAEvaluar((prev) => [...prev, ...nuevos]);
    setSeleccionadosResultados([]);
  }

  function manejarQuitarCandidatos() {
    setErrorMsg(null);
    if (seleccionadosAEvaluar.length === 0) {
      return;
    }
    setCandidatosAEvaluar((prev) =>
      prev.filter((c) => !seleccionadosAEvaluar.includes(c.legajo))
    );
    setSeleccionadosAEvaluar([]);
  }

  async function avanzarAPaso2() {
    setErrorMsg(null);
    setInfoMsg(null);
    if (candidatosAEvaluar.length === 0) {
      setErrorMsg(
        "No ha seleccionado ningún candidato. Para continuar, seleccione al menos uno."
      );
      return;
    }

    try {
      setCargando(true);
      const legajos = candidatosAEvaluar.map((c) => c.legajo);
      const bloqueados = await verificarCuestionariosActivos(legajos);
      if (bloqueados.length > 0) {
        const nombres = bloqueados
          .map((b) => `${b.apellido}, ${b.nombre} (#${b.legajo})`)
          .join("; ");
        setErrorMsg(
          `Existen uno o más candidatos que tienen un cuestionario activo o en proceso. Para continuar, quítelos de la grilla candidatos a evaluar. (${nombres})`
        );
        return;
      }

      const listaPuestos = await obtenerPuestosEvaluacion();
      setPuestos(listaPuestos);
      setPaso(2);
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : "No se pudo verificar el estado de los candidatos"
      );
    } finally {
      setCargando(false);
    }
  }

  const puestoActual =
    puestos.find((p) => p.codigo === codigoPuestoSeleccionado) ?? null;

  async function avanzarAPaso3() {
    setErrorMsg(null);
    setInfoMsg(null);
    if (codigoPuestoSeleccionado === "") {
      setErrorMsg(
        "No ha seleccionado ninguna función para evaluar. Para continuar, seleccione una."
      );
      return;
    }

    try {
      setCargando(true);
      const noEvaluables = await verificarCompetenciasNoEvaluables(
        codigoPuestoSeleccionado
      );
      if (noEvaluables.length > 0) {
        const listaNombres = noEvaluables.map((c) => c.nombre).join(", ");
        setModalNoEvaluables(
          `Las siguientes competencias no pueden ser evaluadas: ${listaNombres}`
        );
        return;
      }

      const legajos = candidatosAEvaluar.map((c) => c.legajo);
      const claves = await generarClavesCandidatos(legajos);
      setClavesGeneradas(claves);
      setPaso(3);
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : "No se pudieron generar las claves de evaluación"
      );
    } finally {
      setCargando(false);
    }
  }

  function obtenerIdUsuarioSesion(): number | null {
    if (typeof window === "undefined") return null;
    try {
      const raw = window.localStorage.getItem("capitalhumano_usuario");
      if (!raw) return null;
      const parsed = JSON.parse(raw);
      return typeof parsed?.idUsuario === "number" ? parsed.idUsuario : null;
    } catch {
      return null;
    }
  }

  async function manejarFinalizarEvaluacion() {
    if (codigoPuestoSeleccionado === "") return;
    setErrorMsg(null);
    try {
      setCargando(true);
      const creada = await confirmarEvaluacion({
        codigoPuesto: codigoPuestoSeleccionado,
        idUsuario: obtenerIdUsuarioSesion(),
        claves: clavesGeneradas,
      });
      setEvaluacionCreada(creada);
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : "Error al guardar la evaluación en la base de datos"
      );
    } finally {
      setCargando(false);
    }
  }

  async function manejarExportarExcel() {
    if (!evaluacionCreada) return;
    try {
      setCargando(true);
      const { blob, filename } = await descargarExcelClaves({
        nombreFuncion: evaluacionCreada.nombrePuesto,
        claves: evaluacionCreada.claves,
      });
      const url = window.URL.createObjectURL(blob);
      const anchor = document.createElement("a");
      anchor.href = url;
      anchor.download = filename;
      document.body.appendChild(anchor);
      anchor.click();
      anchor.remove();
      window.URL.revokeObjectURL(url);

      setInfoMsg(
        `Su archivo ${filename} se ha descargado correctamente.`
      );
      setEvaluacionCreada(null);
      reiniciarFlujo();
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : "Error al exportar el archivo Excel"
      );
    } finally {
      setCargando(false);
    }
  }

  function reiniciarFlujo() {
    setPaso(1);
    setCandidatosAEvaluar([]);
    setSeleccionadosAEvaluar([]);
    setSeleccionadosResultados([]);
    setCodigoPuestoSeleccionado("");
    setClavesGeneradas([]);
  }

  return (
    <div className="mx-auto max-w-6xl px-6 py-8">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <span className="text-xs font-bold uppercase tracking-wider text-sky-700">
            CU 25 · Gestión de Evaluaciones
          </span>
          <h1 className="text-2xl font-bold text-slate-900">
            Evaluar Candidatos
          </h1>
        </div>
        <div className="flex items-center gap-2 text-xs font-semibold">
          <span
            className={`rounded-full px-3 py-1.5 ${
              paso === 1
                ? "bg-sky-600 text-white"
                : "bg-slate-200 text-slate-700"
            }`}
          >
            1. Selección de Candidatos
          </span>
          <span className="text-slate-400">→</span>
          <span
            className={`rounded-full px-3 py-1.5 ${
              paso === 2
                ? "bg-sky-600 text-white"
                : "bg-slate-200 text-slate-700"
            }`}
          >
            2. Puesto / Función
          </span>
          <span className="text-slate-400">→</span>
          <span
            className={`rounded-full px-3 py-1.5 ${
              paso === 3
                ? "bg-sky-600 text-white"
                : "bg-slate-200 text-slate-700"
            }`}
          >
            3. Claves y Confirmación
          </span>
        </div>
      </div>

      {errorMsg && (
        <div
          role="alert"
          className="mb-5 rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-sm font-medium text-red-800"
        >
          {errorMsg}
        </div>
      )}

      {infoMsg && (
        <div
          role="status"
          className="mb-5 rounded-xl border border-emerald-300 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-800"
        >
          {infoMsg}
        </div>
      )}

      {paso === 1 && (
        <div className="space-y-6">
          <form
            onSubmit={manejarBuscar}
            className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"
          >
            <h2 className="text-sm font-bold uppercase tracking-wide text-slate-700">
              Criterios de Búsqueda de Candidatos
            </h2>
            <div className="mt-4 grid gap-4 sm:grid-cols-4">
              <div>
                <label className="block text-xs font-semibold text-slate-600">
                  Apellido
                </label>
                <input
                  type="text"
                  maxLength={100}
                  value={filtroApellido}
                  onChange={(e) =>
                    setFiltroApellido(e.target.value.toUpperCase())
                  }
                  placeholder="EJ: PEREZ"
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase focus:border-sky-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-600">
                  Nombre
                </label>
                <input
                  type="text"
                  maxLength={100}
                  value={filtroNombre}
                  onChange={(e) =>
                    setFiltroNombre(e.target.value.toUpperCase())
                  }
                  placeholder="EJ: JUAN"
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase focus:border-sky-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-600">
                  Nro Candidato (Legajo)
                </label>
                <input
                  type="text"
                  maxLength={20}
                  value={filtroNroCandidato}
                  onChange={(e) =>
                    setFiltroNroCandidato(e.target.value.toUpperCase())
                  }
                  placeholder="EJ: 5001"
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase focus:border-sky-500 focus:outline-none"
                />
              </div>
              <div className="flex items-end">
                <button
                  type="submit"
                  disabled={cargando}
                  className="w-full rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-800 disabled:opacity-50"
                >
                  {cargando ? "Buscando..." : "Buscar"}
                </button>
              </div>
            </div>
          </form>

          <div className="grid gap-6 lg:grid-cols-2">
            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-bold text-slate-800">
                  Resultados de Búsqueda ({resultadosBusqueda.length})
                </h3>
                <button
                  type="button"
                  onClick={manejarAgregarCandidatos}
                  className="rounded-lg bg-sky-600 px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-sky-700"
                >
                  Agregar seleccionados →
                </button>
              </div>
              <div className="mt-3 max-h-80 overflow-auto rounded-lg border border-slate-200">
                <table className="w-full text-left text-xs">
                  <thead className="bg-slate-100 text-slate-700">
                    <tr>
                      <th className="p-2.5">Sel.</th>
                      <th className="p-2.5">Legajo</th>
                      <th className="p-2.5">Apellido y Nombre</th>
                      <th className="p-2.5">Documento</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {resultadosBusqueda.length === 0 ? (
                      <tr>
                        <td
                          colSpan={4}
                          className="p-4 text-center text-slate-500"
                        >
                          No se encontraron candidatos activos.
                        </td>
                      </tr>
                    ) : (
                      resultadosBusqueda.map((c) => {
                        const yaAgregado = candidatosAEvaluar.some(
                          (x) => x.legajo === c.legajo
                        );
                        return (
                          <tr
                            key={c.legajo}
                            onClick={() =>
                              !yaAgregado &&
                              alternarSeleccionResultado(c.legajo)
                            }
                            className={`cursor-pointer hover:bg-slate-50 ${
                              yaAgregado ? "opacity-50" : ""
                            }`}
                          >
                            <td className="p-2.5">
                              <input
                                type="checkbox"
                                disabled={yaAgregado}
                                checked={
                                  yaAgregado ||
                                  seleccionadosResultados.includes(c.legajo)
                                }
                                onChange={() =>
                                  alternarSeleccionResultado(c.legajo)
                                }
                              />
                            </td>
                            <td className="p-2.5 font-mono font-semibold">
                              {c.legajo}
                            </td>
                            <td className="p-2.5">
                              {c.apellido}, {c.nombre}
                            </td>
                            <td className="p-2.5">
                              {c.tipoDocumento} {c.nroDocumento}
                            </td>
                          </tr>
                        );
                      })
                    )}
                  </tbody>
                </table>
              </div>
            </div>

            <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-bold text-slate-800">
                  Candidatos a Evaluar ({candidatosAEvaluar.length})
                </h3>
                <button
                  type="button"
                  onClick={manejarQuitarCandidatos}
                  disabled={seleccionadosAEvaluar.length === 0}
                  className="rounded-lg border border-red-300 bg-red-50 px-3.5 py-1.5 text-xs font-semibold text-red-700 hover:bg-red-100 disabled:opacity-40"
                >
                  Quitar seleccionados
                </button>
              </div>
              <div className="mt-3 max-h-80 overflow-auto rounded-lg border border-slate-200">
                <table className="w-full text-left text-xs">
                  <thead className="bg-slate-100 text-slate-700">
                    <tr>
                      <th className="p-2.5">Sel.</th>
                      <th className="p-2.5">Legajo</th>
                      <th className="p-2.5">Apellido y Nombre</th>
                      <th className="p-2.5">Documento</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {candidatosAEvaluar.length === 0 ? (
                      <tr>
                        <td
                          colSpan={4}
                          className="p-4 text-center text-slate-500"
                        >
                          Aún no agregó candidatos a evaluar.
                        </td>
                      </tr>
                    ) : (
                      candidatosAEvaluar.map((c) => (
                        <tr
                          key={c.legajo}
                          onClick={() => alternarSeleccionAEvaluar(c.legajo)}
                          className="cursor-pointer hover:bg-slate-50"
                        >
                          <td className="p-2.5">
                            <input
                              type="checkbox"
                              checked={seleccionadosAEvaluar.includes(c.legajo)}
                              onChange={() =>
                                alternarSeleccionAEvaluar(c.legajo)
                              }
                            />
                          </td>
                          <td className="p-2.5 font-mono font-semibold">
                            {c.legajo}
                          </td>
                          <td className="p-2.5">
                            {c.apellido}, {c.nombre}
                          </td>
                          <td className="p-2.5">
                            {c.tipoDocumento} {c.nroDocumento}
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          <div className="flex justify-between pt-2">
            <button
              type="button"
              onClick={() => router.push("/")}
              className="rounded-lg border border-slate-300 bg-white px-5 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-100"
            >
              Volver
            </button>
            <button
              type="button"
              disabled={cargando}
              onClick={avanzarAPaso2}
              className="rounded-lg bg-sky-600 px-6 py-2.5 text-sm font-semibold text-white hover:bg-sky-700 disabled:opacity-50"
            >
              {cargando ? "Verificando..." : "Siguiente →"}
            </button>
          </div>
        </div>
      )}

      {paso === 2 && (
        <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-6">
          <div>
            <h2 className="text-base font-bold text-slate-900">
              Seleccionar Puesto / Función a Evaluar
            </h2>
            <p className="text-xs text-slate-600 mt-1">
              Candidatos seleccionados: {candidatosAEvaluar.length}. Elija la
              función para revisar sus competencias requeridas y verificar su
              evaluabilidad.
            </p>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700">
              Puesto / Función *
            </label>
            <select
              value={codigoPuestoSeleccionado}
              onChange={(e) => {
                setErrorMsg(null);
                setCodigoPuestoSeleccionado(
                  e.target.value ? Number(e.target.value) : ""
                );
              }}
              className="mt-1.5 w-full max-w-xl rounded-lg border border-slate-300 px-3 py-2.5 text-sm focus:border-sky-500 focus:outline-none"
            >
              <option value="">-- SELECCIONE UNA FUNCIÓN --</option>
              {puestos.map((p) => (
                <option key={p.codigo} value={p.codigo}>
                  [{p.codigo}] {p.nombre} — {p.nombreEmpresa}
                </option>
              ))}
            </select>
          </div>

          {puestoActual && (
            <div className="space-y-3">
              <div className="rounded-lg bg-slate-50 p-3.5 text-xs text-slate-700">
                <strong>Empresa:</strong> {puestoActual.nombreEmpresa} &nbsp;|&nbsp;{" "}
                <strong>Descripción:</strong> {puestoActual.descripcion}
              </div>
              <h3 className="text-xs font-bold uppercase tracking-wider text-slate-700">
                Competencias Requeridas del Puesto
              </h3>
              <div className="overflow-auto rounded-lg border border-slate-200">
                <table className="w-full text-left text-xs">
                  <thead className="bg-slate-100 text-slate-700">
                    <tr>
                      <th className="p-3">Código</th>
                      <th className="p-3">Competencia</th>
                      <th className="p-3">Puntaje Mínimo Requerido (0 a 10)</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {puestoActual.competencias.map((comp) => (
                      <tr key={comp.codigoCompetencia}>
                        <td className="p-3 font-mono">
                          {comp.codigoCompetencia}
                        </td>
                        <td className="p-3 font-semibold">
                          {comp.nombreCompetencia}
                        </td>
                        <td className="p-3">{comp.puntajeMinimo.toFixed(2)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          <div className="flex justify-between pt-2">
            <button
              type="button"
              onClick={() => setPaso(1)}
              className="rounded-lg border border-slate-300 bg-white px-5 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-100"
            >
              Cancelar / Atrás
            </button>
            <button
              type="button"
              disabled={cargando}
              onClick={avanzarAPaso3}
              className="rounded-lg bg-sky-600 px-6 py-2.5 text-sm font-semibold text-white hover:bg-sky-700 disabled:opacity-50"
            >
              {cargando ? "Validando y generando claves..." : "Siguiente →"}
            </button>
          </div>
        </div>
      )}

      {paso === 3 && puestoActual && (
        <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-6">
          <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-200 pb-4">
            <div>
              <h2 className="text-lg font-bold text-slate-900">
                Candidatos a Evaluar y Claves Generadas
              </h2>
              <p className="text-xs text-slate-600 mt-0.5">
                <strong>Puesto:</strong> {puestoActual.nombre} &nbsp;|&nbsp;{" "}
                <strong>Empresa:</strong> {puestoActual.nombreEmpresa}
              </p>
            </div>
            <span className="rounded-full bg-amber-100 px-3 py-1 text-xs font-semibold text-amber-800">
              Vista previa — Presione Finalizar para guardar
            </span>
          </div>

          <div className="overflow-auto rounded-lg border border-slate-200">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-100 text-slate-700">
                <tr>
                  <th className="p-3">Apellido</th>
                  <th className="p-3">Nombre</th>
                  <th className="p-3">Tipo Documento</th>
                  <th className="p-3">Nro Documento</th>
                  <th className="p-3">Nro Candidato</th>
                  <th className="p-3">Clave de Ingreso</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {clavesGeneradas.map((item) => (
                  <tr key={item.nroCandidato}>
                    <td className="p-3 font-semibold">{item.apellido}</td>
                    <td className="p-3">{item.nombre}</td>
                    <td className="p-3">{item.tipoDocumento}</td>
                    <td className="p-3 font-mono">{item.nroDocumento}</td>
                    <td className="p-3 font-mono">{item.nroCandidato}</td>
                    <td className="p-3">
                      <code className="rounded bg-sky-50 px-2 py-1 font-mono text-xs font-bold text-sky-900 border border-sky-200">
                        {item.claveAcceso}
                      </code>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className="flex justify-between pt-2">
            <button
              type="button"
              onClick={() => {
                reiniciarFlujo();
                setInfoMsg(
                  "Operación cancelada. No se generó ninguna evaluación."
                );
              }}
              className="rounded-lg border border-slate-300 bg-white px-5 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-100"
            >
              Cancelar
            </button>
            <button
              type="button"
              disabled={cargando}
              onClick={manejarFinalizarEvaluacion}
              className="rounded-lg bg-emerald-600 px-6 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
            >
              {cargando ? "Guardando..." : "Finalizar y Generar Evaluación"}
            </button>
          </div>
        </div>
      )}

      {/* Modal 9.A: Competencias no evaluables (finaliza el CU y vuelve al inicio) */}
      {modalNoEvaluables && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl space-y-4">
            <h3 className="text-base font-bold text-red-700">
              Competencias No Evaluables
            </h3>
            <p className="text-sm text-slate-700">{modalNoEvaluables}</p>
            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => {
                  setModalNoEvaluables(null);
                  router.push("/");
                }}
                className="rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-800"
              >
                Aceptar y volver al inicio
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Modal Paso 13: Confirmación de exportación a Excel (.xls) */}
      {evaluacionCreada && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl space-y-4">
            <h3 className="text-base font-bold text-emerald-700">
              Evaluación #{evaluacionCreada.nroEvaluacion} Registrada
            </h3>
            <p className="text-sm text-slate-700">{evaluacionCreada.mensaje}</p>
            <div className="flex justify-end gap-3 pt-2">
              <button
                type="button"
                onClick={() => {
                  setEvaluacionCreada(null);
                  reiniciarFlujo();
                  setInfoMsg(
                    "Evaluación registrada correctamente sin exportar Excel."
                  );
                }}
                className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-100"
              >
                No
              </button>
              <button
                type="button"
                disabled={cargando}
                onClick={manejarExportarExcel}
                className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
              >
                {cargando ? "Exportando..." : "Sí, descargar Excel (.xls)"}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
