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
    registrarCompetencia,
} from "@/lib/api-catalogos";
import { CompetenciaDTO, TipoCompetencia } from "@/lib/tipos-catalogos";

export default function PaginaCompetencias() {
    const [sesion, setSesion] = useState<SesionUsuario | null>(null);
    const [competencias, setCompetencias] = useState<CompetenciaDTO[]>([]);
    const [filtroNombre, setFiltroNombre] = useState("");
    const [cargandoLista, setCargandoLista] = useState(true);
    const [errorLista, setErrorLista] = useState<unknown>(null);

    const [codigo, setCodigo] = useState("");
    const [nombre, setNombre] = useState("");
    const [descripcion, setDescripcion] = useState("");
    const [tipo, setTipo] = useState<TipoCompetencia>("TECNICA");

    const [guardando, setGuardando] = useState(false);
    const [errorFormulario, setErrorFormulario] = useState<unknown>(null);
    const [competenciaCreada, setCompetenciaCreada] =
        useState<CompetenciaDTO | null>(null);
    const [preguntarOtra, setPreguntarOtra] = useState(false);

    const cargarCompetencias = useCallback(async (busqueda?: string) => {
        setCargandoLista(true);
        setErrorLista(null);
        try {
            const datos = await listarCompetencias(busqueda);
            setCompetencias(datos);
        } catch (err) {
            setErrorLista(err);
        } finally {
            setCargandoLista(false);
        }
    }, []);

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
            .then((datos) => {
                if (cancelado) return;
                setErrorLista(null);
                setCompetencias(datos);
            })
            .catch((err) => {
                if (cancelado) return;
                setErrorLista(err);
            })
            .finally(() => {
                if (!cancelado) {
                    setCargandoLista(false);
                }
            });

        return () => {
            cancelado = true;
        };
    }, [sesion?.rol]);

    function limpiarFormulario() {
        setCodigo("");
        setNombre("");
        setDescripcion("");
        setTipo("TECNICA");
        setErrorFormulario(null);
    }

    async function manejarBuscar(evento: FormEvent<HTMLFormElement>) {
        evento.preventDefault();
        await cargarCompetencias(filtroNombre);
    }

    async function manejarLimpiarBusqueda() {
        setFiltroNombre("");
        await cargarCompetencias("");
    }

    async function manejarAlta(evento: FormEvent<HTMLFormElement>) {
        evento.preventDefault();
        setErrorFormulario(null);
        setCompetenciaCreada(null);

        const codigoNumerico = Number(codigo);
        if (!codigo.trim() || Number.isNaN(codigoNumerico) || codigoNumerico <= 0) {
            setErrorFormulario(
                new Error("Ingresá un código numérico válido mayor a cero.")
            );
            return;
        }

        setGuardando(true);
        try {
            const creada = await registrarCompetencia({
                codigo: codigoNumerico,
                nombre: nombre.trim().toUpperCase(),
                descripcion: descripcion.trim().toUpperCase(),
                tipo,
                idUsuario: sesion?.idUsuario ?? null,
            });
            setCompetenciaCreada(creada);
            setPreguntarOtra(true);
            await cargarCompetencias(filtroNombre);
        } catch (err) {
            setErrorFormulario(err);
        } finally {
            setGuardando(false);
        }
    }

    function responderCargarOtra() {
        setPreguntarOtra(false);
        setCompetenciaCreada(null);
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
                        competencias está habilitada únicamente para Consultores.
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
                        CU 12–13 · Consultor
                    </span>
                    <h1 className="mt-2 text-2xl font-bold text-slate-900">
                        Catálogo de Competencias
                    </h1>
                    <p className="mt-1 text-sm text-slate-600">
                        Consulta y registro de competencias activas del sistema (CU13).
                    </p>
                </div>
                <Link
                    href="/"
                    className="text-sm font-semibold text-sky-700 transition hover:text-sky-800"
                >
                    ← Volver al inicio
                </Link>
            </header>

            <section className="rounded-xl border border-slate-300 bg-white p-5 text-slate-900 shadow-sm">
                <h2 className="text-lg font-semibold text-slate-900">
                    Nueva competencia
                </h2>

                <form onSubmit={manejarAlta} className="mt-4 space-y-4">
                    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                        <div>
                            <label
                                htmlFor="codigo-competencia"
                                className="block text-sm font-medium text-slate-700"
                            >
                                Código
                            </label>
                            <input
                                id="codigo-competencia"
                                type="number"
                                min={1}
                                required
                                value={codigo}
                                onChange={(e) => setCodigo(e.target.value)}
                                placeholder="Ej. 101"
                                className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400"
                            />
                        </div>

                        <div>
                            <label
                                htmlFor="tipo-competencia"
                                className="block text-sm font-medium text-slate-700"
                            >
                                Tipo
                            </label>
                            <select
                                id="tipo-competencia"
                                value={tipo}
                                onChange={(e) => setTipo(e.target.value as TipoCompetencia)}
                                className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900"
                            >
                                <option value="TECNICA">TÉCNICA</option>
                                <option value="ACTITUDINAL">ACTITUDINAL</option>
                            </select>
                        </div>

                        <div className="sm:col-span-2">
                            <label
                                htmlFor="nombre-competencia"
                                className="block text-sm font-medium text-slate-700"
                            >
                                Nombre
                            </label>
                            <input
                                id="nombre-competencia"
                                type="text"
                                maxLength={100}
                                required
                                value={nombre}
                                onChange={(e) => setNombre(e.target.value.toUpperCase())}
                                placeholder="NOMBRE DE LA COMPETENCIA"
                                className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm uppercase text-slate-900 placeholder:text-slate-400"
                            />
                        </div>
                    </div>

                    <div>
                        <label
                            htmlFor="descripcion-competencia"
                            className="block text-sm font-medium text-slate-700"
                        >
                            Descripción
                        </label>
                        <textarea
                            id="descripcion-competencia"
                            rows={3}
                            maxLength={500}
                            required
                            value={descripcion}
                            onChange={(e) => setDescripcion(e.target.value.toUpperCase())}
                            placeholder="DESCRIPCIÓN DE LA COMPETENCIA"
                            className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm uppercase text-slate-900 placeholder:text-slate-400"
                        />
                    </div>

                    <AlertaErrorApi error={errorFormulario} />

                    {competenciaCreada && (
                        <div className="rounded-lg border border-emerald-300 bg-emerald-50 p-4 text-sm text-emerald-900">
                            <p className="font-semibold">
                                Competencia registrada correctamente: {competenciaCreada.nombre}{" "}
                                (Código {competenciaCreada.codigo}).
                            </p>
                            {preguntarOtra && (
                                <div className="mt-3 flex flex-wrap items-center gap-3">
                                    <span>¿Desea cargar otra competencia?</span>
                                    <button
                                        type="button"
                                        onClick={responderCargarOtra}
                                        className="rounded-md bg-emerald-700 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-800"
                                    >
                                        Sí, cargar otra
                                    </button>
                                    <button
                                        type="button"
                                        onClick={responderCargarOtra}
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
                            disabled={guardando}
                            className="rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-800 disabled:opacity-50"
                        >
                            {guardando ? "Guardando..." : "Guardar competencia"}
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
                <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
                    <div>
                        <h2 className="text-lg font-semibold text-slate-900">
                            Competencias registradas
                        </h2>
                        <p className="text-xs text-slate-600">
                            Dejá el buscador vacío para listar todas las competencias activas.
                        </p>
                    </div>

                    <form onSubmit={manejarBuscar} className="flex flex-wrap gap-2">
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
                            Buscar
                        </button>
                        <button
                            type="button"
                            onClick={manejarLimpiarBusqueda}
                            className="rounded-lg border border-slate-300 px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
                        >
                            Ver todas
                        </button>
                    </form>
                </div>

                <div className="mt-4">
                    <AlertaErrorApi error={errorLista} />

                    {cargandoLista ? (
                        <p className="py-6 text-sm text-slate-600">
                            Cargando competencias...
                        </p>
                    ) : competencias.length === 0 ? (
                        <p className="py-6 text-sm text-slate-600">
                            No se encontraron competencias para el criterio indicado.
                        </p>
                    ) : (
                        <div className="overflow-x-auto">
                            <table className="w-full border-collapse text-left text-sm">
                                <thead>
                                <tr className="border-b border-slate-300 text-xs uppercase text-slate-700">
                                    <th className="py-2.5 pr-4">Código</th>
                                    <th className="py-2.5 pr-4">Nombre</th>
                                    <th className="py-2.5 pr-4">Tipo</th>
                                    <th className="py-2.5">Descripción</th>
                                </tr>
                                </thead>
                                <tbody className="divide-y divide-slate-200">
                                {competencias.map((comp) => (
                                    <tr key={comp.idCompetencia} className="align-top">
                                        <td className="py-3 pr-4 font-mono font-medium text-slate-900">
                                            {comp.codigo}
                                        </td>
                                        <td className="py-3 pr-4 font-semibold text-slate-900">
                                            {comp.nombre}
                                        </td>
                                        <td className="py-3 pr-4 text-slate-700">{comp.tipo}</td>
                                        <td className="py-3 text-slate-700">
                                            {comp.descripcion}
                                        </td>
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