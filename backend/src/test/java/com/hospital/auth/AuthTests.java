package com.hospital.auth;

import com.hospital.model.Role;
import com.hospital.model.User;
import com.hospital.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    UserRepository users;

    private ResultActions postJson(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions login(String email, String password) throws Exception {
        return postJson("/api/auth/login",
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    private String tokenFor(String email, String password) throws Exception {
        String body = login(email, password).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.token");
    }

    private ResultActions register(String email, String password) throws Exception {
        return postJson("/api/auth/register", """
                {"fullName":"New Patient","email":"%s","password":"%s",
                 "phone":"9876543210","dateOfBirth":"1995-02-01","role":"ADMIN"}""".formatted(email, password));
    }

    @Test
    void registerCreatesPatientWithHashedPassword() throws Exception {
        register("New@Example.com", "Secret@123")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("PATIENT"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());

        User saved = users.findByEmail("new@example.com").orElseThrow();
        assertThat(saved.getRole()).isEqualTo(Role.PATIENT);
        assertThat(saved.getPasswordHash()).startsWith("$2").doesNotContain("Secret@123");
        login("new@example.com", "Secret@123").andExpect(status().isOk());
    }

    @Test
    void registerRejectsDuplicateEmailAndBadInput() throws Exception {
        register("PATIENT@hospital.com", "Secret@123").andExpect(status().isConflict());
        register("not-an-email", "short")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        login("patient@hospital.com", "wrong").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Incorrect email or password"));
    }

    /** A URL with no handler gives 404 once access is granted, so 404 here means "allowed in". */
    @ParameterizedTest
    @CsvSource({
            "patient@hospital.com, Patient@123, patient",
            "doctor@hospital.com, Doctor@123, doctor",
            "admin@hospital.com, Admin@123, admin"})
    void eachRoleReachesOnlyItsOwnUrls(String email, String password, String ownArea) throws Exception {
        String token = tokenFor(email, password);
        for (String area : new String[]{"patient", "doctor", "admin"}) {
            mvc.perform(get("/api/" + area + "/no-such-endpoint").header("Authorization", token))
                    .andExpect(status().is(area.equals(ownArea) ? 404 : 403));
        }
        mvc.perform(get("/api/overview").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visitsByMonth.length()").value(6))
                .andExpect(jsonPath("$.upcoming").isNotEmpty());
    }

    @Test
    void missingOrInvalidTokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer nonsense"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deactivatedUserLosesAccessImmediately() throws Exception {
        String token = tokenFor("patient@hospital.com", "Patient@123");
        users.findByEmail("patient@hospital.com").orElseThrow().setActive(false);

        mvc.perform(get("/api/auth/me").header("Authorization", token)).andExpect(status().isUnauthorized());
        login("patient@hospital.com", "Patient@123").andExpect(status().isUnauthorized());
    }

    @Test
    void corsAllowsOnlyTheFrontend() throws Exception {
        mvc.perform(options("/api/auth/login").header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
        mvc.perform(options("/api/auth/login").header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }
}
