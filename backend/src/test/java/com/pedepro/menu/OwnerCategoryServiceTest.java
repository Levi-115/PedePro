package com.pedepro.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pedepro.common.exception.BusinessRuleException;
import com.pedepro.common.exception.ConflictException;
import com.pedepro.common.exception.ResourceNotFoundException;
import com.pedepro.menu.dto.CreateCategoryRequest;
import com.pedepro.menu.dto.OwnerCategoryDto;
import com.pedepro.menu.dto.UpdateCategoryRequest;
import com.pedepro.restaurant.PlanType;
import com.pedepro.restaurant.Restaurant;
import com.pedepro.restaurant.RestaurantRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class OwnerCategoryServiceTest {

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private MenuItemRepository menuItemRepository;

    @InjectMocks
    private OwnerCategoryService ownerCategoryService;

    @Test
    void createsCategoryAndTrimsName() {
        UUID restaurantId = UUID.randomUUID();
        Restaurant restaurant = new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true);
        ReflectionTestUtils.setField(restaurant, "id", restaurantId);

        when(categoryRepository.existsByRestaurantIdAndNameIgnoreCase(restaurantId, "Burgers"))
                .thenReturn(false);
        when(restaurantRepository.findById(restaurantId)).thenReturn(Optional.of(restaurant));
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> {
            Category c = inv.getArgument(0);
            ReflectionTestUtils.setField(c, "id", UUID.randomUUID());
            return c;
        });

        OwnerCategoryDto created = ownerCategoryService.create(restaurantId, new CreateCategoryRequest("  Burgers  "));

        assertThat(created.id()).isNotNull();
        assertThat(created.name()).isEqualTo("Burgers");
    }

    @Test
    void rejectsDuplicateCategoryNameOnCreateAndRename() {
        UUID restaurantId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        Restaurant restaurant = new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true);
        Category existing = new Category(restaurant, "Bebidas");
        ReflectionTestUtils.setField(existing, "id", categoryId);

        when(categoryRepository.existsByRestaurantIdAndNameIgnoreCase(restaurantId, "Burgers"))
                .thenReturn(true);
        assertThatThrownBy(() -> ownerCategoryService.create(restaurantId, new CreateCategoryRequest("Burgers")))
                .isInstanceOf(ConflictException.class);

        when(categoryRepository.findByIdAndRestaurantId(categoryId, restaurantId))
                .thenReturn(Optional.of(existing));
        when(categoryRepository.existsByRestaurantIdAndNameIgnoreCaseAndIdNot(restaurantId, "Burgers", categoryId))
                .thenReturn(true);
        assertThatThrownBy(() ->
                        ownerCategoryService.update(restaurantId, categoryId, new UpdateCategoryRequest("Burgers")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void blocksDeleteWhenCategoryHasActiveOrHistoricalItems() {
        UUID restaurantId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        Restaurant restaurant = new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true);
        Category category = new Category(restaurant, "Burgers");
        ReflectionTestUtils.setField(category, "id", categoryId);

        when(categoryRepository.findByIdAndRestaurantId(categoryId, restaurantId))
                .thenReturn(Optional.of(category));
        when(menuItemRepository.existsByRestaurantIdAndCategoryIdAndDeletedAtIsNull(restaurantId, categoryId))
                .thenReturn(true);

        assertThatThrownBy(() -> ownerCategoryService.delete(restaurantId, categoryId))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(
                        ex -> assertThat(((BusinessRuleException) ex).getCode()).isEqualTo("CATEGORY_NOT_EMPTY"));

        when(menuItemRepository.existsByRestaurantIdAndCategoryIdAndDeletedAtIsNull(restaurantId, categoryId))
                .thenReturn(false);
        when(menuItemRepository.existsByRestaurantIdAndCategoryId(restaurantId, categoryId))
                .thenReturn(true);

        assertThatThrownBy(() -> ownerCategoryService.delete(restaurantId, categoryId))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(ex ->
                        assertThat(((BusinessRuleException) ex).getCode()).isEqualTo("CATEGORY_HAS_HISTORICAL_ITEMS"));
    }

    @Test
    void deletesEmptyCategorySuccessfully() {
        UUID restaurantId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        Restaurant restaurant = new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true);
        Category category = new Category(restaurant, "Sobremesas");
        ReflectionTestUtils.setField(category, "id", categoryId);

        when(categoryRepository.findByIdAndRestaurantId(categoryId, restaurantId))
                .thenReturn(Optional.of(category));
        when(menuItemRepository.existsByRestaurantIdAndCategoryIdAndDeletedAtIsNull(restaurantId, categoryId))
                .thenReturn(false);
        when(menuItemRepository.existsByRestaurantIdAndCategoryId(restaurantId, categoryId))
                .thenReturn(false);

        ownerCategoryService.delete(restaurantId, categoryId);

        verify(categoryRepository).delete(category);
    }

    @Test
    void throwsNotFoundWhenCategoryBelongsToAnotherTenant() {
        UUID restaurantId = UUID.randomUUID();
        UUID otherCategoryId = UUID.randomUUID();
        when(categoryRepository.findByIdAndRestaurantId(otherCategoryId, restaurantId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> ownerCategoryService.delete(restaurantId, otherCategoryId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
