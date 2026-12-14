package com.pedepro.menu;

import com.pedepro.common.exception.ResourceNotFoundException;
import com.pedepro.menu.dto.PublicCategoryDto;
import com.pedepro.menu.dto.PublicMenuItemDto;
import com.pedepro.menu.dto.PublicMenuResponse;
import com.pedepro.menu.dto.RestaurantSummary;
import com.pedepro.restaurant.Restaurant;
import com.pedepro.restaurant.RestaurantRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicMenuService {

    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;

    public PublicMenuService(RestaurantRepository restaurantRepository, MenuItemRepository menuItemRepository) {
        this.restaurantRepository = restaurantRepository;
        this.menuItemRepository = menuItemRepository;
    }

    @Transactional(readOnly = true)
    public PublicMenuResponse getPublicMenu(String slug) {
        String normalizedSlug = slug == null ? "" : slug.trim().toLowerCase(Locale.ROOT);
        Restaurant restaurant = restaurantRepository
                .findBySlug(normalizedSlug)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found for slug: " + normalizedSlug));

        List<MenuItem> activeItems = menuItemRepository.findActiveWithCategoryByRestaurantId(restaurant.getId());

        Map<UUID, CategoryBuilder> categoriesById = new LinkedHashMap<>();
        for (MenuItem item : activeItems) {
            Category category = item.getCategory();
            CategoryBuilder builder =
                    categoriesById.computeIfAbsent(category.getId(), id -> new CategoryBuilder(id, category.getName()));
            builder.items.add(new PublicMenuItemDto(
                    item.getId(),
                    item.getName(),
                    item.getDescription(),
                    item.getPrice(),
                    item.getImageUrl(),
                    item.isAvailable()));
        }

        List<PublicCategoryDto> categories =
                categoriesById.values().stream().map(CategoryBuilder::build).toList();

        RestaurantSummary summary = new RestaurantSummary(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getSlug(),
                restaurant.getWhatsapp(),
                restaurant.getDeliveryFee(),
                restaurant.isOpen());

        return new PublicMenuResponse(summary, categories);
    }

    private static final class CategoryBuilder {
        private final UUID id;
        private final String name;
        private final List<PublicMenuItemDto> items = new ArrayList<>();

        private CategoryBuilder(UUID id, String name) {
            this.id = id;
            this.name = name;
        }

        private PublicCategoryDto build() {
            return new PublicCategoryDto(id, name, List.copyOf(items));
        }
    }
}
