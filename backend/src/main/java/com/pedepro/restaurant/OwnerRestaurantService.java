package com.pedepro.restaurant;

import com.pedepro.common.exception.ResourceNotFoundException;
import com.pedepro.menu.MenuItemRepository;
import com.pedepro.restaurant.dto.RestaurantSettingsResponse;
import com.pedepro.restaurant.dto.UpdateRestaurantRequest;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OwnerRestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;

    public OwnerRestaurantService(RestaurantRepository restaurantRepository, MenuItemRepository menuItemRepository) {
        this.restaurantRepository = restaurantRepository;
        this.menuItemRepository = menuItemRepository;
    }

    @Transactional(readOnly = true)
    public RestaurantSettingsResponse getSettings(UUID restaurantId) {
        Restaurant restaurant = findRestaurantOrThrow(restaurantId);
        return toResponse(restaurant);
    }

    @Transactional
    public RestaurantSettingsResponse updateSettings(UUID restaurantId, UpdateRestaurantRequest request) {
        Restaurant restaurant = findRestaurantOrThrow(restaurantId);

        if (request.name() != null) {
            restaurant.setName(request.name().trim());
        }
        if (request.whatsapp() != null) {
            restaurant.setWhatsapp(request.whatsapp().trim());
        }
        if (request.deliveryFee() != null) {
            restaurant.setDeliveryFee(request.deliveryFee());
        }
        if (request.open() != null) {
            restaurant.setOpen(request.open());
        }

        restaurantRepository.save(restaurant);
        return toResponse(restaurant);
    }

    private Restaurant findRestaurantOrThrow(UUID restaurantId) {
        return restaurantRepository
                .findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));
    }

    private RestaurantSettingsResponse toResponse(Restaurant restaurant) {
        long activeCount = menuItemRepository.countByRestaurantIdAndDeletedAtIsNull(restaurant.getId());
        Integer maxItems = restaurant.getPlan() == PlanType.FREE ? PlanType.FREE_MAX_ACTIVE_ITEMS : null;
        return new RestaurantSettingsResponse(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getSlug(),
                restaurant.getPlan(),
                restaurant.getWhatsapp(),
                restaurant.getDeliveryFee(),
                restaurant.isOpen(),
                activeCount,
                maxItems);
    }
}
