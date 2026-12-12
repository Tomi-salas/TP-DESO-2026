import type { Metadata } from "next";
import { Geist, Geist_Mono } from "next/font/google";
import Link from "next/link";
import "./globals.css";

const geistSans = Geist({
  variable: "--font-geist-sans",
  subsets: ["latin"],
});

const geistMono = Geist_Mono({
  variable: "--font-geist-mono",
  subsets: ["latin"],
});

export const metadata: Metadata = {
  title: "Capit@l Humano — Gestión de Evaluaciones de Perfiles",
  description:
    "Sistema de evaluación de competencias, cuestionarios y orden de mérito — TP Desarrollo de Software 2026",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html
      lang="es"
      className={`${geistSans.variable} ${geistMono.variable} h-full antialiased`}
    >
      <body className="min-h-full flex flex-col bg-slate-50 text-slate-900">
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
            <nav className="flex flex-wrap items-center gap-2 text-sm font-medium">
              <Link
                href="/"
                className="rounded-md px-3 py-1.5 text-slate-200 hover:bg-slate-800 hover:text-white transition-colors"
              >
                Inicio
              </Link>
              <Link
                href="/evaluaciones"
                className="rounded-md px-3 py-1.5 text-slate-200 hover:bg-slate-800 hover:text-white transition-colors"
              >
                Evaluar Candidatos (CU25)
              </Link>
              <Link
                href="/cuestionario"
                className="rounded-md px-3 py-1.5 text-slate-200 hover:bg-slate-800 hover:text-white transition-colors"
              >
                Realizar Cuestionario (CU26)
              </Link>
              <Link
                href="/orden-merito"
                className="rounded-md px-3 py-1.5 text-slate-200 hover:bg-slate-800 hover:text-white transition-colors"
              >
                Orden de Mérito (CU28)
              </Link>
            </nav>
          </div>
        </header>
        <main className="flex-1">{children}</main>
      </body>
    </html>
  );
}
