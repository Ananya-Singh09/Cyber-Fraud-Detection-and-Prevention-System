package com.ananya.cyberfraud.controller;

import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Boots the whole app on H2 with the demo seed, then exercises the API as each role. */
@SpringBootTest(properties = {"seed.demo=true", "jwt.secret=test-secret"})
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class ApiIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(body).get("token").asText();
    }

    @Test
    void apiRequiresLogin() throws Exception {
        mvc.perform(get("/api/transactions")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/transactions").header("Authorization", "Bearer not-a-jwt")).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordRejected() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@cyberfraud.demo\",\"password\":\"nope\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerPaysAndSeesOnlyOwnTransactions() throws Exception {
        String riya = login("riya@cyberfraud.demo", "Customer@123");
        mvc.perform(post("/api/transactions").header("Authorization", riya).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":450,\"merchant\":\"Zomato\",\"merchantCategory\":\"FOOD\",\"channel\":\"UPI\","
                                + "\"deviceId\":\"dev-3-phone\",\"country\":\"IN\",\"city\":\"Mathura\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.decision").exists())
                .andExpect(jsonPath("$.riskScore").isNumber());

        String body = mvc.perform(get("/api/transactions?size=100").header("Authorization", riya))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        for (JsonNode t : json.readTree(body).get("items")) {
            org.assertj.core.api.Assertions.assertThat(t.get("customerEmail").asText()).isEqualTo("riya@cyberfraud.demo");
        }
    }

    @Test
    void customerCannotSeeAlertsOrAdminPages() throws Exception {
        String riya = login("riya@cyberfraud.demo", "Customer@123");
        mvc.perform(get("/api/alerts").header("Authorization", riya)).andExpect(status().isForbidden());
        mvc.perform(get("/api/audit").header("Authorization", riya)).andExpect(status().isForbidden());
        mvc.perform(get("/api/dashboard/summary").header("Authorization", riya)).andExpect(status().isForbidden());
    }

    @Test
    void analystSeesDashboardAndAlertsButNotAudit() throws Exception {
        String analyst = login("analyst@cyberfraud.demo", "Analyst@123");
        mvc.perform(get("/api/dashboard/summary").header("Authorization", analyst))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions").value(greaterThan(50)))
                .andExpect(jsonPath("$.blocked").value(greaterThan(0)))
                .andExpect(jsonPath("$.daily.length()").value(14));
        mvc.perform(get("/api/alerts").header("Authorization", analyst)).andExpect(status().isOk());
        mvc.perform(get("/api/audit").header("Authorization", analyst)).andExpect(status().isForbidden());
    }

    @Test
    void blockedPaymentRaisesAlertThatAnalystResolves() throws Exception {
        String admin = login("admin@cyberfraud.demo", "Admin@123");
        mvc.perform(post("/api/blocklist").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"MERCHANT\",\"value\":\"Shady Store\",\"reason\":\"test\"}"))
                .andExpect(status().isCreated());

        String arjun = login("arjun@cyberfraud.demo", "Customer@123");
        mvc.perform(post("/api/transactions").header("Authorization", arjun).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":999,\"merchant\":\"Shady Store\",\"merchantCategory\":\"SHOPPING\","
                                + "\"channel\":\"CARD\",\"deviceId\":\"dev-4-phone\",\"country\":\"IN\",\"city\":\"Mumbai\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.decision").value("BLOCKED"));

        String analyst = login("analyst@cyberfraud.demo", "Analyst@123");
        String alerts = mvc.perform(get("/api/alerts?status=OPEN").header("Authorization", analyst))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long alertId = -1;
        for (JsonNode a : json.readTree(alerts)) {
            if ("Shady Store".equals(a.get("transaction").get("merchant").asText())) {
                alertId = a.get("id").asLong();
            }
        }
        org.assertj.core.api.Assertions.assertThat(alertId).isPositive();
        mvc.perform(post("/api/alerts/" + alertId + "/resolve").header("Authorization", analyst)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONFIRMED_FRAUD\",\"note\":\"Customer did not authorise\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED_FRAUD"));
        mvc.perform(post("/api/alerts/" + alertId + "/resolve").header("Authorization", analyst)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"FALSE_POSITIVE\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void registrationCreatesCustomer() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Test User\",\"email\":\"new@x.com\",\"password\":\"Password123\",\"homeCity\":\"Pune\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.token").exists());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Test User\",\"email\":\"new@x.com\",\"password\":\"Password123\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"\",\"email\":\"bad\",\"password\":\"x\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminSimulatesTrafficAndReadsAudit() throws Exception {
        String admin = login("admin@cyberfraud.demo", "Admin@123");
        mvc.perform(post("/api/simulate?count=15").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(15));
        mvc.perform(get("/api/audit").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThan(0)));
        mvc.perform(get("/api/rules").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rules.length()").value(9));
    }
}
