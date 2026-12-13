"use client";

import { FormEvent, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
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

export default function IngresoPage() {
  const router = useRouter();
  const [modo, setModo] = useState<ModoIngreso>("CONSULTOR");
  const [sesionActual, setSesionActual] = useState<SesionUsuario | null>(null);

  // Campos Consultor
  const [nombreUsuario, setNombreUsuario] = useState("");
  const [contrasena, setContrasena] = useState("");

  // Campos Candidato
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
    if (!usuarioLimpio || !contrasena.trim()) {
      setError("Debe ingresar el nombre de usuario y la contraseña.");
      return;
    }

    setCargando(true);
    try {
      const sesion = await autenticarConsultor({
        nombreUsuario: usuarioLimpio,
        contrasena,
      });
      guardarSesion(sesion);
      router.push("/");
    } catch (err) {
      setNombreUsuario("");
      setContrasena("");
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError("No se pudo conectar con el servidor de autenticación.");
      }
    } finally {
      setCargando(false);
    }
  };

  const handleSubmitCandidato = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);

    const nroLimpio = nroDocumento.trim().toUpperCase();
    const claveLimpia = claveAcceso.trim();

    if (!nroLimpio || !claveLimpia) {
      setError("Debe ingresar tipo y número de documento junto con la clave.");
      return;
    }

    if (claveLimpia.length !== 8) {
      setError("La clave de acceso debe tener exactamente 8 caracteres.");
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
      router.push(
        sesion.legajo
          ? `/cuestionario?legajo=${sesion.legajo}`
          : "/cuestionario"
      );
    } catch (err) {
      setNroDocumento("");
      setClaveAcceso("");
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError("No se pudo conectar con el servidor de autenticación.");
      }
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
            <button
              type="button"
              onClick={handleCerrarSesionActual}
              className="rounded-lg border border-emerald-300 bg-white px-3 py-1.5 text-xs font-semibold text-emerald-800 hover:bg-emerald-100 transition-colors"
            >
              Cambiar usuario
            </button>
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