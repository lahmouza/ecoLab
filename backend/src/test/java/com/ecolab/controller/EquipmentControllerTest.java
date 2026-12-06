package com.ecolab.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Test d'intégration : vraie appli Spring + vraie base (seed de dev).
 * @Transactional → chaque test est annulé (rollback) à la fin : la base reste propre.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "ADMIN") // par défaut un ADMIN ; les tests USER le précisent
class EquipmentControllerTest {

    private static final String VALID_BODY = """
            {"name":"Test oscillo","type":"OSCILLOSCOPE","room":"Lab Test","bench":"P9",
             "powerWatts":100,"sleepWatts":10}
            """;

    @Autowired
    MockMvc mvc;

    @Test
    void list_returnsSeededEquipmentSortedByName() throws Exception {
        mvc.perform(get("/api/equipment"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(20)))
                .andExpect(jsonPath("$.content[0].name", notNullValue()));
    }

    @Test
    void list_filtersByRoomAndSearch() throws Exception {
        mvc.perform(get("/api/equipment").param("room", "Salle serveurs").param("search", "serveur"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].room", everyItem(is("Salle serveurs"))))
                .andExpect(jsonPath("$.totalElements", greaterThan(0)));
    }

    @Test
    void create_returns201WithLocation() throws Exception {
        mvc.perform(post("/api/equipment").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/equipment/")))
                .andExpect(jsonPath("$.status", is("ON")))
                .andExpect(jsonPath("$.currentPowerWatts", is(100)));
    }

    @Test
    void create_withInvalidData_returns400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/equipment").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"","type":"PC","room":"Lab","powerWatts":50,"sleepWatts":80}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name", notNullValue()))
                .andExpect(jsonPath("$.errors.sleepWattsValid", notNullValue()));
    }

    @Test
    void create_withDuplicateName_returns409() throws Exception {
        mvc.perform(post("/api/equipment").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"pc de mesure a1","type":"PC","room":"Lab","powerWatts":50,"sleepWatts":5}
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void get_unknownId_returns404ProblemDetail() throws Exception {
        mvc.perform(get("/api/equipment/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title", is("Ressource introuvable")));
    }

    @Test
    void changeStatus_updatesStatusAndCurrentPower() throws Exception {
        String location = mvc.perform(post("/api/equipment").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(patch(location + "/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"SLEEP\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("SLEEP")))
                .andExpect(jsonPath("$.currentPowerWatts", is(10)));
    }

    @Test
    void delete_returns204ThenGetReturns404() throws Exception {
        String location = mvc.perform(post("/api/equipment").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(delete(location)).andExpect(status().isNoContent());
        mvc.perform(get(location)).andExpect(status().isNotFound());
    }

    @Test
    void list_withUnknownSortProperty_returns400() throws Exception {
        mvc.perform(get("/api/equipment").param("sort", "hacker"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithAnonymousUser
    void withoutAuthentication_returns401() throws Exception {
        mvc.perform(get("/api/equipment"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Autorisations par rôle ----------

    @Test
    @WithMockUser(roles = "USER")
    void user_canListEquipment() throws Exception {
        mvc.perform(get("/api/equipment")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "USER")
    void user_cannotCreate_returns403() throws Exception {
        mvc.perform(post("/api/equipment").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title", is("Accès refusé")));
    }

    @Test
    @WithMockUser(roles = "USER")
    void user_cannotUpdate_returns403() throws Exception {
        mvc.perform(put("/api/equipment/1").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "USER")
    void user_cannotDelete_returns403() throws Exception {
        mvc.perform(delete("/api/equipment/1")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "USER")
    void user_canChangeStatus() throws Exception {
        mvc.perform(patch("/api/equipment/1/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"SLEEP\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("SLEEP")));
    }
}
