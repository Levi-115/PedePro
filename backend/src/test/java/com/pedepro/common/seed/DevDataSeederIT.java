package com.pedepro.common.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pedepro.auth.User;
import com.pedepro.auth.UserRepository;
import com.pedepro.menu.CategoryRepository;
import com.pedepro.menu.MenuItemRepository;
import com.pedepro.restaurant.RestaurantRepository;
import com.pedepro.support.AbstractPostgresIT;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles({"test", "dev"})
class DevDataSeederIT extends AbstractPostgresIT {

    @Autowired
    private DevDataSeeder devDataSeeder;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private MenuItemRepository menuItemRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @AfterEach
    void resetDatabase() {
        cleanDatabase();
    }

    @Test
    void seedsTwoDemoRestaurantsIdempotentlyWithHashedPasswords() {
        cleanDatabase();

        devDataSeeder.seedIfAbsent();

        assertThat(restaurantRepository.count()).isEqualTo(2L);
        assertThat(userRepository.count()).isEqualTo(2L);
        assertThat(categoryRepository.count()).isEqualTo(6L);
        assertThat(menuItemRepository.count()).isEqualTo(15L);

        User ze = userRepository.findByEmailIgnoreCase("ze@burgerdoze.com.br").orElseThrow();
        User marina = userRepository
                .findByEmailIgnoreCase("marina@acaidapraca.com.br")
                .orElseThrow();
        assertThat(ze.getPasswordHash()).isNotEqualTo("pedepro123");
        assertThat(marina.getPasswordHash()).isNotEqualTo("pedepro123");
        assertThat(passwordEncoder.matches("pedepro123", ze.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches("pedepro123", marina.getPasswordHash()))
                .isTrue();

        devDataSeeder.seedIfAbsent();

        assertThat(restaurantRepository.count()).isEqualTo(2L);
        assertThat(userRepository.count()).isEqualTo(2L);
        assertThat(categoryRepository.count()).isEqualTo(6L);
        assertThat(menuItemRepository.count()).isEqualTo(15L);
    }

    @Test
    void servesIsolatedMenusForBothSeededRestaurantsOverHttp() throws Exception {
        cleanDatabase();
        devDataSeeder.seedIfAbsent();

        mockMvc.perform(get("/api/v1/restaurants/burger-do-ze/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurant.name").value("Burger do Zé"))
                .andExpect(jsonPath("$.categories.length()").value(3))
                .andExpect(jsonPath("$.categories[0].name").value("Acompanhamentos"))
                .andExpect(jsonPath("$.categories[0].items.length()").value(2))
                .andExpect(jsonPath("$.categories[1].name").value("Bebidas"))
                .andExpect(jsonPath("$.categories[1].items.length()").value(2))
                .andExpect(jsonPath("$.categories[2].name").value("Burgers Artesanais"))
                .andExpect(jsonPath("$.categories[2].items.length()").value(4))
                .andExpect(jsonPath("$.categories[*].items[*]").isArray())
                .andExpect(content().string(not(containsString("Açaí"))))
                .andExpect(content().string(not(containsString("Água de Coco"))));

        mockMvc.perform(get("/api/v1/restaurants/acai-da-praca/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restaurant.name").value("Açaí da Praça"))
                .andExpect(jsonPath("$.categories.length()").value(3))
                .andExpect(jsonPath("$.categories[0].name").value("Bebidas"))
                .andExpect(jsonPath("$.categories[0].items.length()").value(2))
                .andExpect(jsonPath("$.categories[1].name").value("Cremes & Vitaminas"))
                .andExpect(jsonPath("$.categories[1].items.length()").value(2))
                .andExpect(jsonPath("$.categories[2].name").value("Tigelas de Açaí"))
                .andExpect(jsonPath("$.categories[2].items.length()").value(3))
                .andExpect(content().string(not(containsString("X-Bacon"))))
                .andExpect(content().string(not(containsString("Refrigerante"))));
    }
}
