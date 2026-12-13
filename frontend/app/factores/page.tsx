"use client";

import Link from "next/link";
import { FormEvent, useCallback, useEffect, useState } from "react";
import { AlertaErrorApi } from "@/components/AlertaErrorApi";
import {
    EVENTO_SESION,
    SesionUsuario,
    obtenerSesion,
} from "@/lib/acceso-api";
import {
    listarCompetencias,
    listarFactores,
    registrarFactor,
} from "@/lib/api-catalogos";
import { CompetenciaDTO, FactorDTO } from "@/lib/tipos-catalogos";

export default function PaginaFactores() {
    const [sesion, setSesion] = useState<SesionUsuario | null>(null);
    const [competencias, setCompetencias] = useState<CompetenciaDTO[]>([]);
    const [cargandoCompetencias, setCargandoCompetencias] = useState(true);
    const [errorCompetencias, setErrorCompetencias] = useState<unknown>(null);

    const [factores, setFactores] = useState<FactorDTO[]>([]);
    const [filtroNombre, setFiltroNombre] = useState("");
    const [filtroCompetencia, setFiltroCompetencia] = useState("");
    const [cargandoFactores, setCargandoFactores] = useState(true);
    const [errorFactores, setErrorFactores] = useState<unknown>(null);

    const [codigoCompetencia, setCodigoCompetencia] = useState("");
    const [codigo, setCodigo] = useState("");
    const [nombre, setNombre] = useState("");
    const [nroOrden, setNroOrden] = useState("1");
    const [descripcion, setDescripcion] = useState("");

    const [guardando, setGuardando] = useState(false);
    const [errorFormulario, setErrorFormulario] = useState<unknown>(null);
    const [factorCreado, setFactorCreado] = useState<FactorDTO | null>(null);
    const [preguntarOtro, setPreguntarOtro] = useState(false);

    const cargarFactores = useCallback(
        async (nombreFiltro?: string, codigoCompFiltro?: string) => {
            setCargandoFactores(true);
            setErrorFactores(null);
            try {
                const codigoParsed =
                    codigoCompFiltro && codigoCompFiltro.trim()
                        ? Number(codigoCompFiltro)
                        : null;
                const datos = await listarFactores({
                    nombre: nombreFiltro,
                    codigoCompetencia:
                        codigoParsed !== null && !Number.isNaN(codigoParsed)
                            ? codigoParsed
                            : null,
                });
                setFactores(datos);
            } catch (err) {
                setErrorFactores(err);
            } finally {
                setCargandoFactores(false);
            }
        },
        []
    );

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

    useEffect(() => {
        if (sesion?.rol === "CANDIDATO") return;
        let cancelado = false;

        listarCompetencias()
            .then((lista) => {
                if (cancelado) return;
                setErrorCompetencias(null);
                setCompetencias(lista);
            })
            .catch((err) => {
                if (cancelado) return;
                setErrorCompetencias(err);
            })
            .finally(() => {
                if (!cancelado) {
                    setCargandoCompetencias(false);
                }
            });

        listarFactores()
            .then((datos) => {
                if (cancelado) return;
                setErrorFactores(null);
                setFactores(datos);
            })
            .catch((err) => {
                if (cancelado) return;
                setErrorFactores(err);
            })
            .finally(() => {
                if (!cancelado) {
                    setCargandoFactores(false);
                }
            });

        return () => {
            cancelado = true;
        };
    }, [sesion?.rol]);

    function limpiarFormulario() {
        setCodigo("");
        setNombre("");
        setNroOrden("1");
        setDescripcion("");
        setErrorFormulario(null);
    }

    async function manejarBuscar(evento: FormEvent<HTMLFormElement>) {
        evento.preventDefault();
        await cargarFactores(filtroNombre, filtroCompetencia);
    }

    async function manejarLimpiarFiltros() {
        setFiltroNombre("");
        setFiltroCompetencia("");
        await cargarFactores("", "");
    }

    async function manejarAlta(evento: FormEvent<HTMLFormElement>) {
        evento.preventDefault();
        setErrorFormulario(null);
        setFactorCreado(null);

        const compNum = Number(codigoCompetencia);
        const codNum = Number(codigo);
        const ordenNum = Number(nroOrden);

        if (!codigoCompetencia || Number.isNaN(compNum) || compNum <= 0) {
            setErrorFormulario(new Error("Seleccioná una competencia válida."));
            return;
        }
        if (!codigo.trim() || Number.isNaN(codNum) || codNum <= 0) {
            setErrorFormulario(
                new Error("Ingresá un código numérico válido mayor a cero.")
            );
            return;
        }
        if (!nroOrden.trim() || Number.isNaN(ordenNum) || ordenNum < 1) {
            setErrorFormulario(
                new Error("Ingresá un número de orden mayor o igual a 1.")
            );
            return;
        }

        setGuardando(true);
        try {
            const creado = await registrarFactor({
                codigoCompetencia: compNum,
                codigo: codNum,
                nombre: nombre.trim().toUpperCase(),
                descripcion: descripcion.trim().toUpperCase(),
                nroOrden: ordenNum,
                idUsuario: sesion?.idUsuario ?? null,
            });
            setFactorCreado(creado);
            setPreguntarOtro(true);
            await cargarFactores(filtroNombre, filtroCompetencia);
        } catch (err) {
            setErrorFormulario(err);
        } finally {
            setGuardando(false);
        }
    }

    function responderCargarOtro() {
        setPreguntarOtro(false);
        setFactorCreado(null);
        limpiarFormulario();
    }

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
                        factores está habilitada únicamente para Consultores.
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
        <div className="mx-auto w-full max-w-6xl space-y-6 px-6 py-8">
            <header className="flex flex-col gap-2 border-b border-slate-200 pb-4 sm:flex-row sm:items-center sm:justify-between">
                <div>
                    <span className="inline-block rounded-full bg-sky-100 px-3 py-1 text-xs font-semibold uppercase tracking-wide text-sky-800">
                        CU 16–17 · Consultor
                    </span>
                    <h1 className="mt-2 text-2xl font-bold text-slate-900">
                        Catálogo de Factores
                    </h1>
                    <p className="mt-1 text-sm text-slate-600">
                        Consulta, filtrado y registro de factores asociados a competencias
                        (CU17).
                    </p>
                </div>
                <Link
                    href="/"
                    className="text-sm font-semibold text-sky-700 transition hover:text-sky-800"
                >
                    ← Volver al inicio
                </Link>
            </header>

            <AlertaErrorApi error={errorCompetencias} />

            <section className="rounded-xl border border-slate-300 bg-white p-5 text-slate-900 shadow-sm">
                <h2 className="text-lg font-semibold text-slate-900">Nuevo factor</h2>

                <form onSubmit={manejarAlta} className="mt-4 space-y-4">
                    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                        <div className="sm:col-span-2">
                            <label
                                htmlFor="competencia-factor"
                                className="block text-sm font-medium text-slate-700"
                            >
                                Competencia
                            </label>
                            <select
                                id="competencia-factor"
                                required
                                disabled={cargandoCompetencias || competencias.length === 0}
                                value={codigoCompetencia}
                                onChange={(e) => setCodigoCompetencia(e.target.value)}
                                className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 disabled:bg-slate-100"
                            >
                                <option value="">
                                    {cargandoCompetencias
                                        ? "Cargando competencias..."
                                        : competencias.length === 0
                                            ? "No hay competencias activas"
                                            : "Seleccioná una competencia"}
                                </option>
                                {competencias.map((comp) => (
                                    <option key={comp.idCompetencia} value={comp.codigo}>
                                        [{comp.codigo}] {comp.nombre} ({comp.tipo})
                                    </option>
                                ))}
                            </select>
                        </div>

                        <div>
                            <label
                                htmlFor="codigo-factor"
                                className="block text-sm font-medium text-slate-700"
                            >
                                Código
                            </label>
                            <input
                                id="codigo-factor"
                                type="number"
                                min={1}
                                required
                                value={codigo}
                                onChange={(e) => setCodigo(e.target.value)}
                                placeholder="Ej. 201"
                                className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400"
                            />
                        </div>

                        <div>
                            <label
                                htmlFor="orden-factor"
                                className="block text-sm font-medium text-slate-700"
                            >
                                Nro. de orden
                            </label>
                            <input
                                id="orden-factor"
                                type="number"
                                min={1}
                                required
                                value={nroOrden}
                                onChange={(e) => setNroOrden(e.target.value)}
                                placeholder="Ej. 1"
                                className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400"
                            />
                        </div>
                    </div>

                    <div>
                        <label
                            htmlFor="nombre-factor"
                            className="block text-sm font-medium text-slate-700"
                        >
                            Nombre
                        </label>
                        <input
                            id="nombre-factor"
                            type="text"
                            maxLength={100}
                            required
                            value={nombre}
                            onChange={(e) => setNombre(e.target.value.toUpperCase())}
                            placeholder="NOMBRE DEL FACTOR"
                            className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm uppercase text-slate-900 placeholder:text-slate-400"
                        />
                    </div>

                    <div>
                        <label
                            htmlFor="descripcion-factor"
                            className="block text-sm font-medium text-slate-700"
                        >
                            Descripción
                        </label>
                        <textarea
                            id="descripcion-factor"
                            rows={3}
                            maxLength={500}
                            required
                            value={descripcion}
                            onChange={(e) => setDescripcion(e.target.value.toUpperCase())}
                            placeholder="DESCRIPCIÓN DEL FACTOR"
                            className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm uppercase text-slate-900 placeholder:text-slate-400"
                        />
                    </div>

                    <AlertaErrorApi error={errorFormulario} />

                    {factorCreado && (
                        <div className="rounded-lg border border-emerald-300 bg-emerald-50 p-4 text-sm text-emerald-900">
                            <p className="font-semibold">
                                Factor registrado correctamente: {factorCreado.nombre} (Código{" "}
                                {factorCreado.codigo}, Orden {factorCreado.nroOrden}).
                            </p>
                            {preguntarOtro && (
                                <div className="mt-3 flex flex-wrap items-center gap-3">
                                    <span>¿Desea cargar otro factor?</span>
                                    <button
                                        type="button"
                                        onClick={responderCargarOtro}
                                        className="rounded-md bg-emerald-700 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-800"
                                    >
                                        Sí, cargar otro
                                    </button>
                                    <button
                                        type="button"
                                        onClick={responderCargarOtro}
                                        className="rounded-md border border-emerald-700 px-3 py-1.5 text-xs font-semibold text-emerald-800 hover:bg-emerald-100"
                                    >
                                        No, continuar
                                    </button>
                                </div>
                            )}
                        </div>
                    )}

                    <div className="flex items-center gap-3">
                        <button
                            type="submit"
                            disabled={guardando || competencias.length === 0}
                            className="rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-800 disabled:opacity-50"
                        >
                            {guardando ? "Guardando..." : "Guardar factor"}
                        </button>
                        <button
                            type="button"
                            onClick={limpiarFormulario}
                            disabled={guardando}
                            className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                        >
                            Limpiar
                        </button>
                    </div>
                </form>
            </section>

            <section className="rounded-xl border border-slate-300 bg-white p-5 text-slate-900 shadow-sm">
                <div className="flex flex-col gap-3 lg:flex-row lg:items-end lg:justify-between">
                    <div>
                        <h2 className="text-lg font-semibold text-slate-900">
                            Factores registrados
                        </h2>
                        <p className="text-xs text-slate-600">
                            Filtrá por competencia, nombre o dejá ambos vacíos para ver
                            todos.
                        </p>
                    </div>

                    <form onSubmit={manejarBuscar} className="flex flex-wrap gap-2">
                        <select
                            aria-label="Filtrar por competencia"
                            value={filtroCompetencia}
                            onChange={(e) => setFiltroCompetencia(e.target.value)}
                            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900"
                        >
                            <option value="">Todas las competencias</option>
                            {competencias.map((comp) => (
                                <option key={comp.idCompetencia} value={comp.codigo}>
                                    [{comp.codigo}] {comp.nombre}
                                </option>
                            ))}
                        </select>

                        <input
                            type="text"
                            value={filtroNombre}
                            onChange={(e) => setFiltroNombre(e.target.value.toUpperCase())}
                            placeholder="BUSCAR POR NOMBRE..."
                            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm uppercase text-slate-900 placeholder:text-slate-400"
                        />

                        <button
                            type="submit"
                            className="rounded-lg bg-slate-900 px-3.5 py-2 text-sm font-medium text-white hover:bg-slate-800"
                        >
                            Filtrar
                        </button>
                        <button
                            type="button"
                            onClick={manejarLimpiarFiltros}
                            className="rounded-lg border border-slate-300 px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
                        >
                            Limpiar
                        </button>
                    </form>
                </div>

                <div className="mt-4">
                    <AlertaErrorApi error={errorFactores} />

                    {cargandoFactores ? (
                        <p className="py-6 text-sm text-slate-600">Cargando factores...</p>
                    ) : factores.length === 0 ? (
                        <p className="py-6 text-sm text-slate-600">
                            No se encontraron factores para el filtro seleccionado.
                        </p>
                    ) : (
                        <div className="overflow-x-auto">
                            <table className="w-full border-collapse text-left text-sm">
                                <thead>
                                <tr className="border-b border-slate-300 text-xs uppercase text-slate-700">
                                    <th className="py-2.5 pr-4">Código</th>
                                    <th className="py-2.5 pr-4">Orden</th>
                                    <th className="py-2.5 pr-4">Nombre</th>
                                    <th className="py-2.5 pr-4">Competencia</th>
                                    <th className="py-2.5 pr-4">Preguntas</th>
                                    <th className="py-2.5">Descripción</th>
                                </tr>
                                </thead>
                                <tbody className="divide-y divide-slate-200">
                                {factores.map((fac) => (
                                    <tr key={fac.idFactor} className="align-top">
                                        <td className="py-3 pr-4 font-mono font-medium text-slate-900">
                                            {fac.codigo}
                                        </td>
                                        <td className="py-3 pr-4 font-mono text-slate-700">
                                            {fac.nroOrden}
                                        </td>
                                        <td className="py-3 pr-4 font-semibold text-slate-900">
                                            {fac.nombre}
                                        </td>
                                        <td className="py-3 pr-4 text-slate-700">
                                            [{fac.codigoCompetencia}] {fac.nombreCompetencia}
                                        </td>
                                        <td className="py-3 pr-4 font-mono text-slate-700">
                                            {fac.cantidadPreguntas}
                                        </td>
                                        <td className="py-3 text-slate-700">{fac.descripcion}</td>
                                    </tr>
                                ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>
            </section>
        </div>
    );
}