package com.vetsanmarcos.controller;

import com.vetsanmarcos.entity.Rol;
import com.vetsanmarcos.entity.Usuario;
import com.vetsanmarcos.repository.UsuarioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuarios", description = "Gestión de usuarios (solo ADMIN)")
@SecurityRequirement(name = "bearerAuth")
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Operation(summary = "Consultar perfil autenticado")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/me")
    public ResponseEntity<?> miPerfil(Authentication authentication) {
        return usuarioRepository.findByEmail(authentication.getName())
                .map(usuario -> ResponseEntity.ok(usuario))
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Actualizar perfil propio")
    @PreAuthorize("isAuthenticated()")
    @PutMapping("/me")
    public ResponseEntity<?> actualizarMiPerfil(Authentication authentication, @RequestBody Map<String, Object> body) {
        return usuarioRepository.findByEmail(authentication.getName())
                .map(usuario -> {
                    if (body.containsKey("nombre")) usuario.setNombre((String) body.get("nombre"));
                    if (body.containsKey("apellido")) usuario.setApellido((String) body.get("apellido"));
                    if (body.containsKey("genero")) usuario.setGenero((String) body.get("genero"));
                    if (body.containsKey("fechaNacimiento") && body.get("fechaNacimiento") != null
                            && !((String) body.get("fechaNacimiento")).isBlank()) {
                        usuario.setFechaNacimiento(LocalDate.parse((String) body.get("fechaNacimiento")));
                    }
                    if (body.containsKey("telefono")) usuario.setTelefono((String) body.get("telefono"));
                    if (body.containsKey("direccion")) usuario.setDireccion((String) body.get("direccion"));
                    if (body.containsKey("region")) usuario.setRegion((String) body.get("region"));
                    if (body.containsKey("comuna")) usuario.setComuna((String) body.get("comuna"));
                    return ResponseEntity.ok(usuarioRepository.save(usuario));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Listar usuarios")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<Usuario>> listar() {
        return ResponseEntity.ok(usuarioRepository.findAll());
    }

    @Operation(summary = "Detalle de usuario")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<?> detalle(@PathVariable Long id) {
        return usuarioRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Crear usuario (admin puede asignar cualquier rol)")
    @PreAuthorize("hasAnyRole('ADMIN','VENDEDOR')")
    @PostMapping
    public ResponseEntity<?> crear(@RequestBody Map<String, Object> body, Authentication authentication) {
        String email = (String) body.get("email");
        String password = (String) body.get("password");
        String nombre = (String) body.get("nombre");
        if (email == null || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || password == null || password.length() < 8
                || nombre == null || nombre.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Nombre, correo válido y contraseña de al menos 8 caracteres son obligatorios"));
        }
        if (usuarioRepository.existsByEmail(email)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email ya registrado"));
        }
        Rol rol = parseRol((String) body.getOrDefault("rol", "CLIENTE"));
        if (authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_VENDEDOR"))
                && rol != Rol.CLIENTE) {
            return ResponseEntity.status(403).body(Map.of("error", "El vendedor solo puede crear clientes"));
        }
        Usuario u = Usuario.builder()
                .nombre(nombre)
                .apellido((String) body.get("apellido"))
                .genero((String) body.get("genero"))
                .email(email)
                .password(passwordEncoder.encode(password))
                .rol(rol)
                .fechaNacimiento(parseFecha(body.get("fechaNacimiento")))
                .telefono((String) body.get("telefono"))
                .direccion((String) body.get("direccion"))
                .region((String) body.get("region"))
                .comuna((String) body.get("comuna"))
                .build();
        return ResponseEntity.status(201).body(usuarioRepository.save(u));
    }

    @Operation(summary = "Actualizar usuario")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return usuarioRepository.findById(id)
                .map(u -> {
                    if (body.containsKey("nombre")) u.setNombre((String) body.get("nombre"));
                    if (body.containsKey("apellido")) u.setApellido((String) body.get("apellido"));
                    if (body.containsKey("genero")) u.setGenero((String) body.get("genero"));
                    if (body.containsKey("fechaNacimiento") && body.get("fechaNacimiento") != null
                            && !((String) body.get("fechaNacimiento")).isBlank()) {
                        u.setFechaNacimiento(LocalDate.parse((String) body.get("fechaNacimiento")));
                    }
                    if (body.containsKey("telefono")) u.setTelefono((String) body.get("telefono"));
                    if (body.containsKey("direccion")) u.setDireccion((String) body.get("direccion"));
                    if (body.containsKey("region")) u.setRegion((String) body.get("region"));
                    if (body.containsKey("comuna")) u.setComuna((String) body.get("comuna"));
                    if (body.containsKey("rol")) u.setRol(parseRol((String) body.get("rol")));
                    if (body.containsKey("password") && body.get("password") != null
                            && !((String) body.get("password")).isBlank()) {
                        String password = (String) body.get("password");
                        if (password.length() < 8) {
                            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres");
                        }
                        u.setPassword(passwordEncoder.encode(password));
                    }
                    return ResponseEntity.ok(usuarioRepository.save(u));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Desactivar / eliminar usuario")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {
        return usuarioRepository.findById(id)
                .map(u -> {
                    u.setActivo(false);
                    usuarioRepository.save(u);
                    return ResponseEntity.noContent().build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Desbloquear cuenta bloqueada por intentos fallidos")
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/unlock")
    public ResponseEntity<?> desbloquear(@PathVariable Long id) {
        return usuarioRepository.findById(id)
                .map(u -> {
                    u.setBloqueado(false);
                    u.setIntentosFallidos(0);
                    return ResponseEntity.ok(usuarioRepository.save(u));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    private Rol parseRol(String valor) {
        return switch (valor.toLowerCase()) {
            case "admin", "administrador" -> Rol.ADMIN;
            case "vendedor" -> Rol.VENDEDOR;
            case "cliente" -> Rol.CLIENTE;
            default -> throw new IllegalArgumentException("Rol inválido");
        };
    }

    private LocalDate parseFecha(Object valor) {
        return valor instanceof String fecha && !fecha.isBlank() ? LocalDate.parse(fecha) : null;
    }
}
