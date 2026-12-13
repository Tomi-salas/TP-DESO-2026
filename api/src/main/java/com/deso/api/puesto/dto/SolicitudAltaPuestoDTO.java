package com.deso.api.puesto.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Datos de entrada para el alta de un puesto o función (CU09).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SolicitudAltaPuestoDTO {

    @NotNull(message = "El código del puesto es obligatorio")
    @Positive(message = "El código del puesto debe ser un número positivo")
    private Integer codigo;

    @NotBlank(message = "El nombre del puesto es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    private String nombre;

    @NotBlank(message = "El nombre de la empresa es obligatorio")
    @Size(max = 100, message = "El nombre de la empresa no puede superar los 100 caracteres")
    private String nombreEmpresa;

    @NotBlank(message = "La descripción del puesto es obligatoria")
    @Size(max = 500, message = "La descripción no puede superar los 500 caracteres")
    private String descripcion;

    @NotEmpty(message = "Debe asignar al menos una competencia al puesto")
    @Valid
    private List<CompetenciaPuestoSolicitudDTO> competencias;

    private Integer idUsuario;
}