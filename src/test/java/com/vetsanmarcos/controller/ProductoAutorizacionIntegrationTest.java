package com.vetsanmarcos.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vetsanmarcos.dto.LoginRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:producto-auth;DB_CLOSE_DELAY=-1;MODE=MariaDB",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.show-sql=false",
        "app.jwt.secret=test-secret-for-jwt-signing-at-least-32-characters",
        "server.port=0"
})
class ProductoAutorizacionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void administradorPuedeCrearProductoConElContratoDelFrontend() throws Exception {
        String token = iniciarSesion("admin@duoc.cl", "Admin1234");

        mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Producto integración admin",
                                  "descripcion": "Creado desde la prueba del contrato React",
                                  "especie": "Perro",
                                  "precio": 12500,
                                  "stock": 10,
                                  "stockCritico": 2,
                                  "imagenUrl": "https://example.test/producto.png",
                                  "descuento": 0,
                                  "categoriaId": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Producto integración admin"))
                .andExpect(jsonPath("$.categoria.id").value(1));
    }

    @Test
    void clienteNoPuedeCrearProducto() throws Exception {
        String token = iniciarSesion("cliente@duoc.cl", "Cliente1234");

        mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nombre": "Producto no autorizado",
                                  "precio": 1000,
                                  "stock": 1,
                                  "categoriaId": 1
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void healthEsPublicoYDevuelveEstado() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    private String iniciarSesion(String email, String password) throws Exception {
        LoginRequest solicitud = new LoginRequest();
        solicitud.setEmail(email);
        solicitud.setPassword(password);
        MvcResult resultado = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(solicitud)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(resultado.getResponse().getContentAsString())
                .get("accessToken")
                .asText();
    }
}
