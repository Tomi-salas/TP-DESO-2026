package com.deso.api.opcionrespuesta;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OpcionRespuestaRequestDTO {

    @NotBlank(message = "El nombre de la opcion de respuesta es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    private String nombre;

    @NotBlank(message = "La descripcion de la opcion de respuesta es obligatoria")
    @Size(max = 500, message = "La descripcion no puede superar los 500 caracteres")
    private String descripcion;

    @NotNull(message = "Debe indicar la lista de items")
    @Size(min = 2, message = "La opcion de respuesta debe tener al menos 2 items")
    @Builder.Default
    private List<@NotNull(message = "Cada item de respuesta es obligatorio") @Valid ItemOpcionDTO> items =
            new ArrayList<>();
}