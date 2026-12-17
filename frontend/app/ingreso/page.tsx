"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { FormEvent, Suspense, useEffect, useRef, useState } from "react";
import { esRutaConsultor } from "../../components/ProtectorSesion";
import {
  ApiError,
  EVENTO_SESION,
  SesionUsuario,
  autenticarCandidato,
  autenticarConsultor,
  cerrarSesion,
  guardarSesion,
  obtenerSesion,
} from "../../lib/acceso-api";

type ModoIngreso = "CONSULTOR" | "CANDIDATO";

function resolverDestinoConsultor(nextParam: string | null): string {
  if (!nextParam) return "/";
  if (!nextParam.startsWith("/") || nextParam.startsWith("//")) return "/";
  return esRutaConsultor(nextParam) ? nextParam : "/";
}

function IngresoPorParametros() {
  const searchParams = useSearchParams();
  const modoInicial: ModoIngreso =
    searchParams.get("modo")?.toUpperCase() === "CANDIDATO"
      ? "CANDIDATO"
      : "CONSULTOR";
  const tieneNext = Boolean(searchParams.get("next"));
  const destinoConsultor = resolverDestinoConsultor(searchParams.get("next"));

  return (
    <IngresoContent
      key={modoInicial}
      modoInicial={modoInicial}
      tieneNext={tieneNext}
      destinoConsultor={destinoConsultor}
    />
  );
}

