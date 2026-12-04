package com.vetsanmarcos.service;

import com.vetsanmarcos.dto.CrearBoletaRequest;
import com.vetsanmarcos.dto.ItemBoletaRequest;
import com.vetsanmarcos.entity.*;
import com.vetsanmarcos.repository.BoletaRepository;
import com.vetsanmarcos.repository.ProductoRepository;
import com.vetsanmarcos.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BoletaService {

    private final BoletaRepository boletaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional
    public Boleta crear(CrearBoletaRequest request, String emailUsuario) {
        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new IllegalArgumentException("Usuario autenticado no encontrado"));
        Map<Long, Integer> cantidadesSolicitadas = new HashMap<>();
        for (ItemBoletaRequest item : request.getItems()) {
            cantidadesSolicitadas.merge(item.getProductoId(), item.getCantidad(), Integer::sum);
        }

        Map<Long, Producto> productos = new HashMap<>();
        for (Map.Entry<Long, Integer> entrada : cantidadesSolicitadas.entrySet()) {
            Producto producto = productoRepository.findByIdForUpdate(entrada.getKey())
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + entrada.getKey()));
            if (producto.getStock() < entrada.getValue()) {
                throw new IllegalArgumentException("Stock insuficiente para: " + producto.getNombre());
            }
            productos.put(entrada.getKey(), producto);
        }

        boolean pagoAprobado = !Boolean.FALSE.equals(request.getPagoAprobado());
        Boleta boleta = Boleta.builder()
                .numero("BOL-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                        + "-" + UUID.randomUUID().toString().substring(0, 6))
                .fecha(LocalDateTime.now())
                .estado(pagoAprobado ? "PAGADA" : "RECHAZADA")
                .usuario(usuario)
                .direccionEnvio(request.getDireccionEnvio())
                .metodoPago(request.getMetodoPago() != null ? request.getMetodoPago() : "SIMULADO")
                .detalles(new ArrayList<>())
                .build();

        BigDecimal total = BigDecimal.ZERO;
        for (ItemBoletaRequest item : request.getItems()) {
            Producto producto = productos.get(item.getProductoId());
            BigDecimal precioUnitario = producto.getPrecio();
            if (producto.getDescuento() != null && producto.getDescuento().compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal factor = BigDecimal.ONE.subtract(
                        producto.getDescuento().divide(new BigDecimal("100")));
                precioUnitario = precioUnitario.multiply(factor);
            }
            BigDecimal subtotal = precioUnitario.multiply(BigDecimal.valueOf(item.getCantidad()));
            total = total.add(subtotal);
            boleta.getDetalles().add(DetalleBoleta.builder()
                    .boleta(boleta)
                    .producto(producto)
                    .cantidad(item.getCantidad())
                    .precioUnitario(precioUnitario)
                    .subtotal(subtotal)
                    .build());
        }

        if (pagoAprobado) {
            cantidadesSolicitadas.forEach((id, cantidad) -> {
                Producto producto = productos.get(id);
                producto.setStock(producto.getStock() - cantidad);
            });
        }
        boleta.setTotal(total);
        return boletaRepository.save(boleta);
    }

    @Transactional
    public Optional<Boleta> cambiarEstado(Long id, String nuevoEstado) {
        return boletaRepository.findById(id).map(boleta -> {
            List<String> transiciones = switch (boleta.getEstado()) {
                case "PAGADA" -> List.of("ENVIADA", "CANCELADA");
                case "ENVIADA" -> List.of("ENTREGADA", "CANCELADA");
                default -> List.of();
            };
            if (!transiciones.contains(nuevoEstado)) {
                throw new IllegalArgumentException("La transición de estado no está permitida");
            }
            if ("CANCELADA".equals(nuevoEstado)) {
                boleta.getDetalles().forEach(detalle -> {
                    Producto producto = productoRepository.findByIdForUpdate(detalle.getProducto().getId())
                            .orElseThrow(() -> new IllegalArgumentException("Producto de la boleta no encontrado"));
                    producto.setStock(producto.getStock() + detalle.getCantidad());
                });
            }
            boleta.setEstado(nuevoEstado);
            return boletaRepository.save(boleta);
        });
    }
}
