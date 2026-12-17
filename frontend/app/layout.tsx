import type { Metadata } from "next";
import { Geist, Geist_Mono } from "next/font/google";
import BarraNavegacion from "../components/BarraNavegacion";
import ProtectorSesion from "../components/ProtectorSesion";
import "./globals.css";

const geistSans = Geist({
  variable: "--font-geist-sans",
  subsets: ["latin"],
});

const geistMono = Geist_Mono({
  variable: "--font-geist-mono",
  subsets: ["latin"],
});

export const instant = false;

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
        <BarraNavegacion />
        <main className="flex-1">
          <ProtectorSesion>{children}</ProtectorSesion>
        </main>
      </body>
    </html>
  );
}
