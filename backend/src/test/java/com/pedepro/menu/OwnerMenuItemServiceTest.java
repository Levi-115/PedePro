package com.pedepro.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.pedepro.common.exception.BusinessRuleException;
import com.pedepro.common.exception.ResourceNotFoundException;
import com.pedepro.menu.dto.CreateMenuItemRequest;
import com.pedepro.menu.dto.OwnerMenuItemDto;
import com.pedepro.restaurant.PlanType;
import com.pedepro.restaurant.Restaurant;
import com.pedepro.restaurant.RestaurantRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class OwnerMenuItemServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-25T12:00:00Z");

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private MenuItemRepository menuItemRepository;

    private OwnerMenuItemService service;

    @BeforeEach
    void setUp() {
        service = new OwnerMenuItemService(
                restaurantRepository, categoryRepository, menuItemRepository, Clock.fixed(FIXED_NOW, ZoneOffset.UTC));
    }

    @Test
    void allows30thItemOnFreePlanAndBlocks31stItem() {
        UUID restaurantId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        Restaurant free = new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true);
        ReflectionTestUtils.setField(free, "id", restaurantId);
        Category category = new Category(free, "Burgers");
        ReflectionTestUtils.setField(category, "id", categoryId);

        when(restaurantRepository.findByIdForUpdate(restaurantId)).thenReturn(Optional.of(free));
        when(categoryRepository.findByIdAndRestaurantId(categoryId, restaurantId))
                .thenReturn(Optional.of(category));
        when(menuItemRepository.save(any(MenuItem.class))).thenAnswer(inv -> {
            MenuItem saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            return saved;
        });

        when(menuItemRepository.countByRestaurantIdAndDeletedAtIsNull(restaurantId))
                .thenReturn(29L);
        OwnerMenuItemDto thirtieth = service.create(
                restaurantId,
                new CreateMenuItemRequest(categoryId, "Item 30", "Desc", new BigDecimal("19.90"), null, null));
        assertThat(thirtieth.available()).isTrue();

        when(menuItemRepository.countByRestaurantIdAndDeletedAtIsNull(restaurantId))
                .thenReturn(30L);
        assertThatThrownBy(() -> service.create(
                        restaurantId,
                        new CreateMenuItemRequest(categoryId, "Item 31", "Desc", new BigDecimal("19.90"), null, true)))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(
                        ex -> assertThat(((BusinessRuleException) ex).getCode()).isEqualTo("PLAN_LIMIT_EXCEEDED"));
    }

    @Test
    void allowsMoreThan30ItemsOnProPlan() {
        UUID restaurantId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        Restaurant pro = new Restaurant(
                "Açaí da Praça", "acai-da-praca", PlanType.PRO, "5585988882222", new BigDecimal("5.00"), true);
        ReflectionTestUtils.setField(pro, "id", restaurantId);
        Category category = new Category(pro, "Tigelas");
        ReflectionTestUtils.setField(category, "id", categoryId);

        when(restaurantRepository.findByIdForUpdate(restaurantId)).thenReturn(Optional.of(pro));
        when(menuItemRepository.countByRestaurantIdAndDeletedAtIsNull(restaurantId))
                .thenReturn(35L);
        when(categoryRepository.findByIdAndRestaurantId(categoryId, restaurantId))
                .thenReturn(Optional.of(category));
        when(menuItemRepository.save(any(MenuItem.class))).thenAnswer(inv -> {
            MenuItem saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            return saved;
        });

        OwnerMenuItemDto created = service.create(
                restaurantId,
                new CreateMenuItemRequest(
                        categoryId,
                        "Tigela 1L",
                        "  ",
                        new BigDecimal("42.00"),
                        "https://cdn.pedepro.app/acai.jpg",
                        true));

        assertThat(created.description()).isNull();
        assertThat(created.imageUrl()).isEqualTo("https://cdn.pedepro.app/acai.jpg");
    }

    @Test
    void softDeleteMarksDeletedAtUsingClockAndDisablesAvailability() {
        UUID restaurantId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        Restaurant restaurant = new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true);
        Category category = new Category(restaurant, "Burgers");
        MenuItem item = new MenuItem(restaurant, category, "X-Bacon", null, new BigDecimal("30.00"), null, true);
        ReflectionTestUtils.setField(item, "id", itemId);

        when(menuItemRepository.findByIdAndRestaurantIdAndDeletedAtIsNull(itemId, restaurantId))
                .thenReturn(Optional.of(item));
        when(menuItemRepository.save(any(MenuItem.class))).thenAnswer(inv -> inv.getArgument(0));

        service.softDelete(restaurantId, itemId);

        assertThat(item.isDeleted()).isTrue();
        assertThat(item.getDeletedAt()).isEqualTo(FIXED_NOW);
        assertThat(item.isAvailable()).isFalse();
    }

    @Test
    void rejectsForeignCategoryOnCreate() {
        UUID restaurantId = UUID.randomUUID();
        UUID foreignCategoryId = UUID.randomUUID();
        Restaurant restaurant = new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true);
        ReflectionTestUtils.setField(restaurant, "id", restaurantId);

        when(restaurantRepository.findByIdForUpdate(restaurantId)).thenReturn(Optional.of(restaurant));
        when(menuItemRepository.countByRestaurantIdAndDeletedAtIsNull(restaurantId))
                .thenReturn(0L);
        when(categoryRepository.findByIdAndRestaurantId(foreignCategoryId, restaurantId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(
                        restaurantId,
                        new CreateMenuItemRequest(
                                foreignCategoryId, "Item", null, new BigDecimal("10.00"), null, true)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
