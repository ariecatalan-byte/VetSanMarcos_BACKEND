package com.vetsanmarcos.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class CrearBoletaRequest {
    @NotEmpty
    @Valid
    private List<ItemBoletaRequest> items;

    private String direccionEnvio;
    private String metodoPago;
    private Boolean pagoAprobado;
}
