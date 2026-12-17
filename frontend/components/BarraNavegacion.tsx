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

const ENLACES_CONSULTOR = [
  { href: "/", basePath: "/", label: "Inicio" },
  { href: "/candidatos", basePath: "/candidatos", label: "Candidatos" },
  { href: "/puestos", basePath: "/puestos", label: "Puestos" },
  { href: "/competencias", basePath: "/competencias", label: "Competencias" },
  { href: "/factores", basePath: "/factores", label: "Factores" },
  {
    href: "/opciones-respuesta",
    basePath: "/opciones-respuesta",
    label: "Opciones",
  },
  { href: "/preguntas", basePath: "/preguntas", label: "Preguntas" },
  { href: "/evaluaciones", basePath: "/evaluaciones", label: "Evaluar" },
  {
    href: "/orden-merito",
    basePath: "/orden-merito",
    label: "Orden de Mérito",
  },
];

const ENLACES_CANDIDATO = [
  {
    href: "/cuestionario",
    basePath: "/cuestionario",
    label: "Realizar Cuestionario (CU26)",
  },
];

export default function BarraNavegacion() {
  const pathname = usePathname() || "/";
  const router = useRouter();
  const [hidratado, setHidratado] = useState(false);
  const [sesion, setSesion] = useState<SesionUsuario | null>(null);

  useEffect(() => {
    const sincronizar = () => {
      setSesion(obtenerSesion());
      setHidratado(true);
    };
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
    router.replace("/ingreso");
  };

  const enlaces =
    !hidratado || !sesion
      ? []
      : sesion.rol === "CANDIDATO"
      ? ENLACES_CANDIDATO
      : ENLACES_CONSULTOR;

  const destinoLogo = !sesion
    ? "/ingreso"
    : sesion.rol === "CANDIDATO"
    ? "/cuestionario"
    : "/";

  return (
    <header className="no-print border-b border-slate-800 bg-slate-900 text-white shadow-sm">
      <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3 px-6 py-3">
        <Link
          href={destinoLogo}
          className="flex shrink-0 items-center gap-2.5 text-lg font-bold tracking-tight text-white hover:text-sky-300 transition-colors"
        >
          <span className="inline-flex h-8 w-8 items-center justify-center rounded-lg bg-sky-500 text-sm font-extrabold text-slate-950">
            CH
          </span>
          <span>Capit@l Humano</span>
        </Link>

        {enlaces.length > 0 && (
          <nav
            aria-label="Navegación principal"
            className="flex flex-wrap items-center gap-1 text-xs font-semibold sm:text-sm"
          >
            {enlaces.map((item) => {
              const activo =
                item.basePath === "/"
                  ? pathname === "/"
                  : pathname === item.basePath ||
                    pathname.startsWith(`${item.basePath}/`);
              return (
                <Link
                  key={item.basePath}
                  href={item.href}
                  className={`rounded-md px-2.5 py-1.5 transition-colors ${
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
        )}

        <div className="flex shrink-0 items-center gap-3 text-sm">
          {!hidratado ? (
            <span className="text-xs text-slate-400">...</span>
          ) : sesion ? (
            <>
              <div className="hidden md:flex flex-col items-end leading-tight">
                <span className="text-xs font-semibold text-white">
                  {sesion.nombre} {sesion.apellido}
                </span>
                <span className="text-[11px] text-sky-300">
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
          ) : pathname === "/ingreso" ? (
            <span className="rounded-md border border-slate-700 bg-slate-800/80 px-3 py-1 text-xs font-medium text-slate-300">
              Sin sesión iniciada
            </span>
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
