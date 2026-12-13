"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { FormEvent, useCallback, useEffect, useRef, useState } from "react";
import {
  ApiError,
  EVENTO_SESION,
  SesionUsuario,
  obtenerSesion,
} from "../../lib/acceso-api";
import {
  CompetenciaCatalogoItem,
  PuestoDTO,
  buscarPuestos,
  crearPuesto,
  listarCompetenciasCatalogo,
  listarEmpresasActivas,
} from "../../lib/puestos-api";

interface CompetenciaAsignada {
  codigoCompetencia: number;
  nombreCompetencia: string;
  puntajeMinimo: number;
}

export default function PuestosPage() {
  const router = useRouter();
  const codigoInputRef = useRef<HTMLInputElement | null>(null);
  const [sesion, setSesion] = useState<SesionUsuario | null>(null);

  const [competenciasCatalogo, setCompetenciasCatalogo] = useState<
    CompetenciaCatalogoItem[]
  >([]);
  const [empresas, setEmpresas] = useState<string[]>([]);
  const [cargandoCatalogos, setCargandoCatalogos] = useState(false);
  const [errorCatalogos, setErrorCatalogos] = useState<string | null>(null);

  const [codigo, setCodigo] = useState("");
  const [nombre, setNombre] = useState("");
  const [nombreEmpresa, setNombreEmpresa] = useState("");
  const [descripcion, setDescripcion] = useState("");

  const [codigoCompetenciaSel, setCodigoCompetenciaSel] = useState("");
  const [puntajeMinimoInput, setPuntajeMinimoInput] = useState("6");
  const [competenciasAsignadas, setCompetenciasAsignadas] = useState<
    CompetenciaAsignada[]
  >([]);

  const [guardando, setGuardando] = useState(false);
  const [errorAlta, setErrorAlta] = useState<string | null>(null);
  const [erroresCampos, setErroresCampos] = useState<Record<string, string>>(
    {}
  );
  const [mensajeExito, setMensajeExito] = useState<string | null>(null);
  const [puestoCreadoNombre, setPuestoCreadoNombre] = useState<string | null>(
    null
  );

  const [filtroCodigo, setFiltroCodigo] = useState("");
  const [filtroNombre, setFiltroNombre] = useState("");
  const [filtroEmpresa, setFiltroEmpresa] = useState("");
  const [puestos, setPuestos] = useState<PuestoDTO[]>([]);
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

  const cargarCatalogos = useCallback(async () => {
    setCargandoCatalogos(true);
    setErrorCatalogos(null);
    try {
      const [comps, emps] = await Promise.all([
        listarCompetenciasCatalogo(),
        listarEmpresasActivas(),
      ]);
      setCompetenciasCatalogo(comps);
      setEmpresas(emps);
    } catch (err) {
      if (err instanceof ApiError) {
        setErrorCatalogos(err.message);
      } else {
        setErrorCatalogos(
          "No se pudieron cargar las competencias o empresas activas."
        );
      }
    } finally {
      setCargandoCatalogos(false);
    }
  }, []);

  const cargarPuestos = useCallback(
    async (filtros?: { codigo?: string; nombre?: string; empresa?: string }) => {
      setCargandoListado(true);
      setErrorListado(null);
      try {
        const lista = await buscarPuestos(filtros);
        setPuestos(lista);
      } catch (err) {
        if (err instanceof ApiError) {
          setErrorListado(err.message);
        } else {
          setErrorListado("No se pudo obtener el listado de puestos.");
        }
      } finally {
        setCargandoListado(false);
      }
    },
    []
  );

  useEffect(() => {
    if (sesion?.rol !== "CANDIDATO") {
      void Promise.resolve().then(() => {
        void cargarCatalogos();
        void cargarPuestos();
      });
    }
  }, [sesion?.rol, cargarCatalogos, cargarPuestos]);

  const competenciasDisponibles = competenciasCatalogo.filter(
    (c) =>
      !competenciasAsignadas.some((a) => a.codigoCompetencia === c.codigo)
  );

  const handleAgregarCompetencia = () => {
    setErrorAlta(null);
    const cod = Number(codigoCompetenciaSel);
    const puntaje = Number(puntajeMinimoInput);

    if (!codigoCompetenciaSel || Number.isNaN(cod)) {
      setErrorAlta("Seleccione una competencia del catálogo para agregar.");
      return;
    }

    if (Number.isNaN(puntaje) || puntaje < 0 || puntaje > 10) {
      setErrorAlta("El puntaje mínimo debe ser un número entre 0 y 10.");
      return;
    }

    if (competenciasAsignadas.some((c) => c.codigoCompetencia === cod)) {
      setErrorAlta("Esa competencia ya fue agregada al puesto.");
      return;
    }

    const item = competenciasCatalogo.find((c) => c.codigo === cod);
    if (!item) {
      setErrorAlta("No se encontró la competencia seleccionada.");
      return;
    }

    setCompetenciasAsignadas((prev) => [
      ...prev,
      {
        codigoCompetencia: item.codigo,
        nombreCompetencia: item.nombre,
        puntajeMinimo: puntaje,
      },
    ]);
    setCodigoCompetenciaSel("");
    setPuntajeMinimoInput("6");
  };

  const handleQuitarCompetencia = (codigoCompetencia: number) => {
    setCompetenciasAsignadas((prev) =>
      prev.filter((c) => c.codigoCompetencia !== codigoCompetencia)
    );
  };

  const handleActualizarPuntaje = (
    codigoCompetencia: number,
    nuevoValor: string
  ) => {
    const parsed = Number(nuevoValor);
    if (Number.isNaN(parsed)) return;
    setCompetenciasAsignadas((prev) =>
      prev.map((c) =>
        c.codigoCompetencia === codigoCompetencia
          ? { ...c, puntajeMinimo: parsed }
          : c
      )
    );
  };

  const handleLimpiarFormulario = () => {
    setCodigo("");
    setNombre("");
    setNombreEmpresa("");
    setDescripcion("");
    setCodigoCompetenciaSel("");
    setPuntajeMinimoInput("6");
    setCompetenciasAsignadas([]);
    setErrorAlta(null);
    setErroresCampos({});
    setMensajeExito(null);
  };

  const handleSubmitAlta = async (e: FormEvent) => {
    e.preventDefault();
    setErrorAlta(null);
    setErroresCampos({});
    setMensajeExito(null);

    const codigoNum = Number(codigo);
    if (!codigo.trim() || !Number.isInteger(codigoNum) || codigoNum <= 0) {
      setErrorAlta("El código del puesto debe ser un número entero positivo.");
      return;
    }

    if (!nombre.trim()) {
      setErrorAlta("El nombre del puesto es obligatorio.");
      return;
    }

    if (!nombreEmpresa.trim()) {
      setErrorAlta("El nombre de la empresa es obligatorio.");
      return;
    }

    if (!descripcion.trim()) {
      setErrorAlta("La descripción del puesto es obligatoria.");
      return;
    }

    if (competenciasAsignadas.length === 0) {
      setErrorAlta("Debe asignar al menos una competencia al puesto.");
      return;
    }

    const puntajeInvalido = competenciasAsignadas.find(
      (c) =>
        Number.isNaN(c.puntajeMinimo) ||
        c.puntajeMinimo < 0 ||
        c.puntajeMinimo > 10
    );
    if (puntajeInvalido) {
      setErrorAlta(
        `El puntaje mínimo de "${puntajeInvalido.nombreCompetencia}" debe estar entre 0 y 10.`
      );
      return;
    }

    setGuardando(true);
    try {
      const creado = await crearPuesto({
        codigo: codigoNum,
        nombre: nombre.trim().toUpperCase(),
        nombreEmpresa: nombreEmpresa.trim().toUpperCase(),
        descripcion: descripcion.trim().toUpperCase(),
        competencias: competenciasAsignadas.map((c) => ({
          codigoCompetencia: c.codigoCompetencia,
          puntajeMinimo: c.puntajeMinimo,
        })),
        idUsuario: sesion?.idUsuario ?? null,
      });

      setMensajeExito(
        `Puesto #${creado.codigo} "${creado.nombre}" creado correctamente para ${creado.nombreEmpresa}.`
      );
      setPuestoCreadoNombre(creado.nombre);
      setCodigo("");
      setNombre("");
      setNombreEmpresa("");
      setDescripcion("");
      setCompetenciasAsignadas([]);
      setCodigoCompetenciaSel("");
      setPuntajeMinimoInput("6");

      await Promise.all([
        cargarCatalogos(),
        cargarPuestos({
          codigo: filtroCodigo,
          nombre: filtroNombre,
          empresa: filtroEmpresa,
        }),
      ]);
    } catch (err) {
      if (err instanceof ApiError) {
        setErrorAlta(err.message);
        if (err.fieldErrors) {
          setErroresCampos(err.fieldErrors);
        }
      } else {
        setErrorAlta("No se pudo conectar con el servidor para crear el puesto.");
      }
    } finally {
      setGuardando(false);
    }
  };

  const handleCargarOtroPuesto = () => {
    setPuestoCreadoNombre(null);
    setTimeout(() => codigoInputRef.current?.focus(), 0);
  };

  const handleFinalizarCarga = () => {
    setPuestoCreadoNombre(null);
    router.push("/");
  };

  const handleBuscar = async (e: FormEvent) => {
    e.preventDefault();
    await cargarPuestos({
      codigo: filtroCodigo,
      nombre: filtroNombre,
      empresa: filtroEmpresa,
    });
  };

  const handleLimpiarFiltros = async () => {
    setFiltroCodigo("");
    setFiltroNombre("");
    setFiltroEmpresa("");
    await cargarPuestos();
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
            Su sesión actual corresponde al perfil de Candidato. La gestión de
            puestos y funciones está habilitada únicamente para Consultores.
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
      {/* Diálogo de confirmación tras el alta (CU09) */}
      {puestoCreadoNombre && (
        <div
          role="dialog"
          aria-modal="true"
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 px-4"
        >
          <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-xl">
            <span className="inline-block rounded-full bg-emerald-100 px-3 py-1 text-xs font-semibold uppercase tracking-wide text-emerald-800">
              Alta confirmada
            </span>
            <h2 className="mt-3 text-lg font-bold text-slate-900">
              El puesto {puestoCreadoNombre} se ha creado correctamente
            </h2>
            <p className="mt-2 text-sm text-slate-600">
              ¿Desea cargar otro puesto o función?
            </p>
            <div className="mt-6 flex flex-wrap justify-end gap-3">
              <button
                type="button"
                onClick={handleFinalizarCarga}
                className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-100 transition-colors"
              >
                No, volver al inicio
              </button>
              <button
                type="button"
                onClick={handleCargarOtroPuesto}
                className="rounded-lg bg-sky-600 px-4 py-2 text-sm font-semibold text-white hover:bg-sky-700 transition-colors"
              >
                Sí, cargar otro
              </button>
            </div>
          </div>
        </div>
      )}

      <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <span className="inline-block rounded-full bg-sky-100 px-3 py-1 text-xs font-semibold uppercase tracking-wide text-sky-800">
          CU 09 · Consultor
        </span>
        <h1 className="mt-2 text-2xl font-bold tracking-tight text-slate-900">
          Alta de Puesto o Función
        </h1>
        <p className="mt-1 text-sm text-slate-600">
          Registre un nuevo puesto con su empresa, descripción y al menos una
          competencia con puntaje mínimo requerido (de 0 a 10).
        </p>

        {errorCatalogos && (
          <div className="mt-4 flex flex-wrap items-center justify-between gap-2 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
            <span>{errorCatalogos}</span>
            <button
              type="button"
              onClick={cargarCatalogos}
              className="rounded-md border border-amber-300 bg-white px-3 py-1 text-xs font-semibold text-amber-900 hover:bg-amber-100"
            >
              Reintentar
            </button>
          </div>
        )}

        {mensajeExito && (
          <div
            role="status"
            className="mt-4 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-800"
          >
            {mensajeExito}
          </div>
        )}

        {errorAlta && (
          <div
            role="alert"
            className="mt-4 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm font-medium text-red-800"
          >
            <p>{errorAlta}</p>
            {Object.keys(erroresCampos).length > 0 && (
              <ul className="mt-2 list-disc pl-5 text-xs font-normal">
                {Object.entries(erroresCampos).map(([campo, msg]) => (
                  <li key={campo}>
                    <strong>{campo}:</strong> {msg}
                  </li>
                ))}
              </ul>
            )}
          </div>
        )}

        <form onSubmit={handleSubmitAlta} className="mt-6 space-y-5">
          <div className="grid gap-4 sm:grid-cols-3">
            <div>
              <label
                htmlFor="codigoPuesto"
                className="block text-sm font-semibold text-slate-700"
              >
                Código <span className="text-red-600">*</span>
              </label>
              <input
                ref={codigoInputRef}
                id="codigoPuesto"
                type="number"
                min={1}
                step={1}
                value={codigo}
                onChange={(e) => setCodigo(e.target.value)}
                placeholder="Ej: 105"
                className="mt-1.5 w-full rounded-lg border border-slate-300 px-3.5 py-2 text-sm text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
              />
            </div>

            <div>
              <label
                htmlFor="nombrePuesto"
                className="block text-sm font-semibold text-slate-700"
              >
                Nombre del puesto <span className="text-red-600">*</span>
              </label>
              <input
                id="nombrePuesto"
                type="text"
                maxLength={100}
                value={nombre}
                onChange={(e) => setNombre(e.target.value.toUpperCase())}
                placeholder="Ej: ANALISTA FUNCIONAL"
                className="mt-1.5 w-full rounded-lg border border-slate-300 px-3.5 py-2 text-sm uppercase text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
              />
            </div>

            <div>
              <label
                htmlFor="nombreEmpresa"
                className="block text-sm font-semibold text-slate-700"
              >
                Empresa <span className="text-red-600">*</span>
              </label>
              <input
                id="nombreEmpresa"
                type="text"
                list="lista-empresas-activas"
                maxLength={100}
                value={nombreEmpresa}
                onChange={(e) => setNombreEmpresa(e.target.value.toUpperCase())}
                placeholder="Ej: TECH CORP SA"
                className="mt-1.5 w-full rounded-lg border border-slate-300 px-3.5 py-2 text-sm uppercase text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
              />
              <datalist id="lista-empresas-activas">
                {empresas.map((emp) => (
                  <option key={emp} value={emp} />
                ))}
              </datalist>
            </div>
          </div>

          <div>
            <div className="flex items-center justify-between">
              <label
                htmlFor="descripcionPuesto"
                className="block text-sm font-semibold text-slate-700"
              >
                Descripción <span className="text-red-600">*</span>
              </label>
              <span className="text-xs text-slate-500">
                {descripcion.length}/500
              </span>
            </div>
            <textarea
              id="descripcionPuesto"
              rows={3}
              maxLength={500}
              value={descripcion}
              onChange={(e) => setDescripcion(e.target.value.toUpperCase())}
              placeholder="DESCRIPCIÓN GENERAL DE RESPONSABILIDADES Y PERFIL BUSCADO..."
              className="mt-1.5 w-full rounded-lg border border-slate-300 px-3.5 py-2 text-sm uppercase text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
            />
          </div>

          <div className="rounded-xl border border-slate-200 bg-slate-50 p-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="text-sm font-bold text-slate-900">
                Competencias requeridas y puntaje mínimo (0 a 10){" "}
                <span className="text-red-600">*</span>
              </h2>
              <span className="text-xs text-slate-600">
                {competenciasAsignadas.length} asignada(s)
              </span>
            </div>

            <div className="mt-3 grid gap-3 sm:grid-cols-12 sm:items-end">
              <div className="sm:col-span-6">
                <label
                  htmlFor="selectorCompetencia"
                  className="block text-xs font-semibold uppercase text-slate-600"
                >
                  Competencia
                </label>
                <select
                  id="selectorCompetencia"
                  value={codigoCompetenciaSel}
                  onChange={(e) => setCodigoCompetenciaSel(e.target.value)}
                  disabled={cargandoCatalogos}
                  className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
                >
                  <option value="">
                    {cargandoCatalogos
                      ? "Cargando competencias..."
                      : competenciasDisponibles.length === 0
                      ? "No hay más competencias disponibles"
                      : "Seleccione una competencia..."}
                  </option>
                  {competenciasDisponibles.map((comp) => (
                    <option key={comp.codigo} value={comp.codigo}>
                      [{comp.codigo}] {comp.nombre}
                    </option>
                  ))}
                </select>
              </div>

              <div className="sm:col-span-3">
                <label
                  htmlFor="puntajeMinimo"
                  className="block text-xs font-semibold uppercase text-slate-600"
                >
                  Puntaje mínimo (0–10)
                </label>
                <input
                  id="puntajeMinimo"
                  type="number"
                  min={0}
                  max={10}
                  step={0.5}
                  value={puntajeMinimoInput}
                  onChange={(e) => setPuntajeMinimoInput(e.target.value)}
                  className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
                />
              </div>

              <div className="sm:col-span-3">
                <button
                  type="button"
                  onClick={handleAgregarCompetencia}
                  disabled={!codigoCompetenciaSel}
                  className="w-full rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-800 disabled:opacity-50 transition-colors"
                >
                  + Agregar
                </button>
              </div>
            </div>

            {competenciasAsignadas.length > 0 && (
              <div className="mt-4 overflow-x-auto rounded-lg border border-slate-200 bg-white">
                <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                  <thead className="bg-slate-100 text-xs font-semibold uppercase text-slate-600">
                    <tr>
                      <th className="px-3 py-2">Código</th>
                      <th className="px-3 py-2">Competencia</th>
                      <th className="px-3 py-2 w-40">Puntaje mínimo</th>
                      <th className="px-3 py-2 text-right">Acción</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {competenciasAsignadas.map((comp) => (
                      <tr key={comp.codigoCompetencia}>
                        <td className="px-3 py-2 font-mono text-slate-700">
                          {comp.codigoCompetencia}
                        </td>
                        <td className="px-3 py-2 font-medium text-slate-900">
                          {comp.nombreCompetencia}
                        </td>
                        <td className="px-3 py-2">
                          <input
                            type="number"
                            min={0}
                            max={10}
                            step={0.5}
                            value={comp.puntajeMinimo}
                            onChange={(e) =>
                              handleActualizarPuntaje(
                                comp.codigoCompetencia,
                                e.target.value
                              )
                            }
                            className="w-24 rounded-md border border-slate-300 px-2 py-1 text-sm text-slate-900 focus:border-sky-500 focus:outline-none"
                          />
                        </td>
                        <td className="px-3 py-2 text-right">
                          <button
                            type="button"
                            onClick={() =>
                              handleQuitarCompetencia(comp.codigoCompetencia)
                            }
                            className="rounded-md px-2.5 py-1 text-xs font-semibold text-red-700 hover:bg-red-50 transition-colors"
                          >
                            Quitar
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <div className="flex flex-wrap items-center justify-end gap-3 pt-1">
            <button
              type="button"
              onClick={handleLimpiarFormulario}
              disabled={guardando}
              className="rounded-lg border border-slate-300 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-100 transition-colors"
            >
              Limpiar
            </button>
            <button
              type="submit"
              disabled={guardando}
              className="rounded-lg bg-sky-600 px-6 py-2.5 text-sm font-semibold text-white hover:bg-sky-700 disabled:opacity-60 transition-colors"
            >
              {guardando ? "Guardando puesto..." : "Guardar Puesto"}
            </button>
          </div>
        </form>
      </section>

      <section className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-lg font-bold text-slate-900">
              Puestos Registrados
            </h2>
            <p className="text-sm text-slate-600">
              Busque puestos activos por código, nombre o empresa.
            </p>
          </div>
          <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-700">
            {puestos.length} registro(s)
          </span>
        </div>

        <form
          onSubmit={handleBuscar}
          className="mt-4 grid gap-3 sm:grid-cols-4 sm:items-end"
        >
          <div>
            <label
              htmlFor="filtroCodigo"
              className="block text-xs font-semibold uppercase text-slate-600"
            >
              Código
            </label>
            <input
              id="filtroCodigo"
              type="text"
              value={filtroCodigo}
              onChange={(e) => setFiltroCodigo(e.target.value)}
              placeholder="Ej: 101"
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
            />
          </div>

          <div>
            <label
              htmlFor="filtroNombrePuesto"
              className="block text-xs font-semibold uppercase text-slate-600"
            >
              Nombre
            </label>
            <input
              id="filtroNombrePuesto"
              type="text"
              value={filtroNombre}
              onChange={(e) => setFiltroNombre(e.target.value.toUpperCase())}
              placeholder="Ej: DESARROLLADOR"
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
            />
          </div>

          <div>
            <label
              htmlFor="filtroEmpresa"
              className="block text-xs font-semibold uppercase text-slate-600"
            >
              Empresa
            </label>
            <input
              id="filtroEmpresa"
              type="text"
              value={filtroEmpresa}
              onChange={(e) => setFiltroEmpresa(e.target.value.toUpperCase())}
              placeholder="Ej: ACME"
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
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
                <th className="px-4 py-3">Código</th>
                <th className="px-4 py-3">Puesto y Empresa</th>
                <th className="px-4 py-3">Descripción</th>
                <th className="px-4 py-3">Competencias (Puntaje mín.)</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 bg-white">
              {cargandoListado ? (
                <tr>
                  <td
                    colSpan={4}
                    className="px-4 py-8 text-center text-slate-500"
                  >
                    Cargando puestos...
                  </td>
                </tr>
              ) : puestos.length === 0 ? (
                <tr>
                  <td
                    colSpan={4}
                    className="px-4 py-8 text-center text-slate-500"
                  >
                    No se encontraron puestos para los filtros ingresados.
                  </td>
                </tr>
              ) : (
                puestos.map((p) => (
                  <tr key={p.codigo} className="align-top hover:bg-slate-50">
                    <td className="px-4 py-3 font-mono font-semibold text-slate-900">
                      {p.codigo}
                    </td>
                    <td className="px-4 py-3">
                      <p className="font-semibold text-slate-900">{p.nombre}</p>
                      <p className="text-xs text-slate-500">
                        {p.nombreEmpresa}
                      </p>
                    </td>
                    <td className="px-4 py-3 max-w-xs text-slate-600">
                      {p.descripcion}
                    </td>
                    <td className="px-4 py-3">
                      {p.competencias && p.competencias.length > 0 ? (
                        <div className="flex flex-wrap gap-1.5">
                          {p.competencias.map((comp) => (
                            <span
                              key={`${p.codigo}-${comp.codigoCompetencia}`}
                              className="inline-flex items-center gap-1 rounded-full border border-sky-200 bg-sky-50 px-2.5 py-0.5 text-xs font-medium text-sky-900"
                            >
                              <span>{comp.nombreCompetencia}</span>
                              <span className="font-mono font-bold text-sky-700">
                                ({comp.puntajeMinimo})
                              </span>
                            </span>
                          ))}
                        </div>
                      ) : (
                        <span className="text-xs text-slate-400">
                          Sin competencias
                        </span>
                      )}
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