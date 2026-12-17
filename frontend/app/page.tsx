"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import {
  EVENTO_SESION,
  SesionUsuario,
  obtenerSesion,
} from "../lib/acceso-api";

export default function Home() {
  const [sesion, setSesion] = useState<SesionUsuario | null>(() =>
    obtenerSesion()
  );

  useEffect(() => {
    const sincronizar = () => setSesion(obtenerSesion());
    window.addEventListener(EVENTO_SESION, sincronizar);
    window.addEventListener("storage", sincronizar);
    return () => {
      window.removeEventListener(EVENTO_SESION, sincronizar);
      window.removeEventListener("storage", sincronizar);
    };
  }, []);

  return (
    <div className="mx-auto max-w-6xl px-6 py-10">
      <div className="rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <span className="inline-block rounded-full bg-sky-100 px-3 py-1 text-xs font-semibold uppercase tracking-wide text-sky-800">
            Sistema de Gestión de Evaluaciones de Perfiles
          </span>
          {sesion && (
            <span className="rounded-full border border-emerald-200 bg-emerald-50 px-3 py-1 text-xs font-semibold text-emerald-800">
              Sesión Consultor: {sesion.nombre} {sesion.apellido} (Legajo{" "}
              {sesion.legajo})
            </span>
          )}
        </div>

        <h1 className="mt-3 text-3xl font-bold tracking-tight text-slate-900">
          Panel Principal — Capit@l Humano
        </h1>
        <p className="mt-2 max-w-3xl text-sm text-slate-600">
          Seleccione el módulo con el que desea operar. Los ingresos literales
          se normalizan automáticamente a MAYÚSCULAS y puede confirmar las
          acciones principales presionando{" "}
          <kbd className="rounded border border-slate-300 bg-slate-100 px-1.5 py-0.5 text-xs font-mono">
            Enter
          </kbd>
          .
        </p>

        <div className="mt-8 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
          <Link
            href="/candidatos"
            className="group flex flex-col justify-between rounded-xl border border-slate-200 bg-slate-50/70 p-6 transition-all hover:border-sky-500 hover:bg-white hover:shadow-md"
          >
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-sky-700">
                CU 06 · Consultor
              </span>
              <h2 className="mt-1.5 text-lg font-bold text-slate-900 group-hover:text-sky-700">
                Importar Candidatos
              </h2>
              <p className="mt-2 text-sm text-slate-600">
                Carga masiva de nómina desde archivo CSV con altas,
                actualizaciones, bajas lógicas, resumen de proceso y consulta
                por filtros.
              </p>
            </div>
            <span className="mt-5 inline-flex items-center text-sm font-semibold text-sky-700">
              Administrar candidatos →
            </span>
          </Link>

          <Link
            href="/puestos"
            className="group flex flex-col justify-between rounded-xl border border-slate-200 bg-slate-50/70 p-6 transition-all hover:border-sky-500 hover:bg-white hover:shadow-md"
          >
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-sky-700">
                CU 09 · Consultor
              </span>
              <h2 className="mt-1.5 text-lg font-bold text-slate-900 group-hover:text-sky-700">
                Alta de Puesto / Función
              </h2>
              <p className="mt-2 text-sm text-slate-600">
                Registro de nuevos puestos con empresa, descripción y asignación
                de competencias requeridas con puntaje mínimo de 0 a 10.
              </p>
            </div>
            <span className="mt-5 inline-flex items-center text-sm font-semibold text-sky-700">
              Gestionar puestos →
            </span>
          </Link>

          <Link
            href="/competencias"
            className="group flex flex-col justify-between rounded-xl border border-slate-200 bg-slate-50/70 p-6 transition-all hover:border-sky-500 hover:bg-white hover:shadow-md"
          >
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-sky-700">
                CU 12–13 · Consultor
              </span>
              <h2 className="mt-1.5 text-lg font-bold text-slate-900 group-hover:text-sky-700">
                Catálogo de Competencias
              </h2>
              <p className="mt-2 text-sm text-slate-600">
                Consulta de competencias activas y alta de nuevas competencias
                técnicas o actitudinales con auditoría.
              </p>
            </div>
            <span className="mt-5 inline-flex items-center text-sm font-semibold text-sky-700">
              Gestionar competencias →
            </span>
          </Link>

          <Link
            href="/factores"
            className="group flex flex-col justify-between rounded-xl border border-slate-200 bg-slate-50/70 p-6 transition-all hover:border-sky-500 hover:bg-white hover:shadow-md"
          >
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-sky-700">
                CU 16–17 · Consultor
              </span>
              <h2 className="mt-1.5 text-lg font-bold text-slate-900 group-hover:text-sky-700">
                Catálogo de Factores
              </h2>
              <p className="mt-2 text-sm text-slate-600">
                Consulta filtrada por competencia y nombre, y alta de factores
                con control de orden dentro de cada competencia.
              </p>
            </div>
            <span className="mt-5 inline-flex items-center text-sm font-semibold text-sky-700">
              Gestionar factores →
            </span>
          </Link>

          <Link
            href="/opciones-respuesta"
            className="group flex flex-col justify-between rounded-xl border border-slate-200 bg-slate-50/70 p-6 transition-all hover:border-sky-500 hover:bg-white hover:shadow-md"
          >
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-sky-700">
                CU 24 / 29–31 · Consultor
              </span>
              <h2 className="mt-1.5 text-lg font-bold text-slate-900 group-hover:text-sky-700">
                Opciones de Respuesta
              </h2>
              <p className="mt-2 text-sm text-slate-600">
                Búsqueda, alta, modificación y baja lógica de escalas de
                opciones de respuesta con ordenamiento consecutivo de ítems.
              </p>
            </div>
            <span className="mt-5 inline-flex items-center text-sm font-semibold text-sky-700">
              Gestionar opciones →
            </span>
          </Link>

          <Link
            href="/preguntas"
            className="group flex flex-col justify-between rounded-xl border border-slate-200 bg-slate-50/70 p-6 transition-all hover:border-sky-500 hover:bg-white hover:shadow-md"
          >
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-sky-700">
                CU 20–23 · Consultor
              </span>
              <h2 className="mt-1.5 text-lg font-bold text-slate-900 group-hover:text-sky-700">
                Gestión de Preguntas
              </h2>
              <p className="mt-2 text-sm text-slate-600">
                Búsqueda, alta, modificación y baja de preguntas asociadas a
                competencias, factores y opciones de respuesta ponderadas.
              </p>
            </div>
            <span className="mt-5 inline-flex items-center text-sm font-semibold text-sky-700">
              Gestionar preguntas →
            </span>
          </Link>

          <Link
            href="/evaluaciones"
            className="group flex flex-col justify-between rounded-xl border border-slate-200 bg-slate-50/70 p-6 transition-all hover:border-sky-500 hover:bg-white hover:shadow-md"
          >
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-sky-700">
                CU 25 · Consultor
              </span>
              <h2 className="mt-1.5 text-lg font-bold text-slate-900 group-hover:text-sky-700">
                Evaluar Candidatos
              </h2>
              <p className="mt-2 text-sm text-slate-600">
                Seleccionar candidatos activos y puesto/función, validar
                competencias evaluables, generar claves únicas de 8 caracteres y
                exportar nómina a Excel (.xls).
              </p>
            </div>
            <span className="mt-5 inline-flex items-center text-sm font-semibold text-sky-700">
              Abrir módulo →
            </span>
          </Link>

          <Link
            href="/orden-merito"
            className="group flex flex-col justify-between rounded-xl border border-slate-200 bg-slate-50/70 p-6 transition-all hover:border-indigo-500 hover:bg-white hover:shadow-md"
          >
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-indigo-700">
                CU 28 · Consultor
              </span>
              <h2 className="mt-1.5 text-lg font-bold text-slate-900 group-hover:text-indigo-700">
                Emitir Orden de Mérito
              </h2>
              <p className="mt-2 text-sm text-slate-600">
                Consultar puestos y evaluaciones, calcular ranking en escala 0 a
                100 separando Aprobados, No Aprobados y Resto por estado, e
                imprimir reporte.
              </p>
            </div>
            <span className="mt-5 inline-flex items-center text-sm font-semibold text-indigo-700">
              Emitir ranking →
            </span>
          </Link>
        </div>
      </div>
    </div>
  );
}
