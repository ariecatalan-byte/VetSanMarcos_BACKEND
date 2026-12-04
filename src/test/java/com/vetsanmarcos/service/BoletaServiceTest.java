package com.vetsanmarcos.service;

import com.vetsanmarcos.dto.CrearBoletaRequest;
import com.vetsanmarcos.dto.ItemBoletaRequest;
import com.vetsanmarcos.entity.Producto;
import com.vetsanmarcos.entity.Rol;
import com.vetsanmarcos.entity.Usuario;
import com.vetsanmarcos.repository.BoletaRepository;
import com.vetsanmarcos.repository.ProductoRepository;
import com.vetsanmarcos.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BoletaServiceTest {

    private BoletaRepository boletaRepository;
    private ProductoRepository productoRepository;
    private UsuarioRepository usuarioRepository;
    private BoletaService boletaService;
    private Producto producto;

    @BeforeEach
    void setUp() {
        boletaRepository = mock(BoletaRepository.class);
        productoRepository = mock(ProductoRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        boletaService = new BoletaService(boletaRepository, productoRepository, usuarioRepository);
        producto = Producto.builder()
                .id(1L)
                .nombre("Alimento")
                .precio(new BigDecimal("1000"))
                .descuento(new BigDecimal("10"))
                .stock(5)
                .build();
        when(usuarioRepository.findByEmail("cliente@duoc.cl"))
                .thenReturn(Optional.of(Usuario.builder().id(1L).email("cliente@duoc.cl").rol(Rol.CLIENTE).build()));
        when(productoRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(producto));
        when(boletaRepository.save(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void calculaPrecioDesdeBaseDeDatosYDescuentaStockAlAprobar() {
        var boleta = boletaService.crear(solicitud(2, true), "cliente@duoc.cl");

        assertEquals("PAGADA", boleta.getEstado());
        assertEquals(0, new BigDecimal("1800.00").compareTo(boleta.getTotal()));
        assertEquals(2, boleta.getDetalles().get(0).getCantidad());
        assertEquals(3, producto.getStock());
        verify(boletaRepository).save(any());
    }

    @Test
    void registraPagoRechazadoSinDescontarStock() {
        var boleta = boletaService.crear(solicitud(1, false), "cliente@duoc.cl");

        assertEquals("RECHAZADA", boleta.getEstado());
        assertEquals(5, producto.getStock());
        assertEquals(0, new BigDecimal("900.00").compareTo(boleta.getTotal()));
    }

    @Test
    void rechazaCompraSinStockYNoGuardaBoleta() {
        producto.setStock(1);

        assertThrows(IllegalArgumentException.class,
                () -> boletaService.crear(solicitud(2, true), "cliente@duoc.cl"));

        assertEquals(1, producto.getStock());
        verify(boletaRepository, never()).save(any());
    }

    private CrearBoletaRequest solicitud(int cantidad, boolean pagoAprobado) {
        ItemBoletaRequest item = new ItemBoletaRequest();
        item.setProductoId(1L);
        item.setCantidad(cantidad);
        CrearBoletaRequest request = new CrearBoletaRequest();
        request.setItems(List.of(item));
        request.setPagoAprobado(pagoAprobado);
        return request;
    }
}
