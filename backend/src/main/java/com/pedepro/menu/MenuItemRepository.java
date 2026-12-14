package com.pedepro.menu;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MenuItemRepository extends JpaRepository<MenuItem, UUID> {

    List<MenuItem> findAllByRestaurantIdAndDeletedAtIsNullOrderByNameAsc(UUID restaurantId);

    Optional<MenuItem> findByIdAndRestaurantIdAndDeletedAtIsNull(UUID id, UUID restaurantId);

    long countByRestaurantIdAndDeletedAtIsNull(UUID restaurantId);

    List<MenuItem> findAllByRestaurantIdAndIdInAndDeletedAtIsNull(UUID restaurantId, Collection<UUID> ids);

    @Query("""
            SELECT m FROM MenuItem m
            JOIN FETCH m.category c
            WHERE m.restaurant.id = :restaurantId
              AND m.deletedAt IS NULL
            ORDER BY c.name ASC, m.name ASC
            """)
    List<MenuItem> findActiveWithCategoryByRestaurantId(@Param("restaurantId") UUID restaurantId);
}
