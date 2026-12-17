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

export const RUTAS_CONSULTOR = [
  "/",
  "/candidatos",
  "/puestos",
  "/competencias",
  "/factores",
  "/opciones-respuesta",
  "/preguntas",
  "/evaluaciones",
  "/orden-merito",
] as const;

export function esRutaConsultor(pathname: string): boolean {
  if (pathname === "/") return true;
  return RUTAS_CONSULTOR.some(
    (ruta) =>
      ruta !== "/" && (pathname === ruta || pathname.startsWith(`${ruta}/`))
  );
}

export function esRutaCandidato(pathname: string): boolean {
  return (
    pathname === "/cuestionario" || pathname.startsWith("/cuestionario/")
  );
}

export function esRutaPublica(pathname: string): boolean {
  return pathname === "/ingreso" || pathname.startsWith("/ingreso/");
}

export default function ProtectorSesion({
  children,
}: {
  children: React.ReactNode;
}) {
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

  useEffect(() => {
    if (!hidratado) return;

    if (esRutaPublica(pathname)) {
      return;
    }

    if (!sesion) {
      if (esRutaCandidato(pathname)) {
        router.replace("/ingreso?modo=CANDIDATO");
      } else if (pathname !== "/") {
        router.replace(`/ingreso?next=${encodeURIComponent(pathname)}`);
      } else {
        router.replace("/ingreso");
      }
      return;
    }

    if (sesion.rol === "CANDIDATO" && pathname === "/") {
      router.replace("/cuestionario");
    }
  }, [hidratado, pathname, router, sesion]);

  // Rutas públicas (/ingreso) pueden renderizarse de inmediato
  if (esRutaPublica(pathname)) {
    return <>{children}</>;
  }

  // Evitar montar páginas protegidas (y disparar llamadas a la API) antes de verificar sesión
  if (!hidratado) {
    return (
      <div className="mx-auto max-w-md px-6 py-16 text-center">
        <p className="text-sm font-medium text-slate-500">
          Verificando sesión activa...
        </p>
      </div>
    );
  }

  // Sin sesión en ruta protegida: esperar redirección a /ingreso sin montar children
  if (!sesion) {
    return (
      <div className="mx-auto max-w-md px-6 py-16 text-center">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <p className="text-sm font-semibold text-slate-800">
            Autenticación requerida
          </p>
          <p className="mt-1 text-xs text-slate-500">
            Redirigiendo al ingreso del sistema (CU 01)...
          </p>
        </div>
      </div>
    );
  }

  // Candidato intentando acceder a `/` (redirigiendo a /cuestionario)
  if (sesion.rol === "CANDIDATO" && pathname === "/") {
    return (
      <div className="mx-auto max-w-md px-6 py-16 text-center">
        <p className="text-sm font-medium text-slate-500">
          Abriendo portal del cuestionario...
        </p>
      </div>
    );
  }

  // Candidato intentando acceder a módulos exclusivos de Consultor
  if (sesion.rol === "CANDIDATO" && !esRutaCandidato(pathname)) {
    return (
      <div className="mx-auto max-w-2xl px-6 py-12">
        <div className="rounded-2xl border border-amber-200 bg-amber-50 p-8 shadow-sm">
          <h1 className="text-xl font-bold text-amber-950">
            Acceso restringido a Consultores
          </h1>
          <p className="mt-2 text-sm text-amber-800">
            Su sesión actual corresponde al perfil de{" "}
            <strong>Candidato</strong>. Este módulo está habilitado únicamente
            para usuarios con rol <strong>Consultor</strong>.
          </p>
          <div className="mt-5 flex flex-wrap gap-3">
            <Link
              href="/cuestionario"
              className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 transition-colors"
            >
              Ir a Realizar Cuestionario
            </Link>
            <button
              type="button"
              onClick={() => {
                cerrarSesion();
                router.replace("/ingreso");
              }}
              className="rounded-lg border border-amber-300 bg-white px-4 py-2 text-sm font-semibold text-amber-900 hover:bg-amber-100 transition-colors"
            >
              Cerrar sesión y cambiar de usuario
            </button>
          </div>
        </div>
      </div>
    );
  }

  // Consultor intentando acceder al módulo exclusivo de Candidatos (/cuestionario)
  if (sesion.rol === "CONSULTOR" && esRutaCandidato(pathname)) {
    return (
      <div className="mx-auto max-w-2xl px-6 py-12">
        <div className="rounded-2xl border border-sky-200 bg-sky-50 p-8 shadow-sm">
          <h1 className="text-xl font-bold text-sky-950">
            Módulo exclusivo para Candidatos
          </h1>
          <p className="mt-2 text-sm text-sky-800">
            Está autenticado como <strong>Consultor</strong> (
            {sesion.nombre} {sesion.apellido}). La resolución de cuestionarios
            (CU 26) requiere ingresar con documento y clave de acceso de
            Candidato.
          </p>
          <div className="mt-5 flex flex-wrap gap-3">
            <Link
              href="/"
              className="rounded-lg bg-sky-600 px-4 py-2 text-sm font-semibold text-white hover:bg-sky-700 transition-colors"
            >
              Volver al Panel Principal
            </Link>
            <button
              type="button"
              onClick={() => {
                cerrarSesion();
                router.replace("/ingreso?modo=CANDIDATO");
              }}
              className="rounded-lg border border-sky-300 bg-white px-4 py-2 text-sm font-semibold text-sky-900 hover:bg-sky-100 transition-colors"
            >
              Cerrar sesión e ingresar como Candidato
            </button>
          </div>
        </div>
      </div>
    );
  }

  return <>{children}</>;
}
