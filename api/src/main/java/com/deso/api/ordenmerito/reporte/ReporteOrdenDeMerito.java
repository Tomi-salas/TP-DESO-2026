package com.deso.api.ordenmerito.reporte;

import com.deso.api.ordenmerito.dto.LineaOrdenDeMeritoDTO;
import com.deso.api.ordenmerito.dto.OrdenDeMeritoDTO;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Entidad de reporte imprimible de Orden de Mérito (CU28 - Pasos 8 y 9).
 * Genera una vista HTML autocontenida lista para impresión o exportación a PDF.
 */
public class ReporteOrdenDeMerito implements Reportable {

    private static final DateTimeFormatter FMT_FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final OrdenDeMeritoDTO orden;

    public ReporteOrdenDeMerito(OrdenDeMeritoDTO orden) {
        this.orden = orden;
    }

    @Override
    public String emitirReporte() {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang=\"es\"><head><meta charset=\"UTF-8\">")
                .append("<title>Orden de Mérito - ").append(esc(orden.getNombrePuesto())).append("</title>")
                .append("<style>")
                .append("body{font-family:Arial,sans-serif;color:#111;margin:28px;}")
                .append("h1{font-size:20px;margin-bottom:4px;}h2{font-size:15px;margin-top:22px;border-bottom:1px solid #ccc;padding-bottom:4px;}")
                .append(".meta{font-size:13px;color:#333;margin-bottom:16px;}")
                .append("table{width:100%;border-collapse:collapse;font-size:12px;margin-top:8px;}")
                .append("th,td{border:1px solid #bbb;padding:6px 8px;text-align:left;}")
                .append("th{background:#f1f5f9;}")
                .append("</style></head><body>");

        html.append("<h1>Capit@l Humano — Orden de Mérito</h1>");
        html.append("<div class=\"meta\">")
                .append("<strong>Puesto:</strong> ").append(esc(orden.getNombrePuesto()))
                .append(" (#").append(orden.getCodigoPuesto()).append(") &nbsp;|&nbsp; ")
                .append("<strong>Empresa:</strong> ").append(esc(orden.getNombreEmpresa()))
                .append("<br><strong>Fecha de emisión:</strong> ").append(orden.getFechaGeneracion())
                .append(" &nbsp;|&nbsp; <strong>Emitido por:</strong> ").append(esc(orden.getEmitidoPor()))
                .append(" &nbsp;|&nbsp; <strong>Postulantes:</strong> ").append(orden.getCantidadPostulantes())
                .append("<br><strong>Evaluaciones incluidas:</strong> ")
                .append(esc(String.join(", ", orden.getEvaluaciones())))
                .append("</div>");

        renderizarTablaCompletos(html, "1. Candidatos Aprobados (Orden de Mérito)", orden.getAprobados());
        renderizarTablaCompletos(html, "2. Candidatos Completos No Aprobados", orden.getNoAprobados());
        renderizarTablaResto(html, "3. Resto de Candidatos (por Estado)", orden.getResto());

        html.append("</body></html>");
        return html.toString();
    }

    private void renderizarTablaCompletos(
            StringBuilder html, String titulo, List<LineaOrdenDeMeritoDTO> filas) {
        html.append("<h2>").append(esc(titulo)).append("</h2>");
        if (filas == null || filas.isEmpty()) {
            html.append("<p>Sin candidatos en esta categoría.</p>");
            return;
        }
        html.append("<table><thead><tr>")
                .append("<th>Posición</th><th>Eval.</th><th>Tipo Doc</th><th>Nro Doc</th>")
                .append("<th>Apellido y Nombre</th><th>Puntaje (0-100)</th>")
                .append("<th>Inicio</th><th>Fin</th><th>Accesos</th>")
                .append("</tr></thead><tbody>");
        for (LineaOrdenDeMeritoDTO f : filas) {
            html.append("<tr>")
                    .append("<td>").append(f.getPosicionRanking() != null ? f.getPosicionRanking() : "-").append("</td>")
                    .append("<td>#").append(f.getNroEvaluacion() != null ? f.getNroEvaluacion() : "-").append("</td>")
                    .append("<td>").append(esc(f.getTipoDocumento())).append("</td>")
                    .append("<td>").append(esc(f.getNroDocumento())).append("</td>")
                    .append("<td>").append(esc(f.getApellidoCandidato())).append(", ").append(esc(f.getNombreCandidato())).append("</td>")
                    .append("<td>").append(f.getPuntajeFinal() != null ? String.format("%.2f", f.getPuntajeFinal()) : "-").append("</td>")
                    .append("<td>").append(f.getFechaInicio() != null ? f.getFechaInicio().format(FMT_FECHA_HORA) : "-").append("</td>")
                    .append("<td>").append(f.getFechaFin() != null ? f.getFechaFin().format(FMT_FECHA_HORA) : "-").append("</td>")
                    .append("<td>").append(f.getAccesos() != null ? f.getAccesos() : 0).append("</td>")
                    .append("</tr>");
        }
        html.append("</tbody></table>");
    }

    private void renderizarTablaResto(
            StringBuilder html, String titulo, List<LineaOrdenDeMeritoDTO> filas) {
        html.append("<h2>").append(esc(titulo)).append("</h2>");
        if (filas == null || filas.isEmpty()) {
            html.append("<p>Sin candidatos en esta categoría.</p>");
            return;
        }
        html.append("<table><thead><tr>")
                .append("<th>Estado</th><th>Eval.</th><th>Tipo Doc</th><th>Nro Doc</th>")
                .append("<th>Apellido y Nombre</th><th>Inicio</th><th>Último Ingreso</th><th>Accesos</th>")
                .append("</tr></thead><tbody>");
        for (LineaOrdenDeMeritoDTO f : filas) {
            html.append("<tr>")
                    .append("<td>").append(esc(f.getEstadoFinal())).append("</td>")
                    .append("<td>#").append(f.getNroEvaluacion() != null ? f.getNroEvaluacion() : "-").append("</td>")
                    .append("<td>").append(esc(f.getTipoDocumento())).append("</td>")
                    .append("<td>").append(esc(f.getNroDocumento())).append("</td>")
                    .append("<td>").append(esc(f.getApellidoCandidato())).append(", ").append(esc(f.getNombreCandidato())).append("</td>")
                    .append("<td>").append(f.getFechaInicio() != null ? f.getFechaInicio().format(FMT_FECHA_HORA) : "-").append("</td>")
                    .append("<td>").append(f.getFechaUltimoIngreso() != null ? f.getFechaUltimoIngreso().format(FMT_FECHA_HORA) : "-").append("</td>")
                    .append("<td>").append(f.getAccesos() != null ? f.getAccesos() : 0).append("</td>")
                    .append("</tr>");
        }
        html.append("</tbody></table>");
    }

    private String esc(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
