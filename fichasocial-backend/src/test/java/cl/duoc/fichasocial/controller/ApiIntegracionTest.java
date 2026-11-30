package cl.duoc.fichasocial.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Pruebas de integracion: levantan el backend completo con H2 y los datos de prueba
// y llaman a la API como lo haria el frontend (login, token, roles, CRUD).
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegracionTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    private MvcResult login(String email, String clave) throws Exception {
        return mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + clave + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
    }

    private String token(String email, String clave) throws Exception {
        JsonNode cuerpo = objectMapper.readTree(login(email, clave).getResponse().getContentAsString());
        return "Bearer " + cuerpo.get("accessToken").asText();
    }

    @Test
    void laConsultaPorRutEsPublica() throws Exception {
        mvc.perform(get("/api/v1/fichas/11.111.111-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("11111111-1"))
                .andExpect(jsonPath("$.familia", hasSize(2)));
    }

    @Test
    void unRutQueNoExisteDa404() throws Exception {
        mvc.perform(get("/api/v1/fichas/12345678-5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje", containsString("No existe")));
    }

    @Test
    void elLoginEntregaTokenYCookieHttpOnly() throws Exception {
        MvcResult resultado = login("admin@fichasocial.cl", "Admin1234");
        String cookie = resultado.getResponse().getHeader("Set-Cookie");

        org.junit.jupiter.api.Assertions.assertTrue(cookie.contains("HttpOnly"));
        org.junit.jupiter.api.Assertions.assertTrue(cookie.contains("SameSite=Strict"));
        org.junit.jupiter.api.Assertions.assertTrue(resultado.getResponse().getContentAsString().contains("accessToken"));
    }

    @Test
    void claveIncorrectaDa401() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@fichasocial.cl\",\"password\":\"mala1234\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sinTokenElListadoDa401() throws Exception {
        mvc.perform(get("/api/v1/fichas")).andExpect(status().isUnauthorized());
    }

    @Test
    void conTokenFalsoDa401() throws Exception {
        mvc.perform(get("/api/v1/fichas").header("Authorization", "Bearer token.falso.123"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elFuncionarioVeElListadoV2PeroNoPuedeCrear() throws Exception {
        String token = token("funcionario@fichasocial.cl", "Funcionario1234");

        mvc.perform(get("/api/v2/fichas").param("soloPendientes", "true").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].totalDeudasPendientes").exists());

        mvc.perform(post("/api/v1/fichas").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fichaJson("12345678-5")))
                .andExpect(status().isForbidden());
    }

    @Test
    void elCiudadanoNoPuedeVerElListadoNiLosUsuarios() throws Exception {
        String token = token("ciudadano@fichasocial.cl", "Ciudadano1234");

        mvc.perform(get("/api/v1/fichas").header("Authorization", token)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", token)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/solicitudes/mias").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    void elAdminHaceElCrudCompletoDeUnaFicha() throws Exception {
        String token = token("admin@fichasocial.cl", "Admin1234");

        mvc.perform(post("/api/v1/fichas").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fichaJson("12.345.678-5")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("12345678-5"));

        // repetido -> 409
        mvc.perform(post("/api/v1/fichas").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fichaJson("12345678-5")))
                .andExpect(status().isConflict());

        mvc.perform(put("/api/v1/fichas/12345678-5").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fichaJson("12345678-5").replace("Soltero", "Casado")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoCivil").value("Casado"));

        mvc.perform(delete("/api/v1/fichas/12345678-5").header("Authorization", token))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/fichas/12345678-5")).andExpect(status().isNotFound());
    }

    @Test
    void unRutInvalidoDa400() throws Exception {
        String token = token("admin@fichasocial.cl", "Admin1234");
        mvc.perform(post("/api/v1/fichas").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fichaJson("12345678-9")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elRefreshRotaElTokenYElAntiguoDejaDeServir() throws Exception {
        MvcResult inicio = login("funcionario@fichasocial.cl", "Funcionario1234");
        Cookie cookie = inicio.getResponse().getCookie("fs_refresh");

        MvcResult renovado = mvc.perform(post("/api/v1/auth/refresh").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();
        Cookie nueva = renovado.getResponse().getCookie("fs_refresh");
        org.junit.jupiter.api.Assertions.assertNotEquals(cookie.getValue(), nueva.getValue());

        // reutilizar el token viejo -> 401 (y se revocan todas las sesiones)
        mvc.perform(post("/api/v1/auth/refresh").cookie(cookie)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").cookie(nueva)).andExpect(status().isUnauthorized());
    }

    @Test
    void elLogoutRevocaLaSesion() throws Exception {
        Cookie cookie = login("admin@fichasocial.cl", "Admin1234").getResponse().getCookie("fs_refresh");

        mvc.perform(post("/api/v1/auth/logout").cookie(cookie)).andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/refresh").cookie(cookie)).andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerEstaDisponible() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/fichas']").exists())
                .andExpect(jsonPath("$.paths['/api/v2/fichas']").exists());
    }

    private String fichaJson(String rut) {
        return """
                {
                  "id": "%s",
                  "nombre": "Persona de Prueba",
                  "fechaNacimiento": "1950-01-01",
                  "fechaDefuncion": "2024-01-01",
                  "comuna": "Valdivia",
                  "region": "Los Ríos",
                  "estadoCivil": "Soltero",
                  "familia": [{"nombre": "Hija de Prueba", "parentesco": "Hija"}],
                  "bienes": [],
                  "deudas": [{"institucion": "Banco Ficticio", "monto": 100000, "estado": "pendiente"}],
                  "beneficios": [],
                  "documentos": [{"nombre": "Certificado de defunción", "estado": "emitido"}]
                }
                """.formatted(rut);
    }
}
