package com.vetsanmarcos.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class ItemBoletaRequest {
    @NotNull
    @Positive
    private Long productoId;

    @NotNull
    @Positive
    private Integer cantidad;
}
