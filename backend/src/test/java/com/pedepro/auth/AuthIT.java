package com.pedepro.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pedepro.support.AbstractPostgresIT;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class AuthIT extends AbstractPostgresIT {

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    @AfterEach
    void resetDatabase() {
        cleanDatabase();
    }

    @Test
    void registersOwnerAndRestaurantThenAccessesProtectedOwnerMeAndPublicMenu() throws Exception {
        String token = registerAndExtractToken(
                "Zé Silva",
                "ze@burgerdoze.com.br",
                "segredo123",
                "Burger do Zé",
                "burger-do-ze",
                "5511999991111",
                "6.50");

        mockMvc.perform(get("/api/v1/owner/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner.name").value("Zé Silva"))
                .andExpect(jsonPath("$.owner.email").value("ze@burgerdoze.com.br"))
                .andExpect(jsonPath("$.owner.role").value("OWNER"))
                .andExpect(jsonPath("$.owner.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.restaurant.name").value("Burger do Zé"))
                .andExpect(jsonPath("$.restaurant.slug").value("burger-do-ze"))
                .andExpect(jsonPath("$.restaurant.plan").value("FREE"))
                .andExpect(jsonPath("$.restaurant.deliveryFee").value(6.5))
                .andExpect(jsonPath("$.restaurant.open").value(true));

        mockMvc.perform(get("/api/v1/restaurants/burger-do-ze/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurant.slug").value("burger-do-ze"))
                .andExpect(jsonPath("$.categories").isEmpty());
    }

    @Test
    void rejectsDuplicateEmailAndDuplicateSlugWithConflict409() throws Exception {
        registerAndExtractToken(
                "Zé Silva",
                "ze@burgerdoze.com.br",
                "segredo123",
                "Burger do Zé",
                "burger-do-ze",
                "5511999991111",
                "6.50");

        String duplicateEmailBody = """
                {
                  "ownerName": "Outro Dono",
                  "email": "ZE@burgerdoze.com.br",
                  "password": "segredo123",
                  "restaurantName": "Outra Hamburgueria",
                  "restaurantSlug": "outra-hamburgueria",
                  "whatsapp": "5511988887777",
                  "deliveryFee": 5.00
                }
                """;
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateEmailBody))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:pedepro:error:conflict"));

        String duplicateSlugBody = """
                {
                  "ownerName": "Outro Dono",
                  "email": "outro@hamburgueria.com.br",
                  "password": "segredo123",
                  "restaurantName": "Outra Hamburgueria",
                  "restaurantSlug": "burger-do-ze",
                  "whatsapp": "5511988887777",
                  "deliveryFee": 5.00
                }
                """;
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateSlugBody))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:pedepro:error:conflict"));
    }

    @Test
    void rejectsInvalidRegistrationPayloadWithValidation400() throws Exception {
        String invalidBody = """
                {
                  "ownerName": "Zé",
                  "email": "not-an-email",
                  "password": "short",
                  "restaurantName": "Burger do Zé",
                  "restaurantSlug": "Invalid Slug!",
                  "whatsapp": "11-99999-1111"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:pedepro:error:validation"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.restaurantSlug").exists())
                .andExpect(jsonPath("$.fieldErrors.whatsapp").exists());
    }

    @Test
    void logsInSuccessfullyAndRejectsBadCredentialsWithGeneric401() throws Exception {
        registerAndExtractToken(
                "Zé Silva",
                "ze@burgerdoze.com.br",
                "segredo123",
                "Burger do Zé",
                "burger-do-ze",
                "5511999991111",
                "6.50");

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "ZE@burgerdoze.com.br",
                                  "password": "segredo123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.restaurant.slug").value("burger-do-ze"))
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginJson.get("accessToken").asText();

        mockMvc.perform(get("/api/v1/owner/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner.email").value("ze@burgerdoze.com.br"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "ze@burgerdoze.com.br",
                                  "password": "wrong-password"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "unknown@burgerdoze.com.br",
                                  "password": "wrong-password"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));
    }

    @Test
    void rejectsTamperedAndMalformedTokensWith401() throws Exception {
        String token = registerAndExtractToken(
                "Zé Silva",
                "ze@burgerdoze.com.br",
                "segredo123",
                "Burger do Zé",
                "burger-do-ze",
                "5511999991111",
                "6.50");
        String tampered = token.substring(0, token.length() - 2) + "xx";

        mockMvc.perform(get("/api/v1/owner/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + tampered))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:pedepro:error:unauthorized"));

        mockMvc.perform(get("/api/v1/owner/me").header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:pedepro:error:unauthorized"));
    }

    @Test
    void isolatesTwoAuthenticatedOwnersByTheirJwtTenantClaim() throws Exception {
        String tokenA = registerAndExtractToken(
                "Zé Silva",
                "ze@burgerdoze.com.br",
                "segredo123",
                "Burger do Zé",
                "burger-do-ze",
                "5511999991111",
                "6.50");
        String tokenB = registerAndExtractToken(
                "Marina Costa",
                "marina@acaidapraca.com.br",
                "segredo123",
                "Açaí da Praça",
                "acai-da-praca",
                "5585988882222",
                "5.00");

        mockMvc.perform(get("/api/v1/owner/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner.email").value("ze@burgerdoze.com.br"))
                .andExpect(jsonPath("$.restaurant.slug").value("burger-do-ze"));

        mockMvc.perform(get("/api/v1/owner/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner.email").value("marina@acaidapraca.com.br"))
                .andExpect(jsonPath("$.restaurant.slug").value("acai-da-praca"));
    }

    private String registerAndExtractToken(
            String ownerName,
            String email,
            String password,
            String restaurantName,
            String slug,
            String whatsapp,
            String deliveryFee)
            throws Exception {
        String body = """
                {
                  "ownerName": "%s",
                  "email": "%s",
                  "password": "%s",
                  "restaurantName": "%s",
                  "restaurantSlug": "%s",
                  "whatsapp": "%s",
                  "deliveryFee": %s
                }
                """.formatted(ownerName, email, password, restaurantName, slug, whatsapp, deliveryFee);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
