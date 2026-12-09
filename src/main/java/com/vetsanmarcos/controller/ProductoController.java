package com.vetsanmarcos.controller;

import com.vetsanmarcos.dto.ProductoRequest;
import com.vetsanmarcos.dto.StockRequest;
import com.vetsanmarcos.entity.Producto;
import com.vetsanmarcos.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/productos")
@RequiredArgsConstructor
@Tag(name = "Productos", description = "Gestión del catálogo de productos de la tienda veterinaria")
public class ProductoController {

    private final ProductoService productoService;

    @Operation(summary = "Listar productos", description = "Listado paginado con filtros. Endpoint público.")
    @ApiResponses({ @ApiResponse(responseCode = "200", description = "Listado obtenido") })
    @GetMapping
    public ResponseEntity<Page<Producto>> listar(
            @Parameter(description = "ID de categoría") @RequestParam(required = false) Long categoriaId,
            @Parameter(description = "Texto de búsqueda") @RequestParam(required = false) String busqueda,
            @Parameter(description = "Precio máximo") @RequestParam(required = false) BigDecimal precioMax,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(
                productoService.listar(categoriaId, busqueda, precioMax, PageRequest.of(page, size)));
    }

    @Operation(summary = "Detalle de producto")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Producto encontrado"),
        @ApiResponse(responseCode = "404", description = "No encontrado")
    })
    @GetMapping("/{id}")
    public ResponseEntity<?> detalle(@PathVariable Long id) {
        return productoService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Crear producto", description = "Solo ADMIN")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<?> crear(@Valid @RequestBody ProductoRequest req) {
        return ResponseEntity.status(201).body(productoService.crear(req));
    }

    @Operation(summary = "Actualizar producto", description = "Solo ADMIN")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest req) {
        return productoService.actualizar(id, req)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Actualizar stock", description = "ADMIN y VENDEDOR")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR')")
    @PatchMapping("/{id}/stock")
    public ResponseEntity<?> actualizarStock(@PathVariable Long id, @jakarta.validation.Valid @RequestBody StockRequest body) {
        return productoService.actualizarStock(id, body.getStock())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Eliminar producto", description = "Solo ADMIN")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {
        return productoService.desactivar(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
