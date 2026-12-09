package com.vetsanmarcos.controller;

import com.vetsanmarcos.dto.AuthResponse;
import com.vetsanmarcos.dto.LoginRequest;
import com.vetsanmarcos.dto.RegistroRequest;
import com.vetsanmarcos.entity.Rol;
import com.vetsanmarcos.entity.RefreshToken;
import com.vetsanmarcos.entity.Usuario;
import com.vetsanmarcos.repository.RefreshTokenRepository;
import com.vetsanmarcos.repository.UsuarioRepository;
import com.vetsanmarcos.security.JwtService;
import io.jsonwebtoken.JwtException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.HexFormat;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación", description = "Login, registro, refresh token y usuario actual")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserDetailsService userDetailsService;
    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${app.jwt.expiration-ms}")
    private long accessExpirationMs;

    @Value("${app.jwt.refresh-expiration-ms:604800000}")
    private long refreshExpirationMs;

    @Operation(summary = "Iniciar sesión", description = "Devuelve el accessToken en JSON y establece el refreshToken en una cookie HttpOnly")
    @ApiResponse(responseCode = "200", description = "Login exitoso")
    @ApiResponse(responseCode = "401", description = "Credenciales inválidas o cuenta bloqueada")
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        Usuario usuario = usuarioRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas"));

        if (Boolean.TRUE.equals(usuario.getBloqueado())) {
            return ResponseEntity.status(401).body(Map.of("error", "Cuenta bloqueada. Contacte al administrador."));
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));
        } catch (BadCredentialsException e) {
            usuario.setIntentosFallidos(usuario.getIntentosFallidos() + 1);
            if (usuario.getIntentosFallidos() >= 3) {
                usuario.setBloqueado(true);
            }
            usuarioRepository.save(usuario);
            return ResponseEntity.status(401).body(Map.of("error", "Credenciales inválidas"));
        }

        usuario.setIntentosFallidos(0);
        usuarioRepository.save(usuario);

        UserDetails userDetails = userDetailsService.loadUserByUsername(usuario.getEmail());
        String accessToken = jwtService.generateToken(userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        return ResponseEntity.ok(crearSesion(usuario, accessToken, refreshToken, servletRequest, servletResponse));
    }

    @Operation(summary = "Renovar access token", description = "Usa la cookie HttpOnly de refresh (o un refreshToken en el cuerpo opcional) para emitir un nuevo accessToken y rotar la cookie")
    @Transactional
    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(
            @RequestBody(required = false) Map<String, String> body,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        String refreshToken = leerCookie(servletRequest, "refreshToken");
        if ((refreshToken == null || refreshToken.isBlank()) && body != null) {
            refreshToken = body.get("refreshToken");
        }
        if (refreshToken == null || refreshToken.isBlank()) {
            limpiarCookie(servletRequest, servletResponse);
            return ResponseEntity.status(401).body(Map.of("error", "Sesión vencida o refresh token ausente"));
        }
        try {
            if (!jwtService.isRefreshToken(refreshToken) || jwtService.isTokenExpired(refreshToken)) {
                refreshTokenRepository.deleteByTokenHash(hash(refreshToken));
                limpiarCookie(servletRequest, servletResponse);
                return ResponseEntity.status(401).body(Map.of("error", "Refresh token inválido o expirado"));
            }
            RefreshToken registrado = refreshTokenRepository.findByTokenHash(hash(refreshToken)).orElse(null);
            if (registrado == null || !registrado.getExpiresAt().isAfter(Instant.now())) {
                limpiarCookie(servletRequest, servletResponse);
                return ResponseEntity.status(401).body(Map.of("error", "Refresh token revocado o expirado"));
            }
            String email = jwtService.extractUsername(refreshToken);
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);
            if (!jwtService.isTokenValid(refreshToken, userDetails)) {
                limpiarCookie(servletRequest, servletResponse);
                return ResponseEntity.status(401).body(Map.of("error", "Refresh token inválido"));
            }
            Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow();
            if (!Boolean.TRUE.equals(usuario.getActivo()) || Boolean.TRUE.equals(usuario.getBloqueado())) {
                refreshTokenRepository.deleteByTokenHash(hash(refreshToken));
                limpiarCookie(servletRequest, servletResponse);
                return ResponseEntity.status(401).body(Map.of("error", "La cuenta no está habilitada"));
            }
            refreshTokenRepository.delete(registrado);
            String newAccess = jwtService.generateToken(userDetails);
            String newRefresh = jwtService.generateRefreshToken(userDetails);
            return ResponseEntity.ok(crearSesion(usuario, newAccess, newRefresh, servletRequest, servletResponse));
        } catch (JwtException | IllegalArgumentException e) {
            limpiarCookie(servletRequest, servletResponse);
            return ResponseEntity.status(401).body(Map.of("error", "No se pudo renovar el token"));
        }
    }

    @Transactional
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = leerCookie(request, "refreshToken");
        if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokenRepository.deleteByTokenHash(hash(refreshToken));
        }
        limpiarCookie(request, response);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Registrar cliente", description = "Siempre crea rol CLIENTE. Valida edad >= 14 y email @duoc.cl")
    @PostMapping("/register")
    @Transactional
    public ResponseEntity<?> register(
            @Valid @RequestBody RegistroRequest req,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        if (usuarioRepository.existsByEmail(req.getEmail())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email ya registrado"));
        }
        int edad = Period.between(req.getFechaNacimiento(), LocalDate.now()).getYears();
        if (edad < 14) {
            return ResponseEntity.badRequest().body(Map.of("error", "Debes tener al menos 14 años"));
        }
        Usuario nuevo = Usuario.builder()
                .nombre(req.getNombre())
                .apellido(req.getApellido())
                .genero(req.getGenero())
                .email(req.getEmail())
                .password(passwordEncoder.encode(req.getPassword()))
                .rol(Rol.CLIENTE)
                .fechaNacimiento(req.getFechaNacimiento())
                .telefono(req.getTelefono())
                .direccion(req.getDireccion())
                .region(req.getRegion())
                .comuna(req.getComuna())
                .build();
        usuarioRepository.save(nuevo);
        UserDetails userDetails = userDetailsService.loadUserByUsername(nuevo.getEmail());
        String accessToken = jwtService.generateToken(userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails);
        return ResponseEntity.status(201)
                .body(crearSesion(nuevo, accessToken, refreshToken, servletRequest, servletResponse));
    }

    @Operation(summary = "Usuario autenticado")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(401).body(Map.of("error", "No autenticado"));
        }
        Usuario u = usuarioRepository.findByEmail(authentication.getName()).orElseThrow();
        return ResponseEntity.ok(Map.ofEntries(
                Map.entry("id", u.getId()),
                Map.entry("nombre", u.getNombre()),
                Map.entry("apellido", u.getApellido() != null ? u.getApellido() : ""),
                Map.entry("email", u.getEmail()),
                Map.entry("rol", u.getRol()),
                Map.entry("fechaNacimiento", u.getFechaNacimiento() != null ? u.getFechaNacimiento().toString() : ""),
                Map.entry("genero", u.getGenero() != null ? u.getGenero() : "Prefiero no decirlo"),
                Map.entry("telefono", u.getTelefono() != null ? u.getTelefono() : ""),
                Map.entry("direccion", u.getDireccion() != null ? u.getDireccion() : ""),
                Map.entry("region", u.getRegion() != null ? u.getRegion() : ""),
                Map.entry("comuna", u.getComuna() != null ? u.getComuna() : ""),
                Map.entry("activo", u.getActivo()),
                Map.entry("bloqueado", u.getBloqueado())
        ));
    }

    private AuthResponse crearSesion(
            Usuario usuario,
            String accessToken,
            String refreshToken,
            HttpServletRequest request,
            HttpServletResponse response) {
        refreshTokenRepository.save(RefreshToken.builder()
                .tokenHash(hash(refreshToken))
                .usuario(usuario)
                .expiresAt(Instant.now().plusMillis(refreshExpirationMs))
                .build());
        ResponseCookie cookie = ResponseCookie.from("refreshToken", refreshToken)
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(Duration.ofMillis(refreshExpirationMs))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(null)
                .tokenType("Bearer")
                .expiresIn(accessExpirationMs)
                .id(usuario.getId())
                .nombre(usuario.getNombre())
                .email(usuario.getEmail())
                .rol(usuario.getRol())
                .build();
    }

    private String leerCookie(HttpServletRequest request, String nombre) {
        if (request.getCookies() == null) return null;
        for (jakarta.servlet.http.Cookie cookie : request.getCookies()) {
            if (nombre.equals(cookie.getName())) return cookie.getValue();
        }
        return null;
    }

    private void limpiarCookie(HttpServletRequest request, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from("refreshToken", "")
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no está disponible", e);
        }
    }
}
