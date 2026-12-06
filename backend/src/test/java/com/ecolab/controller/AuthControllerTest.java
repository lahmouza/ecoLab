package com.ecolab.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests de bout en bout de l'authentification : vrais mots de passe BCrypt, vrais JWT signés,
 * vraie vérification par le resource server (aucun utilisateur simulé ici).
 * Comptes du seed : admin@ecolab.dev / Admin123!  —  user@ecolab.dev / User1234!
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerTest {

    @Autowired
    MockMvc mvc;

    // ---------- Inscription ----------

    @Test
    void register_createsUserAndReturnsToken() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"  New.User@Lab.fr ","password":"Secret123!","fullName":"Nouvel Utilisateur"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andExpect(jsonPath("$.user.email", is("new.user@lab.fr")))   // normalisé
                .andExpect(jsonPath("$.user.role", is("USER")))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void register_ignoresRoleSentByClient() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"hacker@lab.fr","password":"Secret123!","fullName":"Pirate","role":"ADMIN"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role", is("USER")));
    }

    @Test
    void register_withExistingEmailDifferentCase_returns409() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"ADMIN@ecolab.dev","password":"Secret123!","fullName":"Doublon"}
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    void register_withInvalidData_returns400() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"pas-un-email","password":"court","fullName":""}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email", notNullValue()))
                .andExpect(jsonPath("$.errors.password", notNullValue()))
                .andExpect(jsonPath("$.errors.fullName", notNullValue()));
    }

    // ---------- Connexion ----------

    @Test
    void login_withValidCredentials_returnsToken() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"admin@ecolab.dev","password":"Admin123!"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andExpect(jsonPath("$.expiresAt", notNullValue()))
                .andExpect(jsonPath("$.user.role", is("ADMIN")));
    }

    @Test
    void login_withWrongPassword_returns401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"admin@ecolab.dev","password":"mauvais"}
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail", is("Email ou mot de passe incorrect")));
    }

    @Test
    void login_withUnknownEmail_returnsSame401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"inconnu@ecolab.dev","password":"Admin123!"}
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail", is("Email ou mot de passe incorrect")));
    }

    // ---------- Utilisation du jeton ----------

    @Test
    void me_withValidToken_returnsCurrentUser() throws Exception {
        String token = login("user@ecolab.dev", "User1234!");

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", is("user@ecolab.dev")))
                .andExpect(jsonPath("$.role", is("USER")));
    }

    @Test
    void me_withoutToken_returns401() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void tamperedToken_returns401() throws Exception {
        String token = login("user@ecolab.dev", "User1234!");
        // Modifie un caractère de la signature → la signature ne correspond plus
        char last = token.charAt(token.length() - 2);
        String tampered = token.substring(0, token.length() - 2) + (last == 'A' ? 'B' : 'A') + token.charAt(token.length() - 1);

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void realUserToken_cannotDeleteEquipment_butAdminTokenCan() throws Exception {
        String userToken = login("user@ecolab.dev", "User1234!");
        String adminToken = login("admin@ecolab.dev", "Admin123!");

        mvc.perform(delete("/api/equipment/1").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/equipment/1").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    // ---------- CORS (requête "preflight" OPTIONS envoyée par le navigateur) ----------

    @Test
    void cors_preflightFromAngularOrigin_isAllowed() throws Exception {
        mvc.perform(options("/api/equipment")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }

    @Test
    void cors_preflightFromUnknownOrigin_isRejected() throws Exception {
        mvc.perform(options("/api/equipment")
                        .header("Origin", "http://site-malveillant.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}
