package com.pedepro.restaurant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

class OwnerRestaurantIT extends AbstractPostgresIT {

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    @AfterEach
    void resetDatabase() {
        cleanDatabase();
    }

    @Test
    void readsAndUpdatesRestaurantSettingsAndReflectsChangesOnPublicMenu() throws Exception {
        String token = registerOwner(
                "Zé Silva", "ze@burgerdoze.com.br", "Burger do Zé", "burger-do-ze", "5511999991111", "6.50");

        mockMvc.perform(get("/api/v1/owner/restaurant").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Burger do Zé"))
                .andExpect(jsonPath("$.plan").value("FREE"))
                .andExpect(jsonPath("$.open").value(true))
                .andExpect(jsonPath("$.deliveryFee").value(6.5))
                .andExpect(jsonPath("$.activeMenuItemCount").value(0))
                .andExpect(jsonPath("$.maxActiveMenuItems").value(30));

        mockMvc.perform(patch("/api/v1/owner/restaurant")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Burger do Zé Premium",
                                  "whatsapp": "5511977778888",
                                  "deliveryFee": 9.90,
                                  "open": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Burger do Zé Premium"))
                .andExpect(jsonPath("$.whatsapp").value("5511977778888"))
                .andExpect(jsonPath("$.deliveryFee").value(9.9))
                .andExpect(jsonPath("$.open").value(false));

        mockMvc.perform(get("/api/v1/restaurants/burger-do-ze/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurant.name").value("Burger do Zé Premium"))
                .andExpect(jsonPath("$.restaurant.whatsapp").value("5511977778888"))
                .andExpect(jsonPath("$.restaurant.deliveryFee").value(9.9))
                .andExpect(jsonPath("$.restaurant.open").value(false));
    }

    @Test
    void rejectsInvalidSettingsPayloadWithValidation400() throws Exception {
        String token = registerOwner(
                "Zé Silva", "ze@burgerdoze.com.br", "Burger do Zé", "burger-do-ze", "5511999991111", "6.50");

        mockMvc.perform(patch("/api/v1/owner/restaurant")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   ",
                                  "whatsapp": "abc",
                                  "deliveryFee": -2.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:pedepro:error:validation"))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.whatsapp").exists())
                .andExpect(jsonPath("$.fieldErrors.deliveryFee").exists());
    }

    @Test
    void isolatesSettingsUpdatesBetweenTwoTenants() throws Exception {
        String tokenA = registerOwner(
                "Zé Silva", "ze@burgerdoze.com.br", "Burger do Zé", "burger-do-ze", "5511999991111", "6.50");
        String tokenB = registerOwner(
                "Marina Costa", "marina@acaidapraca.com.br", "Açaí da Praça", "acai-da-praca", "5585988882222", "5.00");

        mockMvc.perform(patch("/api/v1/owner/restaurant")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"open\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.open").value(false));

        mockMvc.perform(get("/api/v1/owner/restaurant").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("acai-da-praca"))
                .andExpect(jsonPath("$.open").value(true));
    }

    private String registerOwner(
            String ownerName, String email, String restaurantName, String slug, String whatsapp, String deliveryFee)
            throws Exception {
        String body = """
                {
                  "ownerName": "%s",
                  "email": "%s",
                  "password": "segredo123",
                  "restaurantName": "%s",
                  "restaurantSlug": "%s",
                  "whatsapp": "%s",
                  "deliveryFee": %s
                }
                """.formatted(ownerName, email, restaurantName, slug, whatsapp, deliveryFee);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
