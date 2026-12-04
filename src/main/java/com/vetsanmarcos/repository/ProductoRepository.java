package com.vetsanmarcos.repository;

import com.vetsanmarcos.entity.Producto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    long countByDescuentoGreaterThan(java.math.BigDecimal descuento);

    @Query("SELECT COUNT(p) FROM Producto p WHERE p.stock <= p.stockCritico AND p.activo = true")
    long countStockCritico();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Producto p WHERE p.id = :id")
    Optional<Producto> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT p FROM Producto p
        WHERE p.activo = true
          AND (:categoriaId IS NULL OR p.categoria.id = :categoriaId)
          AND (:busqueda IS NULL OR LOWER(p.nombre) LIKE LOWER(CONCAT('%', :busqueda, '%'))
               OR LOWER(p.descripcion) LIKE LOWER(CONCAT('%', :busqueda, '%')))
          AND (:precioMax IS NULL OR p.precio <= :precioMax)
        """)
    Page<Producto> buscar(
            @Param("categoriaId") Long categoriaId,
            @Param("busqueda") String busqueda,
            @Param("precioMax") java.math.BigDecimal precioMax,
            Pageable pageable);
}
