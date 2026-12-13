"use client";

import { ErrorApi } from "@/lib/api-catalogos";

interface PropiedadesAlertaError {
    error: unknown;
}

export function AlertaErrorApi({ error }: PropiedadesAlertaError) {
    if (!error) return null;

    const mensaje =
        error instanceof Error
            ? error.message
            : "Ocurrió un problema al comunicarse con el servidor.";

    const erroresCampos =
        error instanceof ErrorApi && error.erroresPorCampo
            ? Object.entries(error.erroresPorCampo)
            : [];

    return (
        <div
            role="alert"
            className="rounded-lg border border-red-300 bg-red-50 p-4 text-sm text-red-900"
        >
            <p className="font-semibold">{mensaje}</p>
            {erroresCampos.length > 0 && (
                <ul className="mt-2 list-disc space-y-1 pl-5 text-red-800">
                    {erroresCampos.map(([campo, detalle]) => (
                        <li key={campo}>
                            <span className="font-medium">{campo}:</span> {detalle}
                        </li>
                    ))}
                </ul>
            )}
        </div>
    );
}