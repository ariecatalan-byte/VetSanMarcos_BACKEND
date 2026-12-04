package com.vetsanmarcos.repository;

import com.vetsanmarcos.entity.Boleta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface BoletaRepository extends JpaRepository<Boleta, Long> {
    Page<Boleta> findByUsuarioId(Long usuarioId, Pageable pageable);
    List<Boleta> findByUsuarioIdOrderByFechaDesc(Long usuarioId);
    boolean existsByNumero(String numero);

    long countByFechaBetween(LocalDateTime desde, LocalDateTime hasta);
    long countByEstadoAndFechaBetween(String estado, LocalDateTime desde, LocalDateTime hasta);
    List<Boleta> findByFechaBetweenOrderByFechaAsc(LocalDateTime desde, LocalDateTime hasta);
    List<Boleta> findByUsuarioIdAndFechaBetweenOrderByFechaDesc(Long usuarioId, LocalDateTime desde, LocalDateTime hasta);

    @Query("SELECT COALESCE(SUM(b.total), 0) FROM Boleta b WHERE b.estado = 'PAGADA' AND b.fecha BETWEEN :desde AND :hasta")
    BigDecimal sumTotalBetween(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("""
        SELECT d.producto.id, d.producto.nombre, SUM(d.cantidad), SUM(d.subtotal)
        FROM DetalleBoleta d
        WHERE d.boleta.estado = 'PAGADA' AND d.boleta.fecha BETWEEN :desde AND :hasta
        GROUP BY d.producto.id, d.producto.nombre
        ORDER BY SUM(d.cantidad) DESC
        """)
    List<Object[]> topProductos(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("SELECT COALESCE(SUM(d.cantidad), 0) FROM DetalleBoleta d WHERE d.boleta.estado = 'PAGADA' AND d.boleta.fecha BETWEEN :desde AND :hasta")
    Long sumUnidadesVendidas(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("""
        SELECT d.producto.categoria.nombre, SUM(d.subtotal)
        FROM DetalleBoleta d
        WHERE d.boleta.estado = 'PAGADA' AND d.boleta.fecha BETWEEN :desde AND :hasta
        GROUP BY d.producto.categoria.nombre
        ORDER BY SUM(d.subtotal) DESC
        """)
    List<Object[]> ventasPorCategoria(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
