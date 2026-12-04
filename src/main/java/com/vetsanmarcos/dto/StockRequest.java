package com.vetsanmarcos.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

@Data
public class StockRequest {
    @NotNull
    @PositiveOrZero
    private Integer stock;
}
