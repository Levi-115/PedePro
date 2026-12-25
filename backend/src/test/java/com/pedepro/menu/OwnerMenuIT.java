package com.pedepro.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pedepro.restaurant.PlanType;
import com.pedepro.restaurant.Restaurant;
import com.pedepro.restaurant.RestaurantRepository;
import com.pedepro.support.AbstractPostgresIT;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class OwnerMenuIT extends AbstractPostgresIT {

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private MenuItemRepository menuItemRepository;

    @BeforeEach
    @AfterEach
    void resetDatabase() {
        cleanDatabase();
    }

    @Test
    void managesCategoriesAndItemsWithSoftDeleteAndPublicMenuSync() throws Exception {
        String token = registerOwner("Zé Silva", "ze@burgerdoze.com.br", "Burger do Zé", "burger-do-ze");

        String burgersId = createCategory(token, "Burgers");
        String drinksId = createCategory(token, "Bebidas");
        String emptyId = createCategory(token, "Sobremesas");

        // Duplicate category name (case-insensitive) -> 409
        mockMvc.perform(post("/api/v1/owner/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"burgers\"}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        // Rename category
        mockMvc.perform(patch("/api/v1/owner/categories/" + burgersId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Burgers Artesanais\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Burgers Artesanais"));

        // Invalid imageUrl -> 400
        mockMvc.perform(post("/api/v1/owner/menu-items")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryId": "%s",
                                  "name": "X-Bacon",
                                  "price": 32.90,
                                  "imageUrl": "javascript:alert(1)"
                                }
                                """.formatted(burgersId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.imageUrl").exists());

        // Create item
        String itemId =
                createMenuItem(token, burgersId, "X-Bacon do Zé", "32.90", "https://cdn.pedepro.app/xbacon.jpg", true);

        // Blocking delete of non-empty category -> 422 CATEGORY_NOT_EMPTY
        mockMvc.perform(delete("/api/v1/owner/categories/" + burgersId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_EMPTY"));

        // Deleting empty category succeeds -> 204
        mockMvc.perform(delete("/api/v1/owner/categories/" + emptyId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        // Partial update: move category, toggle unavailable, clear imageUrl
        mockMvc.perform(patch("/api/v1/owner/menu-items/" + itemId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryId": "%s",
                                  "price": 34.50,
                                  "imageUrl": "",
                                  "available": false
                                }
                                """.formatted(drinksId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(drinksId))
                .andExpect(jsonPath("$.categoryName").value("Bebidas"))
                .andExpect(jsonPath("$.price").value(34.5))
                .andExpect(jsonPath("$.imageUrl").doesNotExist())
                .andExpect(jsonPath("$.available").value(false));

        // Soft delete hides item from owner list and public menu, while keeping DB row
        mockMvc.perform(delete("/api/v1/owner/menu-items/" + itemId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/owner/menu-items").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/v1/restaurants/burger-do-ze/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories").isEmpty());

        MenuItem deletedRow =
                menuItemRepository.findById(UUID.fromString(itemId)).orElseThrow();
        assertThat(deletedRow.isDeleted()).isTrue();

        // Category still referenced by archived (soft-deleted) item -> 422 CATEGORY_HAS_HISTORICAL_ITEMS
        mockMvc.perform(delete("/api/v1/owner/categories/" + drinksId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CATEGORY_HAS_HISTORICAL_ITEMS"));
    }

    @Test
    void enforcesFreePlan30ItemLimitIncludingUnavailableItemsAndFreesSlotOnSoftDelete() throws Exception {
        String freeToken = registerOwner("Zé Silva", "ze@burgerdoze.com.br", "Burger do Zé", "burger-do-ze");
        String categoryId = createCategory(freeToken, "Cardápio");

        Restaurant freeRestaurant =
                restaurantRepository.findBySlug("burger-do-ze").orElseThrow();
        Category category =
                categoryRepository.findById(UUID.fromString(categoryId)).orElseThrow();

        // Seed 29 available + 1 unavailable = 30 active items (unavailable items still count)
        MenuItem lastItem = null;
        for (int i = 1; i <= 30; i++) {
            boolean available = (i < 30);
            lastItem = menuItemRepository.saveAndFlush(new MenuItem(
                    freeRestaurant, category, "Item " + i, null, new BigDecimal("15.00"), null, available));
        }

        // 31st item blocked with 422 PLAN_LIMIT_EXCEEDED
        mockMvc.perform(post("/api/v1/owner/menu-items")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + freeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryId": "%s",
                                  "name": "Item 31 Bloqueado",
                                  "price": 20.00
                                }
                                """.formatted(categoryId)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PLAN_LIMIT_EXCEEDED"));

        // Soft-deleting 1 item frees a slot -> new item succeeds (201)
        mockMvc.perform(delete("/api/v1/owner/menu-items/" + lastItem.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + freeToken))
                .andExpect(status().isNoContent());

        createMenuItem(freeToken, categoryId, "Item Substituto", "22.00", null, true);

        // Pro plan allows 31st item without blocking
        freeRestaurant.setPlan(PlanType.PRO);
        restaurantRepository.saveAndFlush(freeRestaurant);

        createMenuItem(freeToken, categoryId, "Item 31 Pro", "25.00", null, true);
    }

    @Test
    void enforcesStrictCrossTenantIsolationOnCategoriesAndMenuItems() throws Exception {
        String tokenA = registerOwner("Zé Silva", "ze@burgerdoze.com.br", "Burger do Zé", "burger-do-ze");
        String tokenB = registerOwner("Marina Costa", "marina@acaidapraca.com.br", "Açaí da Praça", "acai-da-praca");

        String catA = createCategory(tokenA, "Burgers");
        String itemA = createMenuItem(tokenA, catA, "X-Bacon do Zé", "32.90", null, true);

        String catB = createCategory(tokenB, "Tigelas");
        String itemB = createMenuItem(tokenB, catB, "Açaí 500ml", "26.50", null, true);

        // Owner A cannot see Owner B's categories or items
        mockMvc.perform(get("/api/v1/owner/categories").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(content().string(not(containsString("Tigelas"))));

        mockMvc.perform(get("/api/v1/owner/menu-items").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(content().string(not(containsString("Açaí 500ml"))));

        // Owner A cannot rename or delete Owner B's category -> 404
        mockMvc.perform(patch("/api/v1/owner/categories/" + catB)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Invadido\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/owner/categories/" + catB)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isNotFound());

        // Owner A cannot create item inside Owner B's category -> 404
        mockMvc.perform(post("/api/v1/owner/menu-items")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoryId": "%s",
                                  "name": "Item Invasor",
                                  "price": 10.00
                                }
                                """.formatted(catB)))
                .andExpect(status().isNotFound());

        // Owner A cannot update or delete Owner B's menu item -> 404
        mockMvc.perform(patch("/api/v1/owner/menu-items/" + itemB)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\": 1.00}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/owner/menu-items/" + itemB)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isNotFound());

        // Owner A cannot move their own item into Owner B's category -> 404
        mockMvc.perform(patch("/api/v1/owner/menu-items/" + itemA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryId\": \"%s\"}".formatted(catB)))
                .andExpect(status().isNotFound());
    }

    private String registerOwner(String ownerName, String email, String restaurantName, String slug) throws Exception {
        String body = """
                {
                  "ownerName": "%s",
                  "email": "%s",
                  "password": "segredo123",
                  "restaurantName": "%s",
                  "restaurantSlug": "%s",
                  "whatsapp": "5511999991111",
                  "deliveryFee": 6.50
                }
                """.formatted(ownerName, email, restaurantName, slug);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }

    private String createCategory(String token, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/owner/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"%s\"}".formatted(name)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .get("id")
                .asText();
    }

    private String createMenuItem(
            String token, String categoryId, String name, String price, String imageUrl, boolean available)
            throws Exception {
        String imageField = imageUrl != null ? "\"imageUrl\": \"%s\",".formatted(imageUrl) : "";
        String body = """
                {
                  "categoryId": "%s",
                  "name": "%s",
                  "price": %s,
                  %s
                  "available": %s
                }
                """.formatted(categoryId, name, price, imageField, available);

        MvcResult result = mockMvc.perform(post("/api/v1/owner/menu-items")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .get("id")
                .asText();
    }
}
