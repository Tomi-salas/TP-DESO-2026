"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import {
  EVENTO_SESION,
  SesionUsuario,
  cerrarSesion,
  obtenerSesion,
} from "../lib/acceso-api";

export default function BarraNavegacion() {
  const pathname = usePathname();
  const router = useRouter();
  const [sesion, setSesion] = useState<SesionUsuario | null>(null);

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

  const handleSalir = () => {
    cerrarSesion();
    router.push("/ingreso");
  };

  const esCandidato = sesion?.rol === "CANDIDATO";
  const hrefCuestionario =
    esCandidato && sesion?.legajo
      ? `/cuestionario?legajo=${sesion.legajo}`
      : "/cuestionario";

  const enlaces = esCandidato
    ? [
        { href: "/", basePath: "/", label: "Inicio" },
        {
          href: hrefCuestionario,
          basePath: "/cuestionario",
          label: "Realizar Cuestionario (CU26)",
        },
      ]
    : [
        { href: "/", basePath: "/", label: "Inicio" },
        {
          href: "/candidatos",
          basePath: "/candidatos",
          label: "Candidatos (CU06)",
        },
        { href: "/puestos", basePath: "/puestos", label: "Puestos (CU09)" },
        {
          href: "/competencias",
          basePath: "/competencias",
          label: "Competencias (CU13)",
        },
        {
          href: "/factores",
          basePath: "/factores",
          label: "Factores (CU17)",
        },
        {
          href: "/opciones-respuesta",
          basePath: "/opciones-respuesta",
          label: "Opciones (CU24/29)",
        },
        {
          href: "/preguntas",
          basePath: "/preguntas",
          label: "Preguntas (CU20-23)",
        },
        {
          href: "/evaluaciones",
          basePath: "/evaluaciones",
          label: "Evaluar (CU25)",
        },
        {
          href: "/cuestionario",
          basePath: "/cuestionario",
          label: "Cuestionario (CU26)",
        },
        {
          href: "/orden-merito",
          basePath: "/orden-merito",
          label: "Orden de Mérito (CU28)",
        },
      ];

  return (
    <header className="no-print border-b border-slate-200 bg-slate-900 text-white shadow-sm">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-6 py-3.5">
        <Link
          href="/"
          className="flex items-center gap-2.5 text-lg font-bold tracking-tight text-white hover:text-sky-300 transition-colors"
        >
          <span className="inline-flex h-8 w-8 items-center justify-center rounded-lg bg-sky-500 text-sm font-extrabold text-slate-950">
            CH
          </span>
          <span>Capit@l Humano</span>
        </Link>

        <nav className="flex flex-wrap items-center gap-1.5 text-sm font-medium">
          {enlaces.map((item) => {
            const activo = pathname === item.basePath;
            return (
              <Link
                key={item.basePath}
                href={item.href}
                className={`rounded-md px-3 py-1.5 transition-colors ${
                  activo
                    ? "bg-sky-600 text-white"
                    : "text-slate-200 hover:bg-slate-800 hover:text-white"
                }`}
              >
                {item.label}
              </Link>
            );
          })}
        </nav>

        <div className="flex items-center gap-3 text-sm">
          {sesion ? (
            <>
              <div className="hidden sm:flex flex-col items-end leading-tight">
                <span className="font-semibold text-white">
                  {sesion.nombre} {sesion.apellido}
                </span>
                <span className="text-xs text-sky-300">
                  {sesion.rol} · Legajo {sesion.legajo}
                </span>
              </div>
              <button
                type="button"
                onClick={handleSalir}
                className="rounded-md border border-slate-700 bg-slate-800 px-3 py-1.5 text-xs font-semibold text-slate-200 hover:bg-red-600 hover:border-red-600 hover:text-white transition-colors"
              >
                Cerrar sesión
              </button>
            </>
          ) : (
            <Link
              href="/ingreso"
              className="rounded-md bg-sky-500 px-3.5 py-1.5 text-xs font-bold uppercase tracking-wide text-slate-950 hover:bg-sky-400 transition-colors"
            >
              Ingresar (CU01)
            </Link>
          )}
        </div>
      </div>
    </header>
  );
}