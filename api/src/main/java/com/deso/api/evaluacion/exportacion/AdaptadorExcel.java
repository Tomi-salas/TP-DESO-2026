package com.deso.api.evaluacion.exportacion;

import com.deso.api.evaluacion.dto.ClavesCandidatoDTO;
import com.deso.api.excepciones.ReglaNegocioException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.stereotype.Component;

/**
 * Implementación concreta del Patrón Adapter que adapta Apache POI ({@link HSSFWorkbook})
 * a la interfaz de dominio {@link Exportable} para generar archivos {@code .xls} en CU25.
 */
@Component
public class AdaptadorExcel implements Exportable {

    private static final String[] ENCABEZADOS = {
            "Apellido",
            "Nombre",
            "Tipo documento",
            "Nro documento",
            "Nro candidato",
            "Clave de ingreso"
    };

    @Override
    public byte[] exportarListaCandidatos(List<ClavesCandidatoDTO> datos) {
        validarDatos(datos);
        try (Workbook workbook = crearWorkbook(datos);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            workbook.write(baos);
            return baos.toByteArray();
        } catch (IOException ex) {
            throw new ReglaNegocioException(
                    "No se pudo generar el archivo Excel de candidatos: " + ex.getMessage());
        }
    }

    @Override
    public void exportarListaCandidatos(List<ClavesCandidatoDTO> datos, String ruta) {
        validarDatos(datos);
        if (ruta == null || ruta.isBlank()) {
            throw new ReglaNegocioException("La ruta de destino del archivo Excel es obligatoria");
        }
        Path destino = Path.of(ruta.trim());
        try {
            if (destino.getParent() != null) {
                Files.createDirectories(destino.getParent());
            }
            try (Workbook workbook = crearWorkbook(datos);
                 OutputStream os = Files.newOutputStream(destino)) {
                workbook.write(os);
            }
        } catch (IOException ex) {
            throw new ReglaNegocioException(
                    "No se pudo guardar el archivo Excel en la ruta indicada: " + ex.getMessage());
        }
    }

    private void validarDatos(List<ClavesCandidatoDTO> datos) {
        if (datos == null || datos.isEmpty()) {
            throw new ReglaNegocioException(
                    "No hay candidatos con claves para exportar a Excel");
        }
    }

    private Workbook crearWorkbook(List<ClavesCandidatoDTO> datos) {
        Workbook workbook = new HSSFWorkbook();
        Sheet sheet = workbook.createSheet("Candidatos y Claves");

        CellStyle estiloEncabezado = workbook.createCellStyle();
        Font fuenteEncabezado = workbook.createFont();
        fuenteEncabezado.setBold(true);
        fuenteEncabezado.setColor(IndexedColors.WHITE.getIndex());
        estiloEncabezado.setFont(fuenteEncabezado);
        estiloEncabezado.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        estiloEncabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        estiloEncabezado.setBorderBottom(BorderStyle.THIN);

        Row filaEncabezado = sheet.createRow(0);
        for (int col = 0; col < ENCABEZADOS.length; col++) {
            Cell celda = filaEncabezado.createCell(col);
            celda.setCellValue(ENCABEZADOS[col]);
            celda.setCellStyle(estiloEncabezado);
        }

        int nroFila = 1;
        for (ClavesCandidatoDTO item : datos) {
            Row fila = sheet.createRow(nroFila++);
            fila.createCell(0).setCellValue(valorSeguro(item.getApellido()));
            fila.createCell(1).setCellValue(valorSeguro(item.getNombre()));
            fila.createCell(2).setCellValue(valorSeguro(item.getTipoDocumento()));
            fila.createCell(3).setCellValue(valorSeguro(item.getNroDocumento()));
            fila.createCell(4).setCellValue(
                    item.getNroCandidato() != null ? item.getNroCandidato() : 0);
            fila.createCell(5).setCellValue(valorSeguro(item.getClaveAcceso()));
        }

        for (int col = 0; col < ENCABEZADOS.length; col++) {
            sheet.autoSizeColumn(col);
        }

        return workbook;
    }

    private String valorSeguro(String texto) {
        return texto != null ? texto : "";
    }
}
