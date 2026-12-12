"use client";

import { useEffect, useState } from "react";
import {
    bajaPreguntaApi,
    buscarPreguntasApi,
    CompetenciaItem,
    crearPreguntaApi,
    FactorItem,
    getCompetenciasPreguntas,
    getFactoresDeCompetencia,
    getOpcionesRespuestaPreguntas,
    modificarPreguntaApi,
    OpcionPonderada,
    OpcionRespuestaItem,
    PreguntaDTO,
} from "@/lib/preguntas-api";

type Modo = "LISTADO" | "ALTA" | "MODIFICACION";

export default function GestionPreguntasPage() {
    const [modo, setModo] = useState<Modo>("LISTADO");
    const [cargando, setCargando] = useState(false);
    const [errorMsg, setErrorMsg] = useState<string | null>(null);
    const [infoMsg, setInfoMsg] = useState<string | null>(null);

    // Catálogos y filtros CU20
    const [competencias, setCompetencias] = useState<CompetenciaItem[]>([]);
    const [factoresFiltro, setFactoresFiltro] = useState<FactorItem[]>([]);
    const [opcionesCatalogo, setOpcionesCatalogo] = useState<
        OpcionRespuestaItem[]
    >([]);
    const [filtroComp, setFiltroComp] = useState<number | "">("");
    const [filtroFact, setFiltroFact] = useState<number | "">("");
    const [filtroNombre, setFiltroNombre] = useState("");
    const [preguntas, setPreguntas] = useState<PreguntaDTO[]>([]);
    const [seleccionada, setSeleccionada] = useState<PreguntaDTO | null>(null);
    const [yaBusco, setYaBusco] = useState(false);

    // Formulario CU21 / CU22
    const [editId, setEditId] = useState<number | null>(null);
    const [formComp, setFormComp] = useState<number | "">("");
    const [formFactores, setFormFactores] = useState<FactorItem[]>([]);
    const [formFactor, setFormFactor] = useState<number | "">("");
    const [formNombre, setFormNombre] = useState("");
    const [formPregunta, setFormPregunta] = useState("");
    const [formDescripcion, setFormDescripcion] = useState("");
    const [formOpcionId, setFormOpcionId] = useState<number | "">("");
    const [formOpciones, setFormOpciones] = useState<OpcionPonderada[]>([]);
    const [soloLecturaCompNombre, setSoloLecturaCompNombre] = useState("");
    const [soloLecturaFactNombre, setSoloLecturaFactNombre] = useState("");

    // Modales CU21 (cargar otra) y CU23 (confirmar baja)
    const [modalCargarOtra, setModalCargarOtra] = useState<string | null>(null);
    const [modalEliminar, setModalEliminar] = useState<PreguntaDTO | null>(null);

    useEffect(() => {
        (async () => {
            try {
                const [comps, opcs] = await Promise.all([
                    getCompetenciasPreguntas(),
                    getOpcionesRespuestaPreguntas(),
                ]);
                setCompetencias(comps);
                setOpcionesCatalogo(opcs);
            } catch (e) {
                setErrorMsg(
                    e instanceof Error ? e.message : "Error al cargar catálogos"
                );
            }
        })();
    }, []);

    async function cambiarCompetenciaFiltro(val: string) {
        const cod = val ? Number(val) : "";
        setFiltroComp(cod);
        setFiltroFact("");
        if (cod === "") {
            setFactoresFiltro([]);
            return;
        }
        const facts = await getFactoresDeCompetencia(cod);
        setFactoresFiltro(facts);
    }

    async function manejarBuscar(e?: React.FormEvent) {
        e?.preventDefault();
        setErrorMsg(null);
        setInfoMsg(null);
        if (filtroComp === "" && filtroFact === "" && !filtroNombre.trim()) {
            setErrorMsg("Debe ingresar al menos un criterio de búsqueda");
            return;
        }
        try {
            setCargando(true);
            const lista = await buscarPreguntasApi({
                codigoCompetencia: filtroComp === "" ? undefined : filtroComp,
                codigoFactor: filtroFact === "" ? undefined : filtroFact,
                nombre: filtroNombre.trim() || undefined,
            });
            setPreguntas(lista);
            setSeleccionada(null);
            setYaBusco(true);
        } catch (err) {
            setErrorMsg(err instanceof Error ? err.message : "Error al buscar");
        } finally {
            setCargando(false);
        }
    }

    function abrirAlta() {
        setErrorMsg(null);
        setInfoMsg(null);
        setEditId(null);
        setFormComp("");
        setFormFactores([]);
        setFormFactor("");
        setFormNombre("");
        setFormPregunta("");
        setFormDescripcion("");
        setFormOpcionId("");
        setFormOpciones([]);
        setModo("ALTA");
    }

    function abrirModificacion(p: PreguntaDTO) {
        setErrorMsg(null);
        setInfoMsg(null);
        setEditId(p.idPregunta);
        setSoloLecturaCompNombre(p.nombreCompetencia);
        setSoloLecturaFactNombre(p.nombreFactor);
        setFormFactor(p.codigoFactor);
        setFormNombre(p.nombre);
        setFormPregunta(p.pregunta);
        setFormDescripcion(p.descripcion ?? "");
        setFormOpcionId(p.idOpcionDeRespuesta);
        setFormOpciones(p.opciones);
        setModo("MODIFICACION");
    }

    async function cambiarCompetenciaForm(val: string) {
        const cod = val ? Number(val) : "";
        setFormComp(cod);
        setFormFactor("");
        if (cod === "") {
            setFormFactores([]);
            return;
        }
        setFormFactores(await getFactoresDeCompetencia(cod));
    }

    function cambiarOpcionRespuestaForm(val: string) {
        const id = val ? Number(val) : "";
        setFormOpcionId(id);
        const encontrada = opcionesCatalogo.find((o) => o.idOpcionRespuesta === id);
        if (!encontrada) {
            setFormOpciones([]);
            return;
        }
        setFormOpciones(
            encontrada.items.map((it) => ({
                idItemOpcion: it.idItemOpcion,
                ordenVisualizacion: it.ordenVisualizacion,
                descripcion: it.descripcion,
                ponderacion: 0,
            }))
        );
    }

    function obtenerIdUsuario(): number | null {
        try {
            const raw = window.localStorage.getItem("capitalhumano_usuario");
            return raw ? JSON.parse(raw)?.idUsuario ?? null : null;
        } catch {
            return null;
        }
    }

    async function guardarFormulario(e: React.FormEvent) {
        e.preventDefault();
        setErrorMsg(null);
        setInfoMsg(null);

        if (
            (modo === "ALTA" && formFactor === "") ||
            !formNombre.trim() ||
            !formPregunta.trim() ||
            formOpcionId === ""
        ) {
            setErrorMsg("Este campo es obligatorio");
            return;
        }
        const suma = formOpciones.reduce(
            (acc, o) => acc + (Number.isFinite(o.ponderacion) ? o.ponderacion : -999),
            0
        );
        const hayNegativo = formOpciones.some(
            (o) => !Number.isFinite(o.ponderacion) || o.ponderacion < 0
        );
        if (hayNegativo || Math.abs(suma - 10) >= 0.001) {
            setErrorMsg(
                "Las ponderaciones deben ser positivas o cero y su suma debe ser igual a 10"
            );
            return;
        }

        try {
            setCargando(true);
            if (modo === "ALTA") {
                const resp = await crearPreguntaApi({
                    codigoFactor: Number(formFactor),
                    nombre: formNombre.trim().toUpperCase(),
                    pregunta: formPregunta.trim().toUpperCase(),
                    descripcion: formDescripcion.trim().toUpperCase() || undefined,
                    idOpcionDeRespuesta: Number(formOpcionId),
                    opciones: formOpciones,
                    idUsuario: obtenerIdUsuario(),
                });
                if (resp.resultado !== "OK") {
                    setErrorMsg(resp.mensaje);
                    return;
                }
                setModalCargarOtra(resp.mensaje);
            } else if (editId != null) {
                const resp = await modificarPreguntaApi(editId, {
                    nombre: formNombre.trim().toUpperCase(),
                    pregunta: formPregunta.trim().toUpperCase(),
                    descripcion: formDescripcion.trim().toUpperCase() || undefined,
                    idOpcionDeRespuesta: Number(formOpcionId),
                    opciones: formOpciones,
                    idUsuario: obtenerIdUsuario(),
                });
                if (resp.resultado !== "OK") {
                    setErrorMsg(resp.mensaje);
                    return;
                }
                setModo("LISTADO");
                setInfoMsg(resp.mensaje);
                if (yaBusco) await manejarBuscar();
            }
        } catch (err) {
            setErrorMsg(err instanceof Error ? err.message : "Error al guardar");
        } finally {
            setCargando(false);
        }
    }

    async function confirmarBaja() {
        if (!modalEliminar) return;
        try {
            setCargando(true);
            const res = await bajaPreguntaApi(
                modalEliminar.idPregunta,
                obtenerIdUsuario()
            );
            setModalEliminar(null);
            setSeleccionada(null);
            setInfoMsg(res.mensaje);
            if (yaBusco) await manejarBuscar();
        } catch (err) {
            setErrorMsg(err instanceof Error ? err.message : "Error al eliminar");
        } finally {
            setCargando(false);
        }
    }

    const sumaActual = formOpciones.reduce(
        (acc, o) => acc + (Number.isFinite(o.ponderacion) ? o.ponderacion : 0),
        0
    );

    return (
        <div className="mx-auto max-w-6xl px-6 py-8 space-y-5">
            <div>
        <span className="text-xs font-bold uppercase tracking-wider text-purple-700">
          CU 20 – CU 23 · Gestión de Preguntas
        </span>
                <h1 className="text-2xl font-bold text-slate-900">
                    {modo === "LISTADO"
                        ? "Gestionar Preguntas"
                        : modo === "ALTA"
                            ? "Alta de Pregunta (CU 21)"
                            : "Modificar Pregunta (CU 22)"}
                </h1>
            </div>

            {errorMsg && (
                <div className="rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-sm font-medium text-red-800">
                    {errorMsg}
                </div>
            )}
            {infoMsg && (
                <div className="rounded-xl border border-emerald-300 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-800">
                    {infoMsg}
                </div>
            )}

            {modo === "LISTADO" ? (
                <>
                    <form
                        onSubmit={manejarBuscar}
                        className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm grid gap-4 sm:grid-cols-4"
                    >
                        <div>
                            <label className="block text-xs font-semibold text-slate-600">
                                Competencia
                            </label>
                            <select
                                value={filtroComp}
                                onChange={(e) => void cambiarCompetenciaFiltro(e.target.value)}
                                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                            >
                                <option value="">-- TODAS --</option>
                                {competencias.map((c) => (
                                    <option key={c.codigo} value={c.codigo}>
                                        {c.nombre}
                                    </option>
                                ))}
                            </select>
                        </div>
                        <div>
                            <label className="block text-xs font-semibold text-slate-600">
                                Factor
                            </label>
                            <select
                                value={filtroFact}
                                disabled={filtroComp === ""}
                                onChange={(e) =>
                                    setFiltroFact(e.target.value ? Number(e.target.value) : "")
                                }
                                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm disabled:bg-slate-100"
                            >
                                <option value="">-- TODOS --</option>
                                {factoresFiltro.map((f) => (
                                    <option key={f.codigo} value={f.codigo}>
                                        {f.nombre}
                                    </option>
                                ))}
                            </select>
                        </div>
                        <div>
                            <label className="block text-xs font-semibold text-slate-600">
                                Nombre de Pregunta
                            </label>
                            <input
                                type="text"
                                maxLength={100}
                                value={filtroNombre}
                                onChange={(e) => setFiltroNombre(e.target.value.toUpperCase())}
                                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase"
                            />
                        </div>
                        <div className="flex items-end">
                            <button
                                type="submit"
                                disabled={cargando}
                                className="w-full rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-800"
                            >
                                {cargando ? "Buscando..." : "Buscar"}
                            </button>
                        </div>
                    </form>

                    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm space-y-4">
                        <div className="flex flex-wrap justify-between gap-2">
                            <h2 className="text-sm font-bold text-slate-800">
                                Preguntas ({preguntas.length})
                            </h2>
                            <div className="flex gap-2">
                                <button
                                    type="button"
                                    onClick={abrirAlta}
                                    className="rounded-lg bg-purple-600 px-4 py-2 text-xs font-semibold text-white hover:bg-purple-700"
                                >
                                    + Nueva Pregunta
                                </button>
                                <button
                                    type="button"
                                    disabled={!seleccionada}
                                    onClick={() => seleccionada && abrirModificacion(seleccionada)}
                                    className="rounded-lg border border-slate-300 px-4 py-2 text-xs font-semibold text-slate-700 disabled:opacity-40"
                                >
                                    Modificar
                                </button>
                                <button
                                    type="button"
                                    disabled={!seleccionada}
                                    onClick={() => seleccionada && setModalEliminar(seleccionada)}
                                    className="rounded-lg border border-red-300 bg-red-50 px-4 py-2 text-xs font-semibold text-red-700 disabled:opacity-40"
                                >
                                    Eliminar
                                </button>
                            </div>
                        </div>

                        <div className="overflow-auto rounded-lg border border-slate-200">
                            <table className="w-full text-left text-xs">
                                <thead className="bg-slate-100 text-slate-700">
                                <tr>
                                    <th className="p-3">Competencia</th>
                                    <th className="p-3">Factor</th>
                                    <th className="p-3">Nombre</th>
                                    <th className="p-3">Enunciado</th>
                                </tr>
                                </thead>
                                <tbody className="divide-y divide-slate-100">
                                {preguntas.length === 0 ? (
                                    <tr>
                                        <td colSpan={4} className="p-5 text-center text-slate-500">
                                            {yaBusco
                                                ? "No se encontraron preguntas con esos criterios."
                                                : "Ingrese al menos un criterio de búsqueda y presione Buscar."}
                                        </td>
                                    </tr>
                                ) : (
                                    preguntas.map((p) => (
                                        <tr
                                            key={p.idPregunta}
                                            onClick={() => setSeleccionada(p)}
                                            className={`cursor-pointer ${
                                                seleccionada?.idPregunta === p.idPregunta
                                                    ? "bg-purple-50 font-semibold"
                                                    : "hover:bg-slate-50"
                                            }`}
                                        >
                                            <td className="p-3">{p.nombreCompetencia}</td>
                                            <td className="p-3">{p.nombreFactor}</td>
                                            <td className="p-3">{p.nombre}</td>
                                            <td className="p-3">{p.pregunta}</td>
                                        </tr>
                                    ))
                                )}
                                </tbody>
                            </table>
                        </div>
                    </div>
                </>
            ) : (
                <form
                    onSubmit={guardarFormulario}
                    className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm space-y-4"
                >
                    <div className="grid gap-4 sm:grid-cols-2">
                        <div>
                            <label className="block text-xs font-semibold text-slate-700">
                                Competencia *
                            </label>
                            {modo === "MODIFICACION" ? (
                                <input
                                    readOnly
                                    value={soloLecturaCompNombre}
                                    className="mt-1 w-full rounded-lg border border-slate-200 bg-slate-100 px-3 py-2 text-sm"
                                />
                            ) : (
                                <select
                                    value={formComp}
                                    onChange={(e) => void cambiarCompetenciaForm(e.target.value)}
                                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                                >
                                    <option value="">-- SELECCIONE --</option>
                                    {competencias.map((c) => (
                                        <option key={c.codigo} value={c.codigo}>
                                            {c.nombre}
                                        </option>
                                    ))}
                                </select>
                            )}
                        </div>
                        <div>
                            <label className="block text-xs font-semibold text-slate-700">
                                Factor *
                            </label>
                            {modo === "MODIFICACION" ? (
                                <input
                                    readOnly
                                    value={soloLecturaFactNombre}
                                    className="mt-1 w-full rounded-lg border border-slate-200 bg-slate-100 px-3 py-2 text-sm"
                                />
                            ) : (
                                <select
                                    value={formFactor}
                                    disabled={formComp === ""}
                                    onChange={(e) =>
                                        setFormFactor(e.target.value ? Number(e.target.value) : "")
                                    }
                                    className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm disabled:bg-slate-100"
                                >
                                    <option value="">-- SELECCIONE --</option>
                                    {formFactores.map((f) => (
                                        <option key={f.codigo} value={f.codigo}>
                                            {f.nombre}
                                        </option>
                                    ))}
                                </select>
                            )}
                        </div>
                    </div>

                    <div className="grid gap-4 sm:grid-cols-2">
                        <div>
                            <label className="block text-xs font-semibold text-slate-700">
                                Nombre de Pregunta (máx. 100) *
                            </label>
                            <input
                                type="text"
                                maxLength={100}
                                value={formNombre}
                                onChange={(e) => setFormNombre(e.target.value.toUpperCase())}
                                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase"
                            />
                        </div>
                        <div>
                            <label className="block text-xs font-semibold text-slate-700">
                                Opción de Respuesta *
                            </label>
                            <select
                                value={formOpcionId}
                                onChange={(e) => cambiarOpcionRespuestaForm(e.target.value)}
                                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                            >
                                <option value="">-- SELECCIONE --</option>
                                {opcionesCatalogo.map((o) => (
                                    <option key={o.idOpcionRespuesta} value={o.idOpcionRespuesta}>
                                        {o.nombre}
                                    </option>
                                ))}
                            </select>
                        </div>
                    </div>

                    <div>
                        <label className="block text-xs font-semibold text-slate-700">
                            Pregunta / Enunciado (máx. 500) *
                        </label>
                        <textarea
                            rows={2}
                            maxLength={500}
                            value={formPregunta}
                            onChange={(e) => setFormPregunta(e.target.value.toUpperCase())}
                            className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase"
                        />
                    </div>

                    <div>
                        <label className="block text-xs font-semibold text-slate-700">
                            Descripción (opcional, máx. 500)
                        </label>
                        <textarea
                            rows={2}
                            maxLength={500}
                            value={formDescripcion}
                            onChange={(e) => setFormDescripcion(e.target.value.toUpperCase())}
                            className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase"
                        />
                    </div>

                    {formOpciones.length > 0 && (
                        <div className="space-y-2">
                            <div className="flex justify-between text-xs font-semibold">
                                <span>Ponderaciones de Ítems (deben sumar 10)</span>
                                <span
                                    className={
                                        Math.abs(sumaActual - 10) < 0.001
                                            ? "text-emerald-700"
                                            : "text-red-700"
                                    }
                                >
                  Suma actual: {sumaActual.toFixed(2)} / 10.00
                </span>
                            </div>
                            <table className="w-full rounded-lg border border-slate-200 text-xs">
                                <thead className="bg-slate-100">
                                <tr>
                                    <th className="p-2.5">Orden</th>
                                    <th className="p-2.5">Ítem</th>
                                    <th className="p-2.5">Ponderación (≥ 0)</th>
                                </tr>
                                </thead>
                                <tbody className="divide-y divide-slate-100">
                                {formOpciones.map((op, i) => (
                                    <tr key={op.idItemOpcion}>
                                        <td className="p-2.5">{op.ordenVisualizacion}</td>
                                        <td className="p-2.5">{op.descripcion}</td>
                                        <td className="p-2.5">
                                            <input
                                                type="number"
                                                step="0.1"
                                                min={0}
                                                max={10}
                                                value={op.ponderacion}
                                                onChange={(e) => {
                                                    const val = parseFloat(e.target.value);
                                                    setFormOpciones((prev) =>
                                                        prev.map((item, idx) =>
                                                            idx === i
                                                                ? { ...item, ponderacion: Number.isNaN(val) ? 0 : val }
                                                                : item
                                                        )
                                                    );
                                                }}
                                                className="w-28 rounded border border-slate-300 px-2 py-1"
                                            />
                                        </td>
                                    </tr>
                                ))}
                                </tbody>
                            </table>
                        </div>
                    )}

                    <div className="flex flex-wrap justify-between gap-3 pt-2">
                        <div className="flex gap-2">
                            <button
                                type="button"
                                onClick={() => setModo("LISTADO")}
                                className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold text-slate-700"
                            >
                                Cancelar
                            </button>
                            {modo === "ALTA" && (
                                <button
                                    type="button"
                                    onClick={() =>
                                        setInfoMsg(
                                            "La generación de preguntas con IA todavía no está disponible."
                                        )
                                    }
                                    className="rounded-lg border border-purple-300 bg-purple-50 px-4 py-2 text-sm font-semibold text-purple-800"
                                >
                                    Generar con IA
                                </button>
                            )}
                        </div>
                        <button
                            type="submit"
                            disabled={cargando}
                            className="rounded-lg bg-purple-600 px-6 py-2 text-sm font-semibold text-white hover:bg-purple-700"
                        >
                            {cargando ? "Guardando..." : "Aceptar"}
                        </button>
                    </div>
                </form>
            )}

            {modalCargarOtra && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4">
                    <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl space-y-4">
                        <h3 className="text-base font-bold text-emerald-700">
                            Pregunta Creada
                        </h3>
                        <p className="text-sm text-slate-700">{modalCargarOtra}</p>
                        <div className="flex justify-end gap-3">
                            <button
                                type="button"
                                onClick={async () => {
                                    setModalCargarOtra(null);
                                    setModo("LISTADO");
                                    if (yaBusco) await manejarBuscar();
                                }}
                                className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold"
                            >
                                No
                            </button>
                            <button
                                type="button"
                                onClick={() => {
                                    setModalCargarOtra(null);
                                    abrirAlta();
                                }}
                                className="rounded-lg bg-purple-600 px-4 py-2 text-sm font-semibold text-white"
                            >
                                Sí, cargar otra
                            </button>
                        </div>
                    </div>
                </div>
            )}

            {modalEliminar && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4">
                    <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl space-y-4">
                        <h3 className="text-base font-bold text-red-700">
                            Confirmar Baja de Pregunta
                        </h3>
                        <p className="text-sm text-slate-700">
                            Los datos de la pregunta {modalEliminar.nombre} serán eliminados
                            del sistema
                        </p>
                        <div className="flex justify-end gap-3">
                            <button
                                type="button"
                                onClick={() => setModalEliminar(null)}
                                className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-semibold"
                            >
                                Cancelar
                            </button>
                            <button
                                type="button"
                                onClick={() => void confirmarBaja()}
                                className="rounded-lg bg-red-600 px-4 py-2 text-sm font-semibold text-white"
                            >
                                Eliminar
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
}