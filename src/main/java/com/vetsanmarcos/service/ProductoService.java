package com.vetsanmarcos.service;

import com.vetsanmarcos.dto.ProductoRequest;
import com.vetsanmarcos.entity.Categoria;
import com.vetsanmarcos.entity.Producto;
import com.vetsanmarcos.repository.CategoriaRepository;
import com.vetsanmarcos.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    @Transactional(readOnly = true)
    public Page<Producto> listar(Long categoriaId, String busqueda, BigDecimal precioMax, PageRequest pagina) {
        return productoRepository.buscar(categoriaId, busqueda, precioMax, pagina);
    }

    @Transactional(readOnly = true)
    public Optional<Producto> buscarPorId(Long id) {
        return productoRepository.findById(id);
    }

    public Producto crear(ProductoRequest request) {
        Producto producto = mapear(request, new Producto());
        producto.setId(null);
        producto.setActivo(true);
        return productoRepository.save(producto);
    }

    public Optional<Producto> actualizar(Long id, ProductoRequest request) {
        return productoRepository.findById(id)
                .map(producto -> productoRepository.save(mapear(request, producto)));
    }

    public Optional<Producto> actualizarStock(Long id, Integer stock) {
        return productoRepository.findById(id)
                .map(producto -> {
                    producto.setStock(stock);
                    return productoRepository.save(producto);
                });
    }

    public boolean desactivar(Long id) {
        return productoRepository.findById(id)
                .map(producto -> {
                    producto.setActivo(false);
                    productoRepository.save(producto);
                    return true;
                })
                .orElse(false);
    }

    private Producto mapear(ProductoRequest request, Producto producto) {
        producto.setNombre(request.getNombre());
        producto.setDescripcion(request.getDescripcion());
        producto.setEspecie(request.getEspecie());
        producto.setPrecio(request.getPrecio());
        producto.setStock(request.getStock());
        producto.setStockCritico(request.getStockCritico() != null ? request.getStockCritico() : 5);
        producto.setImagenUrl(request.getImagenUrl());
        producto.setDescuento(request.getDescuento());
        if (request.getCategoriaId() != null) {
            Categoria categoria = categoriaRepository.findById(request.getCategoriaId())
                    .orElseThrow(() -> new IllegalArgumentException("La categoría no existe"));
            producto.setCategoria(categoria);
        } else {
            producto.setCategoria(null);
        }
        return producto;
    }
}
