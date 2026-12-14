package com.pedepro.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pedepro.common.exception.ResourceNotFoundException;
import com.pedepro.menu.dto.PublicMenuResponse;
import com.pedepro.restaurant.PlanType;
import com.pedepro.restaurant.Restaurant;
import com.pedepro.restaurant.RestaurantRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PublicMenuServiceTest {

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private MenuItemRepository menuItemRepository;

    @InjectMocks
    private PublicMenuService publicMenuService;

    @Test
    void groupsActiveItemsByCategoryIncludingUnavailableItems() {
        UUID restaurantId = UUID.randomUUID();
        Restaurant restaurant = new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true);
        ReflectionTestUtils.setField(restaurant, "id", restaurantId);

        Category drinks = new Category(restaurant, "Bebidas");
        ReflectionTestUtils.setField(drinks, "id", UUID.randomUUID());

        Category burgers = new Category(restaurant, "Burgers Artesanais");
        ReflectionTestUtils.setField(burgers, "id", UUID.randomUUID());

        MenuItem soda = new MenuItem(
                restaurant, drinks, "Refrigerante Lata 350ml", "Gelado", new BigDecimal("7.00"), null, true);
        ReflectionTestUtils.setField(soda, "id", UUID.randomUUID());

        MenuItem veganBurger = new MenuItem(
                restaurant, burgers, "Burger Vegano Grão-de-Bico", "Artesanal", new BigDecimal("29.90"), null, false);
        ReflectionTestUtils.setField(veganBurger, "id", UUID.randomUUID());

        MenuItem xBacon =
                new MenuItem(restaurant, burgers, "X-Bacon do Zé", "Blend 180g", new BigDecimal("32.90"), null, true);
        ReflectionTestUtils.setField(xBacon, "id", UUID.randomUUID());

        when(restaurantRepository.findBySlug("burger-do-ze")).thenReturn(Optional.of(restaurant));
        when(menuItemRepository.findActiveWithCategoryByRestaurantId(restaurantId))
                .thenReturn(List.of(soda, veganBurger, xBacon));

        PublicMenuResponse response = publicMenuService.getPublicMenu("burger-do-ze");

        assertThat(response.restaurant().id()).isEqualTo(restaurantId);
        assertThat(response.restaurant().name()).isEqualTo("Burger do Zé");
        assertThat(response.restaurant().slug()).isEqualTo("burger-do-ze");
        assertThat(response.restaurant().whatsapp()).isEqualTo("5511999991111");
        assertThat(response.restaurant().deliveryFee()).isEqualByComparingTo("6.50");
        assertThat(response.restaurant().open()).isTrue();

        assertThat(response.categories()).hasSize(2);
        assertThat(response.categories().get(0).name()).isEqualTo("Bebidas");
        assertThat(response.categories().get(0).items()).hasSize(1);
        assertThat(response.categories().get(0).items().get(0).name()).isEqualTo("Refrigerante Lata 350ml");

        assertThat(response.categories().get(1).name()).isEqualTo("Burgers Artesanais");
        assertThat(response.categories().get(1).items()).hasSize(2);
        assertThat(response.categories().get(1).items().get(0).available()).isFalse();
        assertThat(response.categories().get(1).items().get(1).available()).isTrue();
    }

    @Test
    void normalizesSlugBeforeLookup() {
        UUID restaurantId = UUID.randomUUID();
        Restaurant restaurant = new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true);
        ReflectionTestUtils.setField(restaurant, "id", restaurantId);

        when(restaurantRepository.findBySlug("burger-do-ze")).thenReturn(Optional.of(restaurant));
        when(menuItemRepository.findActiveWithCategoryByRestaurantId(restaurantId))
                .thenReturn(List.of());

        publicMenuService.getPublicMenu("  Burger-Do-Ze  ");

        verify(restaurantRepository).findBySlug("burger-do-ze");
    }

    @Test
    void returnsEmptyCategoriesWhenRestaurantHasNoActiveItems() {
        UUID restaurantId = UUID.randomUUID();
        Restaurant restaurant = new Restaurant(
                "Açaí da Praça", "acai-da-praca", PlanType.PRO, "5585988882222", new BigDecimal("5.00"), false);
        ReflectionTestUtils.setField(restaurant, "id", restaurantId);

        when(restaurantRepository.findBySlug("acai-da-praca")).thenReturn(Optional.of(restaurant));
        when(menuItemRepository.findActiveWithCategoryByRestaurantId(restaurantId))
                .thenReturn(List.of());

        PublicMenuResponse response = publicMenuService.getPublicMenu("acai-da-praca");

        assertThat(response.restaurant().open()).isFalse();
        assertThat(response.categories()).isEmpty();
    }

    @Test
    void throwsResourceNotFoundWhenSlugDoesNotExist() {
        when(restaurantRepository.findBySlug("inexistente")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> publicMenuService.getPublicMenu("Inexistente"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("inexistente");
    }
}
