import Link from "next/link";

export default function PaginaInicio() {
  return (
      <main className="mx-auto flex w-full max-w-4xl flex-col gap-6 p-6">
        <header className="border-b border-slate-700 pb-4">
          <h1 className="text-2xl font-bold text-white">
            Catálogos de Configuración
          </h1>
          <p className="mt-1 text-sm text-slate-300">
            Seleccioná el catálogo que deseás administrar.
          </p>
        </header>

        <nav className="grid gap-4 sm:grid-cols-3">
          <Link
              href="/competencias"
              className="rounded-xl border border-slate-300 bg-white p-5 text-slate-900 shadow-sm transition hover:border-slate-400"
          >
            <h2 className="text-base font-semibold text-slate-900">
              Competencias
            </h2>
            <p className="mt-1 text-sm text-slate-700">
              Consulta y alta de competencias (CU13).
            </p>
          </Link>

          <Link
              href="/factores"
              className="rounded-xl border border-slate-300 bg-white p-5 text-slate-900 shadow-sm transition hover:border-slate-400"
          >
            <h2 className="text-base font-semibold text-slate-900">Factores</h2>
            <p className="mt-1 text-sm text-slate-700">
              Consulta, filtro y alta de factores (CU17).
            </p>
          </Link>

          <Link
              href="/opciones-respuesta"
              className="rounded-xl border border-slate-300 bg-white p-5 text-slate-900 shadow-sm transition hover:border-slate-400"
          >
            <h2 className="text-base font-semibold text-slate-900">
              Opciones de Respuesta
            </h2>
            <p className="mt-1 text-sm text-slate-700">
              Búsqueda, alta, modificación y baja (CU24, CU29, CU30, CU31).
            </p>
          </Link>
        </nav>
      </main>
  );
}