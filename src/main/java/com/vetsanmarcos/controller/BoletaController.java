package com.vetsanmarcos.controller;

import com.vetsanmarcos.dto.CrearBoletaRequest;
import com.vetsanmarcos.entity.*;
import com.vetsanmarcos.repository.BoletaRepository;
import com.vetsanmarcos.repository.UsuarioRepository;
import com.vetsanmarcos.service.BoletaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/compras")
@RequiredArgsConstructor
@Tag(name = "Boletas", description = "Órdenes de compra / boletas")
@SecurityRequirement(name = "bearerAuth")
public class BoletaController {

    private final BoletaRepository boletaRepository;
    private final UsuarioRepository usuarioRepository;
    private final BoletaService boletaService;

    @Operation(summary = "Listar boletas", description = "ADMIN/VENDEDOR ven todas; CLIENTE solo las propias")
    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR','CLIENTE')")
    @GetMapping
    public ResponseEntity<?> listar(@RequestParam(required = false) Long usuarioId, Authentication auth) {
        Usuario actual = usuarioRepository.findByEmail(auth.getName()).orElseThrow();
        if (actual.getRol() == Rol.CLIENTE) {
            return ResponseEntity.ok(boletaRepository.findByUsuarioIdOrderByFechaDesc(actual.getId()));
        }
        if (usuarioId != null) {
            return ResponseEntity.ok(boletaRepository.findByUsuarioIdOrderByFechaDesc(usuarioId));
        }
        return ResponseEntity.ok(boletaRepository.findAll());
    }

    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR','CLIENTE')")
    @GetMapping("/mis")
    public ResponseEntity<?> misBoletas(Authentication auth) {
        Usuario actual = usuarioRepository.findByEmail(auth.getName()).orElseThrow();
        return ResponseEntity.ok(boletaRepository.findByUsuarioIdOrderByFechaDesc(actual.getId()));
    }

    @Operation(summary = "Detalle de boleta")
    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR','CLIENTE')")
    @GetMapping("/{id}")
    public ResponseEntity<?> detalle(@PathVariable Long id, Authentication auth) {
        return boletaRepository.findById(id)
                .map(b -> {
                    Usuario actual = usuarioRepository.findByEmail(auth.getName()).orElseThrow();
                    if (actual.getRol() == Rol.CLIENTE && !b.getUsuario().getId().equals(actual.getId())) {
                        return ResponseEntity.status(403).body(Map.of("error", "No autorizado"));
                    }
                    return ResponseEntity.ok(b);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Crear boleta (checkout)", description = "Descuenta stock y genera número de boleta")
    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR','CLIENTE')")
    @PostMapping
    public ResponseEntity<?> crear(@jakarta.validation.Valid @RequestBody CrearBoletaRequest req, Authentication auth) {
        return ResponseEntity.status(201).body(boletaService.crear(req, auth.getName()));
    }

    @Operation(summary = "Cambiar estado de boleta")
    @PreAuthorize("hasRole('ADMIN')")
    @RequestMapping(path = "/{id}/estado", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ResponseEntity<?> cambiarEstado(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String estado = body.get("estado");
        if (estado == null || !List.of("PAGADA", "RECHAZADA", "CANCELADA", "ENVIADA", "ENTREGADA").contains(estado)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Estado de boleta inválido"));
        }
        return boletaService.cambiarEstado(id, estado)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

}