function IngresoContent({
  modoInicial,
  tieneNext,
  destinoConsultor,
}: {
  modoInicial: ModoIngreso;
  tieneNext: boolean;
  destinoConsultor: string;
}) {
  const router = useRouter();

  const [modo, setModo] = useState<ModoIngreso>(modoInicial);
  const [sesionActual, setSesionActual] = useState<SesionUsuario | null>(null);

  // Campos Consultor
  const usuarioInputRef = useRef<HTMLInputElement | null>(null);
  const contrasenaInputRef = useRef<HTMLInputElement | null>(null);
  const [nombreUsuario, setNombreUsuario] = useState("");
  const [contrasena, setContrasena] = useState("");

  // Campos Candidato
  const nroDocInputRef = useRef<HTMLInputElement | null>(null);
  const claveInputRef = useRef<HTMLInputElement | null>(null);
  const [tipoDocumento, setTipoDocumento] = useState("DNI");
  const [nroDocumento, setNroDocumento] = useState("");
  const [claveAcceso, setClaveAcceso] = useState("");

  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const sincronizar = () => setSesionActual(obtenerSesion());
    sincronizar();
    window.addEventListener(EVENTO_SESION, sincronizar);
    window.addEventListener("storage", sincronizar);
    return () => {
      window.removeEventListener(EVENTO_SESION, sincronizar);
      window.removeEventListener("storage", sincronizar);
    };
  }, []);

  const cambiarModo = (nuevoModo: ModoIngreso) => {
    setModo(nuevoModo);
    setError(null);
  };

  const handleSubmitConsultor = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);

    const usuarioLimpio = nombreUsuario.trim().toUpperCase();
    if (!usuarioLimpio) {
      setError("Debe ingresar el nombre de usuario y la contraseña.");
      usuarioInputRef.current?.focus();
      return;
    }
    if (!contrasena.trim()) {
      setError("Debe ingresar el nombre de usuario y la contraseña.");
      contrasenaInputRef.current?.focus();
      return;
    }

    setCargando(true);
    try {
      const sesion = await autenticarConsultor({
        nombreUsuario: usuarioLimpio,
        contrasena,
      });
      guardarSesion(sesion);
      router.replace(destinoConsultor);
    } catch (err) {
      setNombreUsuario("");
      setContrasena("");
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError("No se pudo conectar con el servidor de autenticación.");
      }
      usuarioInputRef.current?.focus();
    } finally {
      setCargando(false);
    }
  };

  const handleSubmitCandidato = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);

    const nroLimpio = nroDocumento.trim().toUpperCase();
    const claveLimpia = claveAcceso.trim();

    if (!nroLimpio) {
      setError("Debe ingresar tipo y número de documento junto con la clave.");
      nroDocInputRef.current?.focus();
      return;
    }

    if (!claveLimpia) {
      setError("Debe ingresar tipo y número de documento junto con la clave.");
      claveInputRef.current?.focus();
      return;
    }

    if (claveLimpia.length !== 8) {
      setError("La clave de acceso debe tener exactamente 8 caracteres.");
      claveInputRef.current?.focus();
      return;
    }

    setCargando(true);
    try {
      const sesion = await autenticarCandidato({
        tipoDocumento: tipoDocumento.trim().toUpperCase(),
        nroDocumento: nroLimpio,
        claveAcceso: claveLimpia,
      });
      guardarSesion(sesion);
      router.replace("/cuestionario");
    } catch (err) {
      setNroDocumento("");
      setClaveAcceso("");
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError("No se pudo conectar con el servidor de autenticación.");
      }
      nroDocInputRef.current?.focus();
    } finally {
      setCargando(false);
    }
  };

  const handleCerrarSesionActual = () => {
    cerrarSesion();
    setSesionActual(null);
  };

  return (
    <div className="mx-auto max-w-xl px-6 py-10">
      <div className="rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
        <span className="inline-block rounded-full bg-sky-100 px-3 py-1 text-xs font-semibold uppercase tracking-wide text-sky-800">
          CU 01 · Autenticación
        </span>
        <h1 className="mt-3 text-2xl font-bold tracking-tight text-slate-900">
          Ingreso al Sistema
        </h1>
        <p className="mt-1.5 text-sm text-slate-600">
          Seleccione su perfil para autenticarse. Puede confirmar presionando{" "}
          <kbd className="rounded border border-slate-300 bg-slate-100 px-1.5 py-0.5 text-xs font-mono">
            Enter
          </kbd>
          .
        </p>

        {tieneNext && !sesionActual && (
          <div className="mt-4 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-xs font-medium text-amber-900">
            Debe iniciar sesión como <strong>Consultor</strong> para acceder a{" "}
            <code className="rounded bg-amber-100 px-1 py-0.5 font-mono">
              {destinoConsultor}
            </code>
            .
          </div>
        )}

        {sesionActual && (
          <div className="mt-5 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-900">
            <div>
              <p className="font-semibold">
                Sesión activa: {sesionActual.nombre} {sesionActual.apellido}
              </p>
              <p className="text-xs text-emerald-700">
                Perfil {sesionActual.rol} · Legajo {sesionActual.legajo}
              </p>
            </div>
            <div className="flex items-center gap-2">
              <Link
                href={
                  sesionActual.rol === "CANDIDATO" ? "/cuestionario" : "/"
                }
                className="rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 transition-colors"
              >
                Ir al sistema →
              </Link>
              <button
                type="button"
                onClick={handleCerrarSesionActual}
                className="rounded-lg border border-emerald-300 bg-white px-3 py-1.5 text-xs font-semibold text-emerald-800 hover:bg-emerald-100 transition-colors"
              >
                Cerrar sesión
              </button>
            </div>
          </div>
        )}

        <div className="mt-6 grid grid-cols-2 gap-2 rounded-xl bg-slate-100 p-1">
          <button
            type="button"
            onClick={() => cambiarModo("CONSULTOR")}
            className={`rounded-lg py-2 text-sm font-semibold transition-all ${
              modo === "CONSULTOR"
                ? "bg-white text-sky-700 shadow-sm"
                : "text-slate-600 hover:text-slate-900"
            }`}
          >
            Consultor (LDAP)
          </button>
          <button
            type="button"
            onClick={() => cambiarModo("CANDIDATO")}
            className={`rounded-lg py-2 text-sm font-semibold transition-all ${
              modo === "CANDIDATO"
                ? "bg-white text-emerald-700 shadow-sm"
                : "text-slate-600 hover:text-slate-900"
            }`}
          >
            Candidato (Cuestionario)
          </button>
        </div>

        {error && (
          <div
            role="alert"
            className="mt-5 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm font-medium text-red-800"
          >
            {error}
          </div>
        )}

        {modo === "CONSULTOR" ? (
          <form onSubmit={handleSubmitConsultor} className="mt-6 space-y-4">
            <div>
              <label
                htmlFor="usuario"
                className="block text-sm font-semibold text-slate-700"
              >
                Nombre de usuario
              </label>
              <input
                ref={usuarioInputRef}
                id="usuario"
                type="text"
                maxLength={15}
                autoComplete="username"
                value={nombreUsuario}
                onChange={(e) => setNombreUsuario(e.target.value.toUpperCase())}
                placeholder="Ej: ADMIN"
                className="mt-1.5 w-full rounded-lg border border-slate-300 px-3.5 py-2 text-sm uppercase text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
              />
            </div>

            <div>
              <label
                htmlFor="contrasena"
                className="block text-sm font-semibold text-slate-700"
              >
                Contraseña
              </label>
              <input
                ref={contrasenaInputRef}
                id="contrasena"
                type="password"
                maxLength={20}
                autoComplete="current-password"
                value={contrasena}
                onChange={(e) => setContrasena(e.target.value)}
                placeholder="••••••••"
                className="mt-1.5 w-full rounded-lg border border-slate-300 px-3.5 py-2 text-sm text-slate-900 focus:border-sky-500 focus:outline-none focus:ring-2 focus:ring-sky-200"
              />
            </div>

            <button
              type="submit"
              disabled={cargando}
              className="mt-2 w-full rounded-lg bg-sky-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-sky-700 disabled:opacity-60 transition-colors"
            >
              {cargando ? "Validando credenciales..." : "Ingresar como Consultor"}
            </button>
          </form>
        ) : (
          <form onSubmit={handleSubmitCandidato} className="mt-6 space-y-4">
            <div className="grid gap-4 sm:grid-cols-3">
              <div>
                <label
                  htmlFor="tipoDoc"
                  className="block text-sm font-semibold text-slate-700"
                >
                  Tipo doc.
                </label>
                <select
                  id="tipoDoc"
                  value={tipoDocumento}
                  onChange={(e) => setTipoDocumento(e.target.value)}
                  className="mt-1.5 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
                >
                  <option value="DNI">DNI</option>
                  <option value="LE">LE</option>
                  <option value="LC">LC</option>
                  <option value="PP">PP</option>
                </select>
              </div>

              <div className="sm:col-span-2">
                <label
                  htmlFor="nroDoc"
                  className="block text-sm font-semibold text-slate-700"
                >
                  Número de documento
                </label>
                <input
                  ref={nroDocInputRef}
                  id="nroDoc"
                  type="text"
                  value={nroDocumento}
                  onChange={(e) => setNroDocumento(e.target.value.toUpperCase())}
                  placeholder="Ej: 40333444"
                  className="mt-1.5 w-full rounded-lg border border-slate-300 px-3.5 py-2 text-sm uppercase text-slate-900 focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
                />
              </div>
            </div>

            <div>
              <label
                htmlFor="claveAcceso"
                className="block text-sm font-semibold text-slate-700"
              >
                Clave de acceso al cuestionario (8 caracteres)
              </label>
              <input
                ref={claveInputRef}
                id="claveAcceso"
                type="password"
                maxLength={8}
                autoComplete="off"
                value={claveAcceso}
                onChange={(e) => setClaveAcceso(e.target.value)}
                placeholder="••••••••"
                className="mt-1.5 w-full rounded-lg border border-slate-300 px-3.5 py-2 font-mono text-sm tracking-wider text-slate-900 focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
              />
            </div>

            <button
              type="submit"
              disabled={cargando}
              className="mt-2 w-full rounded-lg bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60 transition-colors"
            >
              {cargando ? "Validando acceso..." : "Ingresar al Cuestionario"}
            </button>
          </form>
        )}
      </div>
    </div>
  );
}

export default function IngresoPage() {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-xl px-6 py-12 text-center text-sm text-slate-500">
          Cargando pantalla de ingreso...
        </div>
      }
    >
      <IngresoPorParametros />
    </Suspense>
  );
}
