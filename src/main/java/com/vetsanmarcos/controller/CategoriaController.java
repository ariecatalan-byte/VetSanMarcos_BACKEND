package com.vetsanmarcos.controller;

import com.vetsanmarcos.entity.Categoria;
import com.vetsanmarcos.repository.CategoriaRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categorias")
@RequiredArgsConstructor
@Tag(name = "Categorías", description = "Gestión de categorías de productos")
public class CategoriaController {

    private final CategoriaRepository categoriaRepository;

    @Operation(summary = "Listar categorías", description = "Endpoint público")
    @GetMapping
    public ResponseEntity<List<Categoria>> listar() {
        return ResponseEntity.ok(categoriaRepository.findAll());
    }

    @Operation(summary = "Detalle de categoría")
    @GetMapping("/{id}")
    public ResponseEntity<?> detalle(@PathVariable Long id) {
        return categoriaRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Crear categoría")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<?> crear(@Valid @RequestBody CategoriaRequest req) {
        if (categoriaRepository.existsByNombreIgnoreCase(req.getNombre())) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", "Ya existe una categoría con ese nombre"));
        }
        Categoria c = Categoria.builder()
                .nombre(req.getNombre())
                .descripcion(req.getDescripcion())
                .build();
        return ResponseEntity.status(201).body(categoriaRepository.save(c));
    }

    @Operation(summary = "Actualizar categoría")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest req) {
        return categoriaRepository.findById(id)
                .map(c -> {
                    c.setNombre(req.getNombre());
                    c.setDescripcion(req.getDescripcion());
                    return ResponseEntity.ok(categoriaRepository.save(c));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Eliminar categoría")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {
        if (!categoriaRepository.existsById(id)) return ResponseEntity.notFound().build();
        categoriaRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @Data
    public static class CategoriaRequest {
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 80)
        private String nombre;
        @Size(max = 255)
        private String descripcion;
    }
}
