"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import {
  buscarPuestosOrdenMerito,
  EvaluacionMeritoDTO,
  generarOrdenMerito,
  LineaOrdenDeMeritoDTO,
  obtenerEvaluacionesDePuesto,
  OrdenDeMeritoDTO,
  PuestoOrdenMeritoDTO,
} from "@/lib/evaluaciones-api";

function formatearFechaHora(iso?: string | null): string {
  if (!iso) return "-";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleString("es-AR", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

export default function OrdenDeMeritoPage() {
  const router = useRouter();
  const [cargando, setCargando] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [infoMsg, setInfoMsg] = useState<string | null>(null);

  // Búsqueda de puestos (lista todos al abrir — Decisión #2)
  const [filtroCodigo, setFiltroCodigo] = useState("");
  const [filtroNombre, setFiltroNombre] = useState("");
  const [filtroEmpresa, setFiltroEmpresa] = useState("");
  const [puestos, setPuestos] = useState<PuestoOrdenMeritoDTO[]>([]);
  const [puestoSeleccionado, setPuestoSeleccionado] =
    useState<PuestoOrdenMeritoDTO | null>(null);

  // Modal de selección de evaluaciones
  const [modalEvaluacionesAbierto, setModalEvaluacionesAbierto] =
    useState(false);
  const [evaluacionesPuesto, setEvaluacionesPuesto] = useState<
    EvaluacionMeritoDTO[]
  >([]);
  const [idsEvaluacionesSeleccionadas, setIdsEvaluacionesSeleccionadas] =
    useState<number[]>([]);

  // Reporte generado
  const [ordenGenerado, setOrdenGenerado] = useState<OrdenDeMeritoDTO | null>(
    null
  );

  useEffect(() => {
    void cargarPuestos({});
  }, []);

  async function cargarPuestos(filtros: {
    codigo?: string;
    nombre?: string;
    empresa?: string;
  }) {
    setErrorMsg(null);
    try {
      setCargando(true);
      const lista = await buscarPuestosOrdenMerito(filtros);
      setPuestos(lista);
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : "No se pudieron cargar los puestos activos"
      );
    } finally {
      setCargando(false);
    }
  }

  async function manejarBuscar(e: React.FormEvent) {
    e.preventDefault();
    setPuestoSeleccionado(null);
    await cargarPuestos({
      codigo: filtroCodigo.trim(),
      nombre: filtroNombre.trim(),
      empresa: filtroEmpresa.trim(),
    });
  }

  async function manejarAbrirModalEvaluaciones() {
    setErrorMsg(null);
    setInfoMsg(null);
    if (!puestoSeleccionado) {
      setErrorMsg(
        "Seleccione un puesto de la tabla antes de emitir el Orden de Mérito."
      );
      return;
    }

    try {
      setCargando(true);
      const evals = await obtenerEvaluacionesDePuesto(
        puestoSeleccionado.codigo
      );
      setEvaluacionesPuesto(evals);
      setIdsEvaluacionesSeleccionadas(evals.map((ev) => ev.idEvaluacion));
      setModalEvaluacionesAbierto(true);
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : "El puesto seleccionado no posee evaluaciones"
      );
    } finally {
      setCargando(false);
    }
  }

  const todasMarcadas =
    evaluacionesPuesto.length > 0 &&
    idsEvaluacionesSeleccionadas.length === evaluacionesPuesto.length;

  function alternarTodas() {
    if (todasMarcadas) {
      setIdsEvaluacionesSeleccionadas([]);
    } else {
      setIdsEvaluacionesSeleccionadas(
        evaluacionesPuesto.map((ev) => ev.idEvaluacion)
      );
    }
  }

  function alternarEvaluacion(idEvaluacion: number) {
    setIdsEvaluacionesSeleccionadas((prev) =>
      prev.includes(idEvaluacion)
        ? prev.filter((id) => id !== idEvaluacion)
        : [...prev, idEvaluacion]
    );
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

  async function manejarConfirmarEvaluaciones() {
    if (!puestoSeleccionado) return;
    if (idsEvaluacionesSeleccionadas.length === 0) {
      setErrorMsg("Debe seleccionar al menos una evaluación.");
      return;
    }

    setErrorMsg(null);
    try {
      setCargando(true);
      const dto = await generarOrdenMerito(
        puestoSeleccionado.codigo,
        idsEvaluacionesSeleccionadas,
        obtenerIdUsuarioSesion()
      );
      setOrdenGenerado(dto);
      setModalEvaluacionesAbierto(false);
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : "Error al generar el Orden de Mérito"
      );
    } finally {
      setCargando(false);
    }
  }

  function manejarImprimir() {
    if (!ordenGenerado) return;
    window.print();
    setInfoMsg(
      `El orden de mérito para el puesto ${ordenGenerado.nombrePuesto} ha sido impreso correctamente.`
    );
  }

  return (
    <div className="mx-auto max-w-6xl px-6 py-8">
      <div className="no-print mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <span className="text-xs font-bold uppercase tracking-wider text-indigo-700">
            CU 28 · Reportes y Ranking
          </span>
          <h1 className="text-2xl font-bold text-slate-900">
            Emitir Orden de Mérito
          </h1>
        </div>
        {ordenGenerado && (
          <div className="flex gap-3">
            <button
              type="button"
              onClick={() => {
                setOrdenGenerado(null);
                setInfoMsg(null);
              }}
              className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-100"
            >
              ← Volver a búsqueda
            </button>
            <button
              type="button"
              onClick={manejarImprimir}
              className="rounded-lg bg-indigo-600 px-5 py-2 text-sm font-semibold text-white hover:bg-indigo-700"
            >
              Imprimir / Exportar PDF
            </button>
          </div>
        )}
      </div>

      {errorMsg && (
        <div
          role="alert"
          className="no-print mb-5 rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-sm font-medium text-red-800"
        >
          {errorMsg}
        </div>
      )}

      {infoMsg && (
        <div
          role="status"
          className="no-print mb-5 rounded-xl border border-emerald-300 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-800"
        >
          {infoMsg}
        </div>
      )}

      {!ordenGenerado ? (
        <div className="space-y-6">
          <form
            onSubmit={manejarBuscar}
            className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"
          >
            <h2 className="text-sm font-bold uppercase tracking-wide text-slate-700">
              Filtros de Búsqueda de Puestos
            </h2>
            <div className="mt-4 grid gap-4 sm:grid-cols-4">
              <div>
                <label className="block text-xs font-semibold text-slate-600">
                  Código
                </label>
                <input
                  type="text"
                  maxLength={20}
                  value={filtroCodigo}
                  onChange={(e) =>
                    setFiltroCodigo(e.target.value.toUpperCase())
                  }
                  placeholder="EJ: 301"
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase focus:border-indigo-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-600">
                  Nombre del Puesto
                </label>
                <input
                  type="text"
                  maxLength={100}
                  value={filtroNombre}
                  onChange={(e) =>
                    setFiltroNombre(e.target.value.toUpperCase())
                  }
                  placeholder="EJ: DESARROLLADOR"
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase focus:border-indigo-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-600">
                  Empresa
                </label>
                <input
                  type="text"
                  maxLength={100}
                  value={filtroEmpresa}
                  onChange={(e) =>
                    setFiltroEmpresa(e.target.value.toUpperCase())
                  }
                  placeholder="EJ: TECHSOLUTIONS"
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase focus:border-indigo-500 focus:outline-none"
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

          <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <h3 className="text-sm font-bold text-slate-800">
              Puestos Activos ({puestos.length})
            </h3>
            <div className="mt-3 overflow-auto rounded-lg border border-slate-200">
              <table className="w-full text-left text-xs">
                <thead className="bg-slate-100 text-slate-700">
                  <tr>
                    <th className="p-3">Código</th>
                    <th className="p-3">Nombre del Puesto</th>
                    <th className="p-3">Empresa</th>
                    <th className="p-3">Candidatos Evaluados</th>
                    <th className="p-3">Evaluaciones Completas</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {puestos.length === 0 ? (
                    <tr>
                      <td
                        colSpan={5}
                        className="p-5 text-center text-slate-500"
                      >
                        No se encontraron puestos activos con los criterios
                        ingresados.
                      </td>
                    </tr>
                  ) : (
                    puestos.map((p) => {
                      const activo = puestoSeleccionado?.codigo === p.codigo;
                      return (
                        <tr
                          key={p.codigo}
                          onClick={() => setPuestoSeleccionado(p)}
                          className={`cursor-pointer transition-colors ${
                            activo
                              ? "bg-indigo-50 font-semibold text-indigo-950"
                              : "hover:bg-slate-50"
                          }`}
                        >
                          <td className="p-3 font-mono">{p.codigo}</td>
                          <td className="p-3">{p.nombre}</td>
                          <td className="p-3">{p.nombreEmpresa}</td>
                          <td className="p-3">{p.cantidadCandidatos}</td>
                          <td className="p-3">
                            {p.cantidadEvaluacionesCompletas}
                          </td>
                        </tr>
                      );
                    })
                  )}
                </tbody>
              </table>
            </div>

            <div className="mt-5 flex justify-between">
              <button
                type="button"
                onClick={() => router.push("/")}
                className="rounded-lg border border-slate-300 bg-white px-5 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-100"
              >
                Cancelar
              </button>
              <button
                type="button"
                disabled={cargando || !puestoSeleccionado}
                onClick={manejarAbrirModalEvaluaciones}
                className="rounded-lg bg-indigo-600 px-6 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-40"
              >
                Emitir Orden de Mérito →
              </button>
            </div>
          </div>
        </div>
      ) : (
        <div className="print-card rounded-2xl border border-slate-200 bg-white p-7 shadow-sm space-y-7">
          <div className="border-b border-slate-200 pb-5">
            <span className="text-xs font-bold uppercase tracking-wider text-indigo-700">
              Capit@l Humano — Reporte Oficial
            </span>
            <h2 className="mt-1 text-2xl font-bold text-slate-900">
              Orden de Mérito: {ordenGenerado.nombrePuesto} (#
              {ordenGenerado.codigoPuesto})
            </h2>
            <div className="mt-3 grid gap-2 text-xs text-slate-700 sm:grid-cols-3">
              <div>
                <strong>Empresa:</strong> {ordenGenerado.nombreEmpresa}
              </div>
              <div>
                <strong>Fecha de emisión:</strong>{" "}
                {ordenGenerado.fechaGeneracion}
              </div>
              <div>
                <strong>Emitido por:</strong> {ordenGenerado.emitidoPor}
              </div>
            </div>
            <div className="mt-2 text-xs text-slate-600">
              <strong>Evaluaciones incluidas:</strong>{" "}
              {ordenGenerado.evaluaciones.join(" | ")} &nbsp;·&nbsp;{" "}
              <strong>Total postulantes:</strong>{" "}
              {ordenGenerado.cantidadPostulantes}
            </div>
          </div>

          <TablaCandidatosCompletos
            titulo="1. Candidatos Aprobados (Orden de Mérito)"
            badgeClass="bg-emerald-100 text-emerald-800"
            filas={ordenGenerado.aprobados}
          />

          <TablaCandidatosCompletos
            titulo="2. Candidatos Completos No Aprobados"
            badgeClass="bg-amber-100 text-amber-800"
            filas={ordenGenerado.noAprobados}
          />

          <div className="space-y-2.5">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-bold uppercase tracking-wide text-slate-800">
                3. Resto de Candidatos (Agrupados por Estado)
              </h3>
              <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-semibold text-slate-700">
                {ordenGenerado.resto.length} candidatos
              </span>
            </div>
            {ordenGenerado.resto.length === 0 ? (
              <p className="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs text-slate-500">
                No existen cuestionarios pendientes, incompletos ni sin
                contestar en las evaluaciones seleccionadas.
              </p>
            ) : (
              <div className="overflow-auto rounded-lg border border-slate-200">
                <table className="w-full text-left text-xs">
                  <thead className="bg-slate-100 text-slate-700">
                    <tr>
                      <th className="p-2.5">Estado</th>
                      <th className="p-2.5">Eval.</th>
                      <th className="p-2.5">Documento</th>
                      <th className="p-2.5">Apellido y Nombre</th>
                      <th className="p-2.5">Fecha Inicio</th>
                      <th className="p-2.5">Último Ingreso</th>
                      <th className="p-2.5">Accesos</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {ordenGenerado.resto.map((f, idx) => (
                      <tr key={`${f.nroDocumento}-${f.nroEvaluacion}-${idx}`}>
                        <td className="p-2.5 font-semibold">{f.estadoFinal}</td>
                        <td className="p-2.5 font-mono">#{f.nroEvaluacion}</td>
                        <td className="p-2.5 font-mono">
                          {f.tipoDocumento} {f.nroDocumento}
                        </td>
                        <td className="p-2.5">
                          {f.apellidoCandidato}, {f.nombreCandidato}
                        </td>
                        <td className="p-2.5">
                          {formatearFechaHora(f.fechaInicio)}
                        </td>
                        <td className="p-2.5">
                          {formatearFechaHora(f.fechaUltimoIngreso)}
                        </td>
                        <td className="p-2.5">{f.accesos}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Modal Paso 5-6: Selección de Evaluaciones */}
      {modalEvaluacionesAbierto && puestoSeleccionado && (
        <div className="no-print fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4">
          <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl space-y-4">
            <div>
              <h3 className="text-base font-bold text-slate-900">
                Seleccionar Evaluaciones — {puestoSeleccionado.nombre}
              </h3>
              <p className="text-xs text-slate-600 mt-0.5">
                Marque una o más evaluaciones para consolidar en el Orden de
                Mérito.
              </p>
            </div>

            <div className="space-y-2 rounded-xl border border-slate-200 bg-slate-50 p-3.5 max-h-64 overflow-auto">
              <label className="flex cursor-pointer items-center gap-2.5 border-b border-slate-200 pb-2 text-xs font-bold text-indigo-800">
                <input
                  type="checkbox"
                  checked={todasMarcadas}
                  onChange={alternarTodas}
                  className="h-4 w-4 accent-indigo-600"
                />
                <span>TODAS LAS EVALUACIONES ({evaluacionesPuesto.length})</span>
              </label>

              {evaluacionesPuesto.map((ev) => (
                <label
                  key={ev.idEvaluacion}
                  className="flex cursor-pointer items-center justify-between rounded-lg p-2 text-xs hover:bg-white"
                >
                  <span className="flex items-center gap-2.5">
                    <input
                      type="checkbox"
                      checked={idsEvaluacionesSeleccionadas.includes(
                        ev.idEvaluacion
                      )}
                      onChange={() => alternarEvaluacion(ev.idEvaluacion)}
                      className="h-4 w-4 accent-indigo-600"
                    />
                    <span className="font-semibold">
                      Evaluación #{ev.nroEvaluacion}
                    </span>
                    <span className="text-slate-500">({ev.fechaCreacion})</span>
                  </span>
                  <span className="font-mono text-slate-600">
                    {ev.cantidadCuestionarios} cuest. ({ev.cantidadCompletos}{" "}
                    compl.)
                  </span>
                </label>
              ))}
            </div>

            <div className="flex justify-end gap-3 pt-2">
              <button
                type="button"
                onClick={() => setModalEvaluacionesAbierto(false)}
                className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-100"
              >
                Cancelar
              </button>
              <button
                type="button"
                disabled={cargando}
                onClick={manejarConfirmarEvaluaciones}
                className="rounded-lg bg-indigo-600 px-5 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-50"
              >
                {cargando ? "Generando..." : "Aceptar"}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

function TablaCandidatosCompletos({
  titulo,
  badgeClass,
  filas,
}: {
  titulo: string;
  badgeClass: string;
  filas: LineaOrdenDeMeritoDTO[];
}) {
  return (
    <div className="space-y-2.5">
      <div className="flex items-center justify-between">
        <h3 className="text-sm font-bold uppercase tracking-wide text-slate-800">
          {titulo}
        </h3>
        <span
          className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${badgeClass}`}
        >
          {filas.length} candidatos
        </span>
      </div>
      {filas.length === 0 ? (
        <p className="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs text-slate-500">
          Sin candidatos registrados en esta sección.
        </p>
      ) : (
        <div className="overflow-auto rounded-lg border border-slate-200">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-100 text-slate-700">
              <tr>
                <th className="p-2.5">Posición</th>
                <th className="p-2.5">Eval.</th>
                <th className="p-2.5">Documento</th>
                <th className="p-2.5">Apellido y Nombre</th>
                <th className="p-2.5">Puntaje (0 a 100)</th>
                <th className="p-2.5">Fecha Inicio</th>
                <th className="p-2.5">Fecha Fin</th>
                <th className="p-2.5">Accesos</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {filas.map((f, idx) => (
                <tr key={`${f.nroDocumento}-${f.nroEvaluacion}-${idx}`}>
                  <td className="p-2.5 font-mono font-bold">
                    #{f.posicionRanking ?? idx + 1}
                  </td>
                  <td className="p-2.5 font-mono">#{f.nroEvaluacion}</td>
                  <td className="p-2.5 font-mono">
                    {f.tipoDocumento} {f.nroDocumento}
                  </td>
                  <td className="p-2.5 font-semibold">
                    {f.apellidoCandidato}, {f.nombreCandidato}
                  </td>
                  <td className="p-2.5 font-mono font-bold">
                    {f.puntajeFinal != null ? f.puntajeFinal.toFixed(2) : "-"}
                  </td>
                  <td className="p-2.5">{formatearFechaHora(f.fechaInicio)}</td>
                  <td className="p-2.5">{formatearFechaHora(f.fechaFin)}</td>
                  <td className="p-2.5">{f.accesos}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
