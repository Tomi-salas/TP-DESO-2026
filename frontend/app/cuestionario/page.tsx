"use client";

import { Suspense, useCallback, useEffect, useRef, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import {
  accederCuestionarioCandidato,
  BloqueCuestionarioDTO,
  CuestionarioDTO,
  finalizarCuestionarioPorTiempo,
  guardarRespuestasBloque,
  iniciarCuestionario,
  obtenerCuestionarioPorLegajo,
} from "@/lib/evaluaciones-api";

type VistaCuestionario =
  | "ACCESO"
  | "INSTRUCCIONES"
  | "ESTADO_BLOQUEADO"
  | "BLOQUE"
  | "FINALIZADO";

function formatearReloj(segundos: number): string {
  const seg = Math.max(0, Math.floor(segundos));
  const min = Math.floor(seg / 60);
  const rem = seg % 60;
  return `${String(min).padStart(2, "0")}:${String(rem).padStart(2, "0")}`;
}

function CompletarCuestionarioContent() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const legajoParam = searchParams.get("legajo");

  const [vista, setVista] = useState<VistaCuestionario>("ACCESO");
  const [cargando, setCargando] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [avanceMsg, setAvanceMsg] = useState<string | null>(null);

  // Formulario de ingreso del candidato
  const [tipoDocumento, setTipoDocumento] = useState("DNI");
  const [nroDocumento, setNroDocumento] = useState("");
  const [claveAcceso, setClaveAcceso] = useState("");

  // Estado del cuestionario y bloque actual
  const [cuestionario, setCuestionario] = useState<CuestionarioDTO | null>(
    null
  );
  const [bloqueActual, setBloqueActual] =
    useState<BloqueCuestionarioDTO | null>(null);
  const [respuestasSeleccionadas, setRespuestasSeleccionadas] = useState<
    Record<number, number>
  >({});
  const [segundosRestantes, setSegundosRestantes] = useState<number>(0);
  const cierrePorTiempoEnCurso = useRef(false);

  const procesarCuestionarioRecibido = useCallback((dto: CuestionarioDTO) => {
    setCuestionario(dto);
    if (dto.estado === "INCOMPLETO" || dto.estado === "SIN_CONTESTAR") {
      setVista("ESTADO_BLOQUEADO");
    } else if (dto.estado === "COMPLETO") {
      setVista("FINALIZADO");
    } else {
      setVista("INSTRUCCIONES");
    }
  }, []);

  useEffect(() => {
    if (!legajoParam) return;
    const legajo = Number(legajoParam);
    if (Number.isNaN(legajo) || legajo <= 0) return;

    (async () => {
      try {
        setCargando(true);
        const dto = await obtenerCuestionarioPorLegajo(legajo);
        procesarCuestionarioRecibido(dto);
      } catch (err) {
        setErrorMsg(
          err instanceof Error
            ? err.message
            : "No se pudo recuperar el cuestionario del candidato"
        );
      } finally {
        setCargando(false);
      }
    })();
  }, [legajoParam, procesarCuestionarioRecibido]);

  const forzarCierrePorExpiracion = useCallback(async (idCuestionario: number) => {
    try {
      const cerrado = await finalizarCuestionarioPorTiempo(idCuestionario);
      setCuestionario(cerrado);
      setVista("FINALIZADO");
    } catch {
      setVista("FINALIZADO");
    }
  }, []);

  // Cronómetro regresivo en vivo durante la resolución de bloques
  useEffect(() => {
    if (vista !== "BLOQUE" || !bloqueActual) return;

    const timer = window.setInterval(() => {
      setSegundosRestantes((prev) => {
        if (prev <= 1) {
          window.clearInterval(timer);
          if (!cierrePorTiempoEnCurso.current) {
            cierrePorTiempoEnCurso.current = true;
            void forzarCierrePorExpiracion(bloqueActual.idCuestionario);
          }
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => window.clearInterval(timer);
  }, [vista, bloqueActual, forzarCierrePorExpiracion]);

  async function manejarIngresoCandidato(e: React.FormEvent) {
    e.preventDefault();
    setErrorMsg(null);
    if (!nroDocumento.trim() || !claveAcceso.trim()) {
      setErrorMsg("Todos los campos de identificación son obligatorios.");
      return;
    }

    try {
      setCargando(true);
      const dto = await accederCuestionarioCandidato({
        tipoDocumento,
        nroDocumento: nroDocumento.trim().toUpperCase(),
        claveAcceso: claveAcceso.trim(),
      });
      procesarCuestionarioRecibido(dto);
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : "Los datos ingresados no son válidos o no existe un cuestionario para el Candidato"
      );
      setNroDocumento("");
      setClaveAcceso("");
    } finally {
      setCargando(false);
    }
  }

  async function manejarIniciarCuestionario() {
    if (!cuestionario) return;
    setErrorMsg(null);
    setAvanceMsg(null);
    try {
      setCargando(true);
      cierrePorTiempoEnCurso.current = false;
      const bloque = await iniciarCuestionario(cuestionario.idCuestionario);
      setBloqueActual(bloque);
      setSegundosRestantes(bloque.segundosRestantes);
      setRespuestasSeleccionadas({});
      setVista("BLOQUE");
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : "No se pudo iniciar el cuestionario"
      );
    } finally {
      setCargando(false);
    }
  }

  async function manejarSiguienteBloque(e: React.FormEvent) {
    e.preventDefault();
    if (!bloqueActual) return;
    setErrorMsg(null);

    const respuestas = bloqueActual.preguntas.map((p) => ({
      idBloquePregunta: p.idBloquePregunta,
      idOpcion: respuestasSeleccionadas[p.idBloquePregunta] ?? null,
    }));

    try {
      setCargando(true);
      const resultado = await guardarRespuestasBloque(
        bloqueActual.idCuestionario,
        bloqueActual.numeroBloque,
        respuestas
      );

      if (resultado.preguntasSinResponder) {
        setErrorMsg(resultado.mensaje);
        return;
      }

      if (resultado.cuestionarioFinalizado) {
        setAvanceMsg(resultado.mensaje);
        setVista("FINALIZADO");
        return;
      }

      if (resultado.siguienteBloque) {
        setAvanceMsg(resultado.mensaje);
        setBloqueActual(resultado.siguienteBloque);
        setSegundosRestantes(resultado.siguienteBloque.segundosRestantes);
        setRespuestasSeleccionadas({});
        window.scrollTo({ top: 0, behavior: "smooth" });
      }
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : "Error al guardar las respuestas del bloque"
      );
    } finally {
      setCargando(false);
    }
  }

  return (
    <div className="mx-auto max-w-4xl px-6 py-8">
      {vista === "ACCESO" && (
        <div className="mx-auto max-w-md rounded-2xl border border-slate-200 bg-white p-7 shadow-sm">
          <span className="text-xs font-bold uppercase tracking-wider text-emerald-700">
            CU 26 · Portal del Candidato
          </span>
          <h1 className="mt-1 text-2xl font-bold text-slate-900">
            Realizar Cuestionario
          </h1>
          <p className="mt-1 text-xs text-slate-600">
            Ingrese su tipo y número de documento junto con la clave de acceso
            de 8 caracteres asignada.
          </p>

          {errorMsg && (
            <div
              role="alert"
              className="mt-4 rounded-xl border border-red-300 bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-800"
            >
              {errorMsg}
            </div>
          )}

          <form onSubmit={manejarIngresoCandidato} className="mt-5 space-y-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700">
                Tipo de Documento *
              </label>
              <select
                value={tipoDocumento}
                onChange={(e) => setTipoDocumento(e.target.value)}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none"
              >
                <option value="DNI">DNI</option>
                <option value="LE">LE</option>
                <option value="LC">LC</option>
                <option value="PP">PP</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700">
                Número de Documento *
              </label>
              <input
                type="text"
                maxLength={20}
                value={nroDocumento}
                onChange={(e) => setNroDocumento(e.target.value.toUpperCase())}
                placeholder="EJ: 40333444"
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase focus:border-emerald-500 focus:outline-none"
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700">
                Clave de Acceso (8 caracteres) *
              </label>
              <input
                type="password"
                maxLength={8}
                value={claveAcceso}
                onChange={(e) => setClaveAcceso(e.target.value)}
                placeholder="••••••••"
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-mono focus:border-emerald-500 focus:outline-none"
              />
            </div>

            <div className="flex justify-between gap-3 pt-2">
              <button
                type="button"
                onClick={() => router.push("/")}
                className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-100"
              >
                Cancelar
              </button>
              <button
                type="submit"
                disabled={cargando}
                className="flex-1 rounded-lg bg-emerald-600 px-5 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
              >
                {cargando ? "Verificando..." : "Ingresar al Cuestionario"}
              </button>
            </div>
          </form>
        </div>
      )}

      {vista === "ESTADO_BLOQUEADO" && cuestionario && (
        <div className="rounded-2xl border border-amber-300 bg-white p-7 shadow-sm space-y-4">
          <h1 className="text-xl font-bold text-amber-800">
            Cuestionario No Disponible ({cuestionario.estado})
          </h1>
          <p className="text-sm text-slate-700">
            {cuestionario.mensajeEstado ??
              "El cuestionario ya no se encuentra vigente."}
          </p>
          <div>
            <button
              type="button"
              onClick={() => router.push("/")}
              className="rounded-lg bg-slate-900 px-5 py-2 text-sm font-semibold text-white hover:bg-slate-800"
            >
              Aceptar
            </button>
          </div>
        </div>
      )}

      {vista === "INSTRUCCIONES" && cuestionario && (
        <div className="rounded-2xl border border-slate-200 bg-white p-7 shadow-sm space-y-6">
          <div className="border-b border-slate-200 pb-4">
            <span className="text-xs font-bold uppercase tracking-wider text-emerald-700">
              Instrucciones del Cuestionario
            </span>
            <h1 className="mt-1 text-2xl font-bold text-slate-900">
              {cuestionario.nombrePuesto} — {cuestionario.nombreEmpresa}
            </h1>
            <p className="mt-1 text-xs text-slate-600">
              Candidato:{" "}
              <strong>
                {cuestionario.apellidoCandidato}, {cuestionario.nombreCandidato}
              </strong>{" "}
              (Legajo #{cuestionario.legajoCandidato}) &nbsp;|&nbsp; Acceso{" "}
              {cuestionario.cantidadAccesos} de {cuestionario.accesosPermitidos}
            </p>
          </div>

          <div className="rounded-xl border border-emerald-200 bg-emerald-50/60 p-4 text-sm font-medium text-emerald-950">
            Responda las preguntas en un lapso máximo de{" "}
            <strong>{cuestionario.tiempoMaximoMinutos} minutos</strong>.
          </div>

          <div className="rounded-xl bg-slate-50 p-5 text-sm leading-relaxed text-slate-700 whitespace-pre-line">
            {cuestionario.textoInstrucciones}
          </div>

          {errorMsg && (
            <div
              role="alert"
              className="rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-sm font-medium text-red-800"
            >
              {errorMsg}
            </div>
          )}

          <div className="flex justify-between pt-2">
            <button
              type="button"
              onClick={() => router.push("/")}
              className="rounded-lg border border-slate-300 bg-white px-5 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-100"
            >
              Cancelar
            </button>
            <button
              type="button"
              disabled={cargando}
              onClick={manejarIniciarCuestionario}
              className="rounded-lg bg-emerald-600 px-6 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
            >
              {cargando
                ? "Preparando bloques..."
                : cuestionario.estado === "EN_PROCESO"
                ? "Aceptar y Continuar Cuestionario →"
                : "Aceptar y Comenzar Cuestionario →"}
            </button>
          </div>
        </div>
      )}

      {vista === "BLOQUE" && bloqueActual && (
        <form onSubmit={manejarSiguienteBloque} className="space-y-6">
          <div className="sticky top-2 z-10 flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white/95 px-6 py-4 shadow-md backdrop-blur">
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-slate-500">
                Progreso del Cuestionario (Sin retroceso a bloques anteriores)
              </span>
              <h2 className="text-lg font-bold text-slate-900">
                Bloque {bloqueActual.numeroBloque} de{" "}
                {bloqueActual.totalBloques}
              </h2>
            </div>

            <div className="flex items-center gap-4">
              <div className="w-36 overflow-hidden rounded-full bg-slate-200 h-2.5">
                <div
                  className="bg-emerald-600 h-2.5 transition-all"
                  style={{
                    width: `${Math.round(
                      (bloqueActual.numeroBloque / bloqueActual.totalBloques) *
                        100
                    )}%`,
                  }}
                />
              </div>
              <div
                className={`rounded-xl px-4 py-2 font-mono text-base font-bold ${
                  segundosRestantes <= 60
                    ? "bg-red-100 text-red-800 animate-pulse"
                    : "bg-slate-900 text-white"
                }`}
              >
                ⏱ {formatearReloj(segundosRestantes)}
              </div>
            </div>
          </div>

          {avanceMsg && (
            <div
              role="status"
              className="rounded-xl border border-emerald-300 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-800"
            >
              {avanceMsg}
            </div>
          )}

          {errorMsg && (
            <div
              role="alert"
              className="rounded-xl border border-red-300 bg-red-50 px-4 py-3 text-sm font-medium text-red-800"
            >
              {errorMsg}
            </div>
          )}

          <div className="space-y-5">
            {bloqueActual.preguntas.map((preg) => (
              <div
                key={preg.idBloquePregunta}
                className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm"
              >
                <div className="flex items-start gap-3">
                  <span className="inline-flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-slate-900 text-xs font-bold text-white">
                    {preg.orden}
                  </span>
                  <div>
                    <h3 className="text-base font-bold text-slate-900">
                      {preg.texto}
                    </h3>
                    {preg.descripcion && (
                      <p className="mt-1 text-xs text-slate-500">
                        {preg.descripcion}
                      </p>
                    )}
                  </div>
                </div>

                <div className="mt-4 grid gap-2.5 pl-10">
                  {preg.opciones.map((op) => {
                    const seleccionada =
                      respuestasSeleccionadas[preg.idBloquePregunta] ===
                      op.idOpcion;
                    return (
                      <label
                        key={op.idOpcion}
                        className={`flex cursor-pointer items-center gap-3 rounded-xl border p-3 text-sm transition-colors ${
                          seleccionada
                            ? "border-emerald-600 bg-emerald-50 font-semibold text-emerald-950"
                            : "border-slate-200 hover:bg-slate-50"
                        }`}
                      >
                        <input
                          type="radio"
                          name={`preg-${preg.idBloquePregunta}`}
                          checked={seleccionada}
                          onChange={() =>
                            setRespuestasSeleccionadas((prev) => ({
                              ...prev,
                              [preg.idBloquePregunta]: op.idOpcion,
                            }))
                          }
                          className="h-4 w-4 accent-emerald-600"
                        />
                        <span>{op.descripcion}</span>
                      </label>
                    );
                  })}
                </div>
              </div>
            ))}
          </div>

          <div className="flex justify-end pt-2">
            <button
              type="submit"
              disabled={cargando}
              className="rounded-xl bg-emerald-600 px-8 py-3 text-sm font-bold text-white shadow-sm hover:bg-emerald-700 disabled:opacity-50"
            >
              {cargando
                ? "Guardando respuestas..."
                : bloqueActual.esUltimoBloque
                ? "Finalizar Cuestionario"
                : "Siguiente Bloque →"}
            </button>
          </div>
        </form>
      )}

      {vista === "FINALIZADO" && (
        <div className="mx-auto max-w-lg rounded-2xl border border-slate-200 bg-white p-8 text-center shadow-sm space-y-5">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-emerald-100 text-2xl text-emerald-700">
            ✓
          </div>
          <h1 className="text-2xl font-bold text-slate-900">
            Cuestionario Finalizado
          </h1>
          <p className="text-sm text-slate-600">
            {avanceMsg ?? "¡Gracias por su tiempo!"}
          </p>
          <div className="pt-2">
            <button
              type="button"
              onClick={() => router.push("/")}
              className="rounded-lg bg-slate-900 px-6 py-2.5 text-sm font-semibold text-white hover:bg-slate-800"
            >
              Aceptar
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

export default function CompletarCuestionarioPage() {
  return (
    <Suspense
      fallback={
        <div className="mx-auto max-w-4xl px-6 py-12 text-center text-sm text-slate-500">
          Cargando módulo de cuestionario...
        </div>
      }
    >
      <CompletarCuestionarioContent />
    </Suspense>
  );
}
