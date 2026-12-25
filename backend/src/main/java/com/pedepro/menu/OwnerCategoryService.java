package com.pedepro.menu;

import com.pedepro.common.exception.BusinessRuleException;
import com.pedepro.common.exception.ConflictException;
import com.pedepro.common.exception.ResourceNotFoundException;
import com.pedepro.menu.dto.CreateCategoryRequest;
import com.pedepro.menu.dto.OwnerCategoryDto;
import com.pedepro.menu.dto.UpdateCategoryRequest;
import com.pedepro.restaurant.Restaurant;
import com.pedepro.restaurant.RestaurantRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OwnerCategoryService {

    private final RestaurantRepository restaurantRepository;
    private final CategoryRepository categoryRepository;
    private final MenuItemRepository menuItemRepository;

    public OwnerCategoryService(
            RestaurantRepository restaurantRepository,
            CategoryRepository categoryRepository,
            MenuItemRepository menuItemRepository) {
        this.restaurantRepository = restaurantRepository;
        this.categoryRepository = categoryRepository;
        this.menuItemRepository = menuItemRepository;
    }

    @Transactional(readOnly = true)
    public List<OwnerCategoryDto> list(UUID restaurantId) {
        return categoryRepository.findAllByRestaurantIdOrderByNameAsc(restaurantId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public OwnerCategoryDto create(UUID restaurantId, CreateCategoryRequest request) {
        String trimmedName = request.name().trim();
        if (categoryRepository.existsByRestaurantIdAndNameIgnoreCase(restaurantId, trimmedName)) {
            throw new ConflictException("Category name already exists in this restaurant");
        }

        Restaurant restaurant = restaurantRepository
                .findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));

        Category saved = categoryRepository.save(new Category(restaurant, trimmedName));
        return toDto(saved);
    }

    @Transactional
    public OwnerCategoryDto update(UUID restaurantId, UUID categoryId, UpdateCategoryRequest request) {
        Category category = categoryRepository
                .findByIdAndRestaurantId(categoryId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        String trimmedName = request.name().trim();
        if (categoryRepository.existsByRestaurantIdAndNameIgnoreCaseAndIdNot(restaurantId, trimmedName, categoryId)) {
            throw new ConflictException("Category name already exists in this restaurant");
        }

        category.setName(trimmedName);
        return toDto(categoryRepository.save(category));
    }

    @Transactional
    public void delete(UUID restaurantId, UUID categoryId) {
        Category category = categoryRepository
                .findByIdAndRestaurantId(categoryId, restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        if (menuItemRepository.existsByRestaurantIdAndCategoryIdAndDeletedAtIsNull(restaurantId, categoryId)) {
            throw new BusinessRuleException(
                    "CATEGORY_NOT_EMPTY", "Cannot delete a category that still has active menu items");
        }

        if (menuItemRepository.existsByRestaurantIdAndCategoryId(restaurantId, categoryId)) {
            throw new BusinessRuleException(
                    "CATEGORY_HAS_HISTORICAL_ITEMS",
                    "Cannot delete a category still referenced by archived menu items");
        }

        categoryRepository.delete(category);
    }

    private OwnerCategoryDto toDto(Category category) {
        return new OwnerCategoryDto(category.getId(), category.getName(), category.getCreatedAt());
    }
}
