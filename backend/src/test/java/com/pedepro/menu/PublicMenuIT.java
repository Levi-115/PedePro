package com.pedepro.menu;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pedepro.restaurant.PlanType;
import com.pedepro.restaurant.Restaurant;
import com.pedepro.restaurant.RestaurantRepository;
import com.pedepro.support.AbstractPostgresIT;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class PublicMenuIT extends AbstractPostgresIT {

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
    void returnsIsolatedMenuPerTenantExcludingSoftDeletedAndEmptyCategories() throws Exception {
        Restaurant burger = restaurantRepository.saveAndFlush(new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true));
        Restaurant acai = restaurantRepository.saveAndFlush(new Restaurant(
                "Açaí da Praça", "acai-da-praca", PlanType.PRO, "5585988882222", new BigDecimal("5.00"), true));

        Category burgerBurgers = categoryRepository.saveAndFlush(new Category(burger, "Burgers Artesanais"));
        Category burgerDrinks = categoryRepository.saveAndFlush(new Category(burger, "Bebidas"));
        categoryRepository.saveAndFlush(new Category(burger, "Sobremesas"));

        menuItemRepository.saveAndFlush(new MenuItem(
                burger, burgerBurgers, "X-Bacon do Zé", "Blend 180g", new BigDecimal("32.90"), null, true));
        menuItemRepository.saveAndFlush(new MenuItem(
                burger, burgerBurgers, "Burger Vegano", "Grão-de-bico", new BigDecimal("29.90"), null, false));
        MenuItem softDeleted = menuItemRepository.saveAndFlush(
                new MenuItem(burger, burgerBurgers, "X-Antigo", "Descontinuado", new BigDecimal("24.00"), null, true));
        softDeleted.softDelete(Instant.now());
        menuItemRepository.saveAndFlush(softDeleted);

        menuItemRepository.saveAndFlush(new MenuItem(
                burger, burgerDrinks, "Refrigerante Lata 350ml", "Gelado", new BigDecimal("7.00"), null, true));

        Category acaiDrinks = categoryRepository.saveAndFlush(new Category(acai, "Bebidas"));
        menuItemRepository.saveAndFlush(
                new MenuItem(acai, acaiDrinks, "Água de Coco 500ml", "Natural", new BigDecimal("8.50"), null, true));

        mockMvc.perform(get("/api/v1/restaurants/burger-do-ze/menu"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.restaurant.slug").value("burger-do-ze"))
                .andExpect(jsonPath("$.restaurant.deliveryFee").value(6.5))
                .andExpect(jsonPath("$.restaurant.open").value(true))
                .andExpect(jsonPath("$.restaurant.plan").doesNotExist())
                .andExpect(jsonPath("$.categories.length()").value(2))
                .andExpect(jsonPath("$.categories[0].name").value("Bebidas"))
                .andExpect(jsonPath("$.categories[0].items.length()").value(1))
                .andExpect(jsonPath("$.categories[0].items[0].name").value("Refrigerante Lata 350ml"))
                .andExpect(jsonPath("$.categories[1].name").value("Burgers Artesanais"))
                .andExpect(jsonPath("$.categories[1].items.length()").value(2))
                .andExpect(jsonPath("$.categories[1].items[0].name").value("Burger Vegano"))
                .andExpect(jsonPath("$.categories[1].items[0].available").value(false))
                .andExpect(jsonPath("$.categories[1].items[1].name").value("X-Bacon do Zé"))
                .andExpect(jsonPath("$.categories[1].items[1].available").value(true))
                .andExpect(content().string(not(containsString("X-Antigo"))))
                .andExpect(content().string(not(containsString("Sobremesas"))))
                .andExpect(content().string(not(containsString("Água de Coco 500ml"))));

        mockMvc.perform(get("/api/v1/restaurants/acai-da-praca/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurant.slug").value("acai-da-praca"))
                .andExpect(jsonPath("$.categories.length()").value(1))
                .andExpect(jsonPath("$.categories[0].name").value("Bebidas"))
                .andExpect(jsonPath("$.categories[0].items.length()").value(1))
                .andExpect(jsonPath("$.categories[0].items[0].name").value("Água de Coco 500ml"))
                .andExpect(content().string(not(containsString("Refrigerante Lata 350ml"))))
                .andExpect(content().string(not(containsString("X-Bacon do Zé"))));
    }

    @Test
    void returnsProblemDetail404WhenRestaurantSlugNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/restaurants/slug-inexistente/menu"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:pedepro:error:not-found"))
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void protectsOwnerEndpointsAndExposesPublicHealthAndOpenApi() throws Exception {
        mockMvc.perform(get("/api/v1/owner/menu"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:pedepro:error:unauthorized"))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.timestamp").exists());

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/restaurants/{slug}/menu'].get")
                        .exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth").exists());
    }
}
