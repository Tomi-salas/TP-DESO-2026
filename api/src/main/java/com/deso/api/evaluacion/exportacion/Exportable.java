package com.deso.api.evaluacion.exportacion;

import com.deso.api.evaluacion.dto.ClavesCandidatoDTO;
import java.util.List;

/**
 * Interfaz objetivo del Patrón Adapter para exportar la lista de candidatos evaluados con sus claves (CU25).
 * Desacopla la lógica de negocio de la biblioteca concreta de generación de planillas (Apache POI).
 */
public interface Exportable {

    /**
     * Genera los bytes de la planilla Excel (.xls) para su descarga vía HTTP.
     *
     * @param datos lista de candidatos con sus claves de acceso
     * @return contenido binario del archivo Excel (.xls)
     */
    byte[] exportarListaCandidatos(List<ClavesCandidatoDTO> datos);

    /**
     * Exporta la planilla Excel (.xls) escribiéndola directamente en una ruta del sistema de archivos
     * (firma original del Diagrama de Clases).
     *
     * @param datos lista de candidatos con sus claves de acceso
     * @param ruta ruta destino del archivo .xls
     */
    void exportarListaCandidatos(List<ClavesCandidatoDTO> datos, String ruta);
}
