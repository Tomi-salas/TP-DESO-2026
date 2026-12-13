"use client";

import Link from "next/link";
import { FormEvent, useCallback, useEffect, useRef, useState } from "react";
import { AlertaErrorApi } from "@/components/AlertaErrorApi";
import {
    EVENTO_SESION,
    SesionUsuario,
    obtenerSesion,
} from "@/lib/acceso-api";
import {
    eliminarOpcionRespuesta,
    listarOpcionesRespuesta,
    modificarOpcionRespuesta,
    registrarOpcionRespuesta,
} from "@/lib/api-catalogos";
import { ItemOpcionDTO, OpcionRespuestaDTO } from "@/lib/tipos-catalogos";

interface ItemBorrador {
    claveLocal: string;
    idItemOpcion?: number | null;
    descripcion: string;
}

export default function PaginaOpcionesRespuesta() {
    const contadorClaveRef = useRef(3);

    function crearBorradorVacio(prefijo: string): ItemBorrador {
        const nro = contadorClaveRef.current++;
        return {
            claveLocal: `${prefijo}-${nro}`,
            idItemOpcion: null,
            descripcion: "",
        };
    }

    const [sesion, setSesion] = useState<SesionUsuario | null>(null);
    const [opciones, setOpciones] = useState<OpcionRespuestaDTO[]>([]);
    const [filtroNombre, setFiltroNombre] = useState("");
    const [cargandoLista, setCargandoLista] = useState(true);
    const [errorLista, setErrorLista] = useState<unknown>(null);
    const [mensajeEstado, setMensajeEstado] = useState<string | null>(null);

    const [modoFormulario, setModoFormulario] = useState<
        "CERRADO" | "ALTA" | "EDICION"
    >("CERRADO");
    const [opcionEditando, setOpcionEditando] =
        useState<OpcionRespuestaDTO | null>(null);

    const [nombre, setNombre] = useState("");
    const [descripcion, setDescripcion] = useState("");
    const [itemsBorrador, setItemsBorrador] = useState<ItemBorrador[]>([
        { claveLocal: "ini-1", idItemOpcion: null, descripcion: "" },
        { claveLocal: "ini-2", idItemOpcion: null, descripcion: "" },
    ]);

    const [guardando, setGuardando] = useState(false);
    const [errorFormulario, setErrorFormulario] = useState<unknown>(null);
    const [opcionCreada, setOpcionCreada] =
        useState<OpcionRespuestaDTO | null>(null);
    const [preguntarOtra, setPreguntarOtra] = useState(false);
    const [idEliminando, setIdEliminando] = useState<number | null>(null);

    const estructuraBloqueada =
        modoFormulario === "EDICION" && Boolean(opcionEditando?.estructuraBloqueada);

    const cargarOpciones = useCallback(async (busqueda?: string) => {
        setCargandoLista(true);
        setErrorLista(null);
        try {
            const datos = await listarOpcionesRespuesta(busqueda);
            setOpciones(datos);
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

        listarOpcionesRespuesta()
            .then((datos) => {
                if (cancelado) return;
                setErrorLista(null);
                setOpciones(datos);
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

    function limpiarCamposAlta() {
        setNombre("");
        setDescripcion("");
        setItemsBorrador([
            crearBorradorVacio("alta"),
            crearBorradorVacio("alta"),
        ]);
        setErrorFormulario(null);
    }

    function abrirAlta() {
        setMensajeEstado(null);
        setOpcionCreada(null);
        setPreguntarOtra(false);
        setOpcionEditando(null);
        limpiarCamposAlta();
        setModoFormulario("ALTA");
    }

    function abrirEdicion(opcion: OpcionRespuestaDTO) {
        setMensajeEstado(null);
        setErrorFormulario(null);
        setOpcionCreada(null);
        setPreguntarOtra(false);
        setOpcionEditando(opcion);
        setNombre(opcion.nombre);
        setDescripcion(opcion.descripcion);

        const ordenados = [...opcion.items].sort(
            (a, b) => a.ordenVisualizacion - b.ordenVisualizacion
        );
        setItemsBorrador(
            ordenados.map((item, idx) => ({
                claveLocal: `edit-${item.idItemOpcion ?? idx}-${idx}`,
                idItemOpcion: item.idItemOpcion ?? null,
                descripcion: item.descripcion,
            }))
        );
        setModoFormulario("EDICION");
    }

    function cerrarFormulario() {
        setModoFormulario("CERRADO");
        setOpcionEditando(null);
        setOpcionCreada(null);
        setPreguntarOtra(false);
        setErrorFormulario(null);
    }

    function responderCargarOtra(cargarOtra: boolean) {
        if (cargarOtra) {
            setOpcionCreada(null);
            setPreguntarOtra(false);
            setMensajeEstado(null);
            limpiarCamposAlta();
        } else {
            const nombreCreada = opcionCreada?.nombre;
            cerrarFormulario();
            if (nombreCreada) {
                setMensajeEstado(
                    `Opción de respuesta "${nombreCreada}" creada correctamente.`
                );
            }
        }
    }

    function agregarItem() {
        if (estructuraBloqueada) return;
        setItemsBorrador((prev) => [...prev, crearBorradorVacio("add")]);
    }

    function quitarItem(indice: number) {
        if (estructuraBloqueada) return;
        if (itemsBorrador.length <= 2) {
            setErrorFormulario(
                new Error("La opción de respuesta debe tener al menos 2 ítems.")
            );
            return;
        }
        setErrorFormulario(null);
        setItemsBorrador((prev) => prev.filter((_, idx) => idx !== indice));
    }

    function cambiarDescripcionItem(indice: number, nuevaDescripcion: string) {
        setItemsBorrador((prev) =>
            prev.map((item, idx) =>
                idx === indice
                    ? { ...item, descripcion: nuevaDescripcion.toUpperCase() }
                    : item
            )
        );
    }

    function moverItem(indice: number, direccion: -1 | 1) {
        const destino = indice + direccion;
        if (destino < 0 || destino >= itemsBorrador.length) return;
        setItemsBorrador((prev) => {
            const copia = [...prev];
            const temp = copia[indice];
            copia[indice] = copia[destino];
            copia[destino] = temp;
            return copia;
        });
    }

    async function manejarBuscar(evento: FormEvent<HTMLFormElement>) {
        evento.preventDefault();
        setMensajeEstado(null);
        await cargarOpciones(filtroNombre);
    }

    async function manejarLimpiarBusqueda() {
        setFiltroNombre("");
        setMensajeEstado(null);
        await cargarOpciones("");
    }

    async function manejarGuardar(evento: FormEvent<HTMLFormElement>) {
        evento.preventDefault();
        setErrorFormulario(null);
        setMensajeEstado(null);
        setOpcionCreada(null);
        setPreguntarOtra(false);

        if (itemsBorrador.length < 2) {
            setErrorFormulario(
                new Error("Debe ingresar al menos 2 ítems de respuesta.")
            );
            return;
        }

        const itemsPayload: ItemOpcionDTO[] = itemsBorrador.map((item, idx) => ({
            ...(modoFormulario === "EDICION" && item.idItemOpcion != null
                ? { idItemOpcion: item.idItemOpcion }
                : {}),
            ordenVisualizacion: idx + 1,
            descripcion: item.descripcion.trim().toUpperCase(),
        }));

        setGuardando(true);
        try {
            if (modoFormulario === "ALTA") {
                const creada = await registrarOpcionRespuesta({
                    nombre: nombre.trim().toUpperCase(),
                    descripcion: descripcion.trim().toUpperCase(),
                    items: itemsPayload,
                    idUsuario: sesion?.idUsuario ?? null,
                });
                setOpcionCreada(creada);
                setPreguntarOtra(true);
                await cargarOpciones(filtroNombre);
            } else if (modoFormulario === "EDICION" && opcionEditando) {
                const actualizada = await modificarOpcionRespuesta(
                    opcionEditando.idOpcionRespuesta,
                    {
                        nombre: opcionEditando.nombre.trim().toUpperCase(),
                        descripcion: descripcion.trim().toUpperCase(),
                        items: itemsPayload,
                        idUsuario: sesion?.idUsuario ?? null,
                    }
                );
                setMensajeEstado(
                    `Opción de respuesta "${actualizada.nombre}" modificada correctamente.`
                );
                cerrarFormulario();
                await cargarOpciones(filtroNombre);
            }
        } catch (err) {
            setErrorFormulario(err);
        } finally {
            setGuardando(false);
        }
    }

    async function manejarEliminar(opcion: OpcionRespuestaDTO) {
        setErrorLista(null);
        setMensajeEstado(null);

        const confirmado = window.confirm(
            `¿Confirmás dar de baja la opción de respuesta "${opcion.nombre}"?`
        );
        if (!confirmado) return;

        setIdEliminando(opcion.idOpcionRespuesta);
        try {
            await eliminarOpcionRespuesta(
                opcion.idOpcionRespuesta,
                sesion?.idUsuario ?? null
            );
            if (opcionEditando?.idOpcionRespuesta === opcion.idOpcionRespuesta) {
                cerrarFormulario();
            }
            setMensajeEstado(
                `Opción de respuesta "${opcion.nombre}" dada de baja correctamente.`
            );
            await cargarOpciones(filtroNombre);
        } catch (err) {
            setErrorLista(err);
        } finally {
            setIdEliminando(null);
        }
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
                        opciones de respuesta está habilitada únicamente para Consultores.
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
            <header className="flex flex-col gap-3 border-b border-slate-200 pb-4 sm:flex-row sm:items-center sm:justify-between">
                <div>
                    <span className="inline-block rounded-full bg-sky-100 px-3 py-1 text-xs font-semibold uppercase tracking-wide text-sky-800">
                        CU 24 / 29–31 · Consultor
                    </span>
                    <h1 className="mt-2 text-2xl font-bold text-slate-900">
                        Opciones de Respuesta
                    </h1>
                    <p className="mt-1 text-sm text-slate-600">
                        Búsqueda, alta, modificación y baja lógica de escalas o listas de
                        respuesta (CU24, CU29, CU30, CU31).
                    </p>
                </div>

                <div className="flex items-center gap-3">
                    <Link
                        href="/"
                        className="text-sm font-semibold text-sky-700 transition hover:text-sky-800"
                    >
                        ← Volver al inicio
                    </Link>
                    <button
                        type="button"
                        onClick={abrirAlta}
                        className="rounded-lg bg-sky-600 px-4 py-2 text-sm font-semibold text-white shadow-xs transition hover:bg-sky-700"
                    >
                        Nueva opción de respuesta
                    </button>
                </div>
            </header>

            {mensajeEstado && (
                <div className="rounded-lg border border-emerald-300 bg-emerald-50 p-4 text-sm font-medium text-emerald-900">
                    {mensajeEstado}
                </div>
            )}

            {modoFormulario !== "CERRADO" && (
                <section className="rounded-xl border border-slate-300 bg-white p-5 text-slate-900 shadow-sm">
                    <div className="flex items-center justify-between gap-2">
                        <h2 className="text-lg font-semibold text-slate-900">
                            {modoFormulario === "ALTA"
                                ? "Nueva opción de respuesta (CU29)"
                                : `Modificar opción de respuesta (CU30): ${opcionEditando?.nombre}`}
                        </h2>
                        <button
                            type="button"
                            onClick={cerrarFormulario}
                            className="text-sm font-medium text-slate-700 hover:text-slate-900"
                        >
                            Cerrar
                        </button>
                    </div>

                    {estructuraBloqueada && (
                        <div className="mt-3 rounded-lg border border-amber-300 bg-amber-50 p-3 text-sm text-amber-950">
                            Esta opción de respuesta está asociada a preguntas existentes. Su
                            nombre y la cantidad o identidad de ítems están bloqueados: solo
                            podés editar el texto o el orden de los ítems existentes y la
                            descripción general.
                        </div>
                    )}

                    <form onSubmit={manejarGuardar} className="mt-4 space-y-4">
                        <div>
                            <label
                                htmlFor="nombre-opcion"
                                className="block text-sm font-medium text-slate-700"
                            >
                                Nombre
                            </label>
                            <input
                                id="nombre-opcion"
                                type="text"
                                maxLength={100}
                                required
                                disabled={modoFormulario === "EDICION"}
                                value={nombre}
                                onChange={(e) => setNombre(e.target.value.toUpperCase())}
                                placeholder="EJ. ESCALA LIKERT 1 A 5"
                                className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm uppercase text-slate-900 placeholder:text-slate-400 disabled:bg-slate-100 disabled:text-slate-600"
                            />
                        </div>

                        <div>
                            <label
                                htmlFor="descripcion-opcion"
                                className="block text-sm font-medium text-slate-700"
                            >
                                Descripción
                            </label>
                            <textarea
                                id="descripcion-opcion"
                                rows={2}
                                maxLength={500}
                                required
                                value={descripcion}
                                onChange={(e) => setDescripcion(e.target.value.toUpperCase())}
                                placeholder="DESCRIPCIÓN DE LA OPCIÓN DE RESPUESTA"
                                className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm uppercase text-slate-900 placeholder:text-slate-400"
                            />
                        </div>

                        <div className="space-y-3">
                            <div className="flex items-center justify-between">
                                <div>
                                    <h3 className="text-sm font-semibold text-slate-900">
                                        Ítems de respuesta (mínimo 2, orden consecutivo 1..N)
                                    </h3>
                                    <p className="text-xs text-slate-600">
                                        Las descripciones de cada ítem deben ser distintas entre sí.
                                    </p>
                                </div>

                                {!estructuraBloqueada && (
                                    <button
                                        type="button"
                                        onClick={agregarItem}
                                        className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-800 hover:bg-slate-50"
                                    >
                                        + Agregar ítem
                                    </button>
                                )}
                            </div>

                            <div className="space-y-2">
                                {itemsBorrador.map((item, idx) => (
                                    <div
                                        key={item.claveLocal}
                                        className="flex flex-wrap items-center gap-2 rounded-lg border border-slate-200 bg-slate-50 p-2.5"
                                    >
                    <span className="w-12 text-center font-mono text-xs font-semibold text-slate-700">
                      #{idx + 1}
                    </span>

                                        <input
                                            type="text"
                                            maxLength={250}
                                            required
                                            aria-label={`Descripción del ítem ${idx + 1}`}
                                            value={item.descripcion}
                                            onChange={(e) =>
                                                cambiarDescripcionItem(idx, e.target.value)
                                            }
                                            placeholder={`DESCRIPCIÓN DEL ÍTEM ${idx + 1}`}
                                            className="min-w-[220px] flex-1 rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm uppercase text-slate-900 placeholder:text-slate-400"
                                        />

                                        <button
                                            type="button"
                                            disabled={idx === 0}
                                            onClick={() => moverItem(idx, -1)}
                                            className="rounded-md border border-slate-300 bg-white px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100 disabled:opacity-40"
                                        >
                                            Subir
                                        </button>
                                        <button
                                            type="button"
                                            disabled={idx === itemsBorrador.length - 1}
                                            onClick={() => moverItem(idx, 1)}
                                            className="rounded-md border border-slate-300 bg-white px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100 disabled:opacity-40"
                                        >
                                            Bajar
                                        </button>

                                        {!estructuraBloqueada && (
                                            <button
                                                type="button"
                                                disabled={itemsBorrador.length <= 2}
                                                onClick={() => quitarItem(idx)}
                                                className="rounded-md border border-red-200 bg-white px-2.5 py-1 text-xs font-medium text-red-700 hover:bg-red-50 disabled:opacity-40"
                                            >
                                                Quitar
                                            </button>
                                        )}
                                    </div>
                                ))}
                            </div>
                        </div>

                        <AlertaErrorApi error={errorFormulario} />

                        {modoFormulario === "ALTA" && opcionCreada && (
                            <div className="rounded-lg border border-emerald-300 bg-emerald-50 p-4 text-sm text-emerald-900">
                                <p className="font-semibold">
                                    Opción de respuesta registrada correctamente:{" "}
                                    {opcionCreada.nombre} ({opcionCreada.items.length} ítems).
                                </p>
                                {preguntarOtra && (
                                    <div className="mt-3 flex flex-wrap items-center gap-3">
                                        <span>¿Desea cargar otra opción de respuesta?</span>
                                        <button
                                            type="button"
                                            onClick={() => responderCargarOtra(true)}
                                            className="rounded-md bg-emerald-700 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-800"
                                        >
                                            Sí, cargar otra
                                        </button>
                                        <button
                                            type="button"
                                            onClick={() => responderCargarOtra(false)}
                                            className="rounded-md border border-emerald-700 px-3 py-1.5 text-xs font-semibold text-emerald-800 hover:bg-emerald-100"
                                        >
                                            No, cerrar
                                        </button>
                                    </div>
                                )}
                            </div>
                        )}

                        <div className="flex items-center gap-3">
                            <button
                                type="submit"
                                disabled={guardando || preguntarOtra}
                                className="rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-800 disabled:opacity-50"
                            >
                                {guardando ? "Guardando..." : "Guardar"}
                            </button>
                            <button
                                type="button"
                                onClick={cerrarFormulario}
                                disabled={guardando}
                                className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                            >
                                Cancelar
                            </button>
                        </div>
                    </form>
                </section>
            )}

            <section className="rounded-xl border border-slate-300 bg-white p-5 text-slate-900 shadow-sm">
                <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
                    <div>
                        <h2 className="text-lg font-semibold text-slate-900">
                            Opciones de respuesta registradas
                        </h2>
                        <p className="text-xs text-slate-600">
                            Buscá por nombre o dejá el campo vacío para listar todas las
                            opciones activas.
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
                            Cargando opciones de respuesta...
                        </p>
                    ) : opciones.length === 0 ? (
                        <p className="py-6 text-sm text-slate-600">
                            No se encontraron opciones de respuesta para el criterio indicado.
                        </p>
                    ) : (
                        <div className="overflow-x-auto">
                            <table className="w-full border-collapse text-left text-sm">
                                <thead>
                                <tr className="border-b border-slate-300 text-xs uppercase text-slate-700">
                                    <th className="py-2.5 pr-4">Nombre</th>
                                    <th className="py-2.5 pr-4">Descripción</th>
                                    <th className="py-2.5 pr-4">Ítems</th>
                                    <th className="py-2.5 pr-4">Preguntas</th>
                                    <th className="py-2.5 text-right">Acciones</th>
                                </tr>
                                </thead>
                                <tbody className="divide-y divide-slate-200">
                                {opciones.map((opcion) => {
                                    const itemsOrdenados = [...opcion.items].sort(
                                        (a, b) => a.ordenVisualizacion - b.ordenVisualizacion
                                    );
                                    return (
                                        <tr key={opcion.idOpcionRespuesta} className="align-top">
                                            <td className="py-3 pr-4 font-semibold text-slate-900">
                                                {opcion.nombre}
                                            </td>
                                            <td className="py-3 pr-4 text-slate-700">
                                                {opcion.descripcion}
                                            </td>
                                            <td className="py-3 pr-4 text-slate-700">
                                                <ol className="list-decimal space-y-0.5 pl-4">
                                                    {itemsOrdenados.map((it, i) => (
                                                        <li key={it.idItemOpcion ?? i}>
                                                            {it.descripcion}
                                                        </li>
                                                    ))}
                                                </ol>
                                            </td>
                                            <td className="py-3 pr-4 font-mono text-slate-700">
                                                {opcion.cantidadPreguntas}
                                            </td>
                                            <td className="py-3 text-right">
                                                <div className="inline-flex gap-2">
                                                    <button
                                                        type="button"
                                                        onClick={() => abrirEdicion(opcion)}
                                                        className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                                                    >
                                                        Modificar
                                                    </button>
                                                    <button
                                                        type="button"
                                                        disabled={
                                                            idEliminando === opcion.idOpcionRespuesta
                                                        }
                                                        onClick={() => manejarEliminar(opcion)}
                                                        className="rounded-md border border-red-200 px-2.5 py-1 text-xs font-medium text-red-700 hover:bg-red-50 disabled:opacity-50"
                                                    >
                                                        {idEliminando === opcion.idOpcionRespuesta
                                                            ? "Eliminando..."
                                                            : "Eliminar"}
                                                    </button>
                                                </div>
                                            </td>
                                        </tr>
                                    );
                                })}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>
            </section>
        </div>
    );
}