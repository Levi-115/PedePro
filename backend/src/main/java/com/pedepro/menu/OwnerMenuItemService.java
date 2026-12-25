package com.pedepro.menu;

import com.pedepro.common.exception.BusinessRuleException;
import com.pedepro.common.exception.ResourceNotFoundException;
import com.pedepro.menu.dto.CreateMenuItemRequest;
import com.pedepro.menu.dto.OwnerMenuItemDto;
import com.pedepro.menu.dto.UpdateMenuItemRequest;
import com.pedepro.restaurant.PlanType;
import com.pedepro.restaurant.Restaurant;
import com.pedepro.restaurant.RestaurantRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OwnerMenuItemService {

    private final RestaurantRepository restaurantRepository;
    private final CategoryRepository categoryRepository;
    private final MenuItemRepository menuItemRepository;
    private final Clock clock;

    public OwnerMenuItemService(
            RestaurantRepository restaurantRepository,
            CategoryRepository categoryRepository,
            MenuItemRepository menuItemRepository,
            Clock clock) {
        this.restaurantRepository = restaurantRepository;
        this.categoryRepository = categoryRepository;
        this.menuItemRepository = menuItemRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<OwnerMenuItemDto> list(UUID restaurantId) {
        return menuItemRepository.findActiveWithCategoryByRestaurantId(restaurantId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public OwnerMenuItemDto create(UUID restaurantId, CreateMenuItemRequest request) {
        Restaurant restaurant = restaurantRepository
                .findByIdForUpdate(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        long activeItemCount = menuItemRepository.countByRestaurantIdAndDeletedAtIsNull(restaurantId);
        if (restaurant.getPlan().isItemLimitReached(activeItemCount)) {
            throw new BusinessRuleException(
                    "PLAN_LIMIT_EXCEEDED",
                    "Free plan allows at most "
                            + PlanType.FREE_MAX_ACTIVE_ITEMS
                            + " active menu items. Upgrade to Pro for unlimited items.");
        }

        Category category = categoryRepository
                .findByIdAndRestaurantId(request.categoryId(), restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        boolean available = request.available() != null ? request.available() : true;
        MenuItem saved = menuItemRepository.save(new MenuItem(
                restaurant,
                category,
                request.name().trim(),
                normalizeOptional(request.description()),
                request.price(),
                normalizeOptional(request.imageUrl()),
                available));

        return toDto(saved);
    }

    @Transactional
    public OwnerMenuItemDto update(UUID restaurantId, UUID itemId, UpdateMenuItemRequest request) {
        MenuItem item = menuItemRepository
                .findActiveWithCategoryByIdAndRestaurantId(itemId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found"));

        if (request.categoryId() != null) {
            Category category = categoryRepository
                    .findByIdAndRestaurantId(request.categoryId(), restaurantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            item.setCategory(category);
        }
        if (request.name() != null) {
            item.setName(request.name().trim());
        }
        if (request.description() != null) {
            item.setDescription(normalizeOptional(request.description()));
        }
        if (request.price() != null) {
            item.setPrice(request.price());
        }
        if (request.imageUrl() != null) {
            item.setImageUrl(normalizeOptional(request.imageUrl()));
        }
        if (request.available() != null) {
            item.setAvailable(request.available());
        }

        return toDto(menuItemRepository.save(item));
    }

    @Transactional
    public void softDelete(UUID restaurantId, UUID itemId) {
        MenuItem item = menuItemRepository
                .findByIdAndRestaurantIdAndDeletedAtIsNull(itemId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found"));

        item.softDelete(clock.instant());
        menuItemRepository.save(item);
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private OwnerMenuItemDto toDto(MenuItem item) {
        return new OwnerMenuItemDto(
                item.getId(),
                item.getCategory().getId(),
                item.getCategory().getName(),
                item.getName(),
                item.getDescription(),
                item.getPrice(),
                item.getImageUrl(),
                item.isAvailable(),
                item.getCreatedAt(),
                item.getUpdatedAt());
    }
}
