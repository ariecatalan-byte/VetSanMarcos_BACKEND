package com.vetsanmarcos.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class ProductoRequest {

    @NotBlank(message = "El nombre del producto es obligatorio")
    @Size(max = 150, message = "El nombre no puede superar 150 caracteres")
    private String nombre;

    @Size(max = 1000, message = "La descripción no puede superar 1000 caracteres")
    private String descripcion;

    private String especie;

    @NotNull(message = "El precio es obligatorio")
    @Positive(message = "El precio debe ser mayor a 0")
    private BigDecimal precio;

    @NotNull(message = "El stock es obligatorio")
    @PositiveOrZero(message = "El stock no puede ser negativo")
    private Integer stock;

    @PositiveOrZero(message = "El stock crítico no puede ser negativo")
    private Integer stockCritico;

    private String imagenUrl;

    @DecimalMin(value = "0.0", inclusive = true, message = "El descuento no puede ser negativo")
    @DecimalMax(value = "100.0", inclusive = true, message = "El descuento no puede superar 100%")
    private BigDecimal descuento;

    private Long categoriaId;
}
