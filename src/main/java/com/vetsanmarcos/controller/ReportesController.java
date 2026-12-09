package com.vetsanmarcos.controller;

import com.vetsanmarcos.entity.Boleta;
import com.vetsanmarcos.repository.BoletaRepository;
import com.vetsanmarcos.repository.ProductoRepository;
import com.vetsanmarcos.repository.UsuarioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/v1/reportes")
@RequiredArgsConstructor
@Tag(name = "Reportes", description = "Dashboard e indicadores administrativos")
@SecurityRequirement(name = "bearerAuth")
public class ReportesController {

    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("yyyy-MM");
    private final BoletaRepository boletaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    @Operation(summary = "Dashboard administrativo",
            description = "Indicadores calculados desde las compras persistidas. Periodo: semana|mes|anio|todo")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping({"/dashboard", "/resumen"})
    public ResponseEntity<?> dashboard(@RequestParam(defaultValue = "mes") String periodo) {
        LocalDate hoy = LocalDate.now();
        String normalizado = periodo.toLowerCase(Locale.ROOT);
        LocalDateTime desde;
        LocalDateTime hasta = LocalDateTime.of(hoy, LocalTime.MAX);
        switch (normalizado) {
            case "semana" -> desde = hoy.minusDays(6).atStartOfDay();
            case "anio", "año" -> desde = hoy.withDayOfYear(1).atStartOfDay();
            case "todo" -> desde = LocalDate.of(2000, 1, 1).atStartOfDay();
            case "mes" -> desde = hoy.minusDays(29).atStartOfDay();
            default -> {
                return ResponseEntity.badRequest().body(Map.of("error", "Periodo inválido. Use semana, mes, anio o todo"));
            }
        }

        long operaciones = boletaRepository.countByFechaBetween(desde, hasta);
        long pagadas = boletaRepository.countByEstadoAndFechaBetween("PAGADA", desde, hasta);
        long rechazadas = boletaRepository.countByEstadoAndFechaBetween("RECHAZADA", desde, hasta);
        long canceladas = boletaRepository.countByEstadoAndFechaBetween("CANCELADA", desde, hasta);
        BigDecimal monto = boletaRepository.sumTotalBetween(desde, hasta);
        Long unidades = boletaRepository.sumUnidadesVendidas(desde, hasta);

        List<Map<String, Object>> topProductos = new ArrayList<>();
        for (Object[] row : boletaRepository.topProductos(desde, hasta).stream().limit(5).toList()) {
            Map<String, Object> producto = new LinkedHashMap<>();
            producto.put("idProducto", row[0]);
            producto.put("nombre", row[1]);
            producto.put("unidades", row[2]);
            producto.put("ingresos", row[3]);
            topProductos.add(producto);
        }

        List<Map<String, Object>> ventasPorCategoria = new ArrayList<>();
        for (Object[] row : boletaRepository.ventasPorCategoria(desde, hasta)) {
            ventasPorCategoria.add(Map.of(
                    "categoria", row[0] == null ? "Sin categoría" : row[0],
                    "monto", row[1]));
        }

        BigDecimal totalVendido = monto != null ? monto : BigDecimal.ZERO;
        BigDecimal ticketPromedio = pagadas == 0 ? BigDecimal.ZERO
                : totalVendido.divide(BigDecimal.valueOf(pagadas), 2, RoundingMode.HALF_UP);

        Map<String, Object> inventario = Map.of(
                "totalProductos", productoRepository.count(),
                "stockCritico", productoRepository.countStockCritico(),
                "enOferta", productoRepository.countByDescuentoGreaterThan(BigDecimal.ZERO));
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("periodo", normalizado);
        respuesta.put("desde", desde.toString());
        respuesta.put("hasta", hasta.toString());
        respuesta.put("totalOperaciones", operaciones);
        respuesta.put("operacionesPagadas", pagadas);
        respuesta.put("operacionesRechazadas", rechazadas);
        respuesta.put("operacionesCanceladas", canceladas);
        respuesta.put("montoTotal", totalVendido);
        respuesta.put("unidadesVendidas", unidades != null ? unidades : 0);
        respuesta.put("ticketPromedio", ticketPromedio);
        respuesta.put("topProductos", topProductos);
        respuesta.put("ventasPorCategoria", ventasPorCategoria);
        respuesta.put("serie", crearSerie(boletaRepository.findByFechaBetweenOrderByFechaAsc(desde, hasta), normalizado, hoy));
        respuesta.put("inventario", inventario);
        respuesta.put("totalUsuarios", usuarioRepository.count());
        return ResponseEntity.ok(respuesta);
    }

    private List<Map<String, Object>> crearSerie(List<Boleta> boletas, String periodo, LocalDate hoy) {
        Map<String, Map<String, Object>> serie = new LinkedHashMap<>();
        if ("semana".equals(periodo)) {
            for (int i = 6; i >= 0; i--) {
                LocalDate dia = hoy.minusDays(i);
                String key = dia.toString();
                serie.put(key, puntoSerie(dia.format(DateTimeFormatter.ofPattern("dd/MM"))));
            }
        } else {
            YearMonth inicio = "todo".equals(periodo)
                    ? YearMonth.of(2000, 1)
                    : ("anio".equals(periodo) || "año".equals(periodo)
                        ? YearMonth.from(hoy.withDayOfYear(1))
                        : YearMonth.from(hoy.minusDays(29)));
            YearMonth fin = YearMonth.from(hoy);
            for (YearMonth mes = inicio; !mes.isAfter(fin); mes = mes.plusMonths(1)) {
                serie.put(mes.toString(), puntoSerie(mes.format(MES)));
            }
        }

        for (Boleta boleta : boletas) {
            if (!"PAGADA".equals(boleta.getEstado())) continue;
            String key = "semana".equals(periodo)
                    ? boleta.getFecha().toLocalDate().toString()
                    : YearMonth.from(boleta.getFecha()).toString();
            Map<String, Object> punto = serie.get(key);
            if (punto == null) continue;
            punto.put("operaciones", (Long) punto.get("operaciones") + 1);
            BigDecimal importe = (BigDecimal) punto.get("monto");
            punto.put("monto", importe.add(boleta.getTotal()));
        }
        return new ArrayList<>(serie.values());
    }

    private Map<String, Object> puntoSerie(String etiqueta) {
        Map<String, Object> punto = new LinkedHashMap<>();
        punto.put("etiqueta", etiqueta);
        punto.put("operaciones", 0L);
        punto.put("monto", BigDecimal.ZERO);
        return punto;
    }
}
