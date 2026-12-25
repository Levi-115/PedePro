package com.pedepro.restaurant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.pedepro.common.exception.ResourceNotFoundException;
import com.pedepro.menu.MenuItemRepository;
import com.pedepro.restaurant.dto.RestaurantSettingsResponse;
import com.pedepro.restaurant.dto.UpdateRestaurantRequest;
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
class OwnerRestaurantServiceTest {

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private MenuItemRepository menuItemRepository;

    @InjectMocks
    private OwnerRestaurantService ownerRestaurantService;

    @Test
    void returnsQuotaLimitForFreePlanAndUnlimitedForProPlan() {
        UUID freeId = UUID.randomUUID();
        Restaurant free = new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true);
        ReflectionTestUtils.setField(free, "id", freeId);

        UUID proId = UUID.randomUUID();
        Restaurant pro = new Restaurant(
                "Açaí da Praça", "acai-da-praca", PlanType.PRO, "5585988882222", new BigDecimal("5.00"), true);
        ReflectionTestUtils.setField(pro, "id", proId);

        when(restaurantRepository.findById(freeId)).thenReturn(Optional.of(free));
        when(menuItemRepository.countByRestaurantIdAndDeletedAtIsNull(freeId)).thenReturn(12L);
        when(restaurantRepository.findById(proId)).thenReturn(Optional.of(pro));
        when(menuItemRepository.countByRestaurantIdAndDeletedAtIsNull(proId)).thenReturn(45L);

        RestaurantSettingsResponse freeSettings = ownerRestaurantService.getSettings(freeId);
        RestaurantSettingsResponse proSettings = ownerRestaurantService.getSettings(proId);

        assertThat(freeSettings.activeMenuItemCount()).isEqualTo(12L);
        assertThat(freeSettings.maxActiveMenuItems()).isEqualTo(30);
        assertThat(proSettings.activeMenuItemCount()).isEqualTo(45L);
        assertThat(proSettings.maxActiveMenuItems()).isNull();
    }

    @Test
    void partiallyUpdatesOnlyProvidedFields() {
        UUID restaurantId = UUID.randomUUID();
        Restaurant restaurant = new Restaurant(
                "Burger do Zé", "burger-do-ze", PlanType.FREE, "5511999991111", new BigDecimal("6.50"), true);
        ReflectionTestUtils.setField(restaurant, "id", restaurantId);

        when(restaurantRepository.findById(restaurantId)).thenReturn(Optional.of(restaurant));
        when(restaurantRepository.save(any(Restaurant.class))).thenAnswer(inv -> inv.getArgument(0));
        when(menuItemRepository.countByRestaurantIdAndDeletedAtIsNull(restaurantId))
                .thenReturn(8L);

        RestaurantSettingsResponse updated = ownerRestaurantService.updateSettings(
                restaurantId, new UpdateRestaurantRequest(null, null, new BigDecimal("8.00"), false));

        assertThat(updated.name()).isEqualTo("Burger do Zé");
        assertThat(updated.whatsapp()).isEqualTo("5511999991111");
        assertThat(updated.deliveryFee()).isEqualByComparingTo("8.00");
        assertThat(updated.open()).isFalse();
    }

    @Test
    void throwsNotFoundWhenRestaurantMissing() {
        UUID missingId = UUID.randomUUID();
        when(restaurantRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ownerRestaurantService.getSettings(missingId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
