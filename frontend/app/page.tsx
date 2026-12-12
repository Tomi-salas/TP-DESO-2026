import Link from "next/link";

export default function Home() {
  return (
    <div className="mx-auto max-w-6xl px-6 py-10">
      <div className="rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
        <span className="inline-block rounded-full bg-sky-100 px-3 py-1 text-xs font-semibold uppercase tracking-wide text-sky-800">
          Sistema de Gestión de Evaluaciones de Perfiles
        </span>
        <h1 className="mt-3 text-3xl font-bold tracking-tight text-slate-900">
          Panel Principal — Capit@l Humano
        </h1>
        <p className="mt-2 max-w-3xl text-sm text-slate-600">
          Seleccione el módulo con el que desea operar. Los ingresos literales
          se normalizan automáticamente a MAYÚSCULAS y puede confirmar las
          acciones principales presionando <kbd className="rounded border border-slate-300 bg-slate-100 px-1.5 py-0.5 text-xs font-mono">Enter</kbd>.
        </p>

        <div className="mt-8 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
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
            href="/cuestionario"
            className="group flex flex-col justify-between rounded-xl border border-slate-200 bg-slate-50/70 p-6 transition-all hover:border-emerald-500 hover:bg-white hover:shadow-md"
          >
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-emerald-700">
                CU 26 · Candidato
              </span>
              <h2 className="mt-1.5 text-lg font-bold text-slate-900 group-hover:text-emerald-700">
                Completar Cuestionario
              </h2>
              <p className="mt-2 text-sm text-slate-600">
                Ingreso con documento y clave de acceso, lectura de
                instrucciones, resolución por bloques sin retroceso con reloj en
                vivo y cálculo automático de puntajes.
              </p>
            </div>
            <span className="mt-5 inline-flex items-center text-sm font-semibold text-emerald-700">
              Realizar cuestionario →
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
