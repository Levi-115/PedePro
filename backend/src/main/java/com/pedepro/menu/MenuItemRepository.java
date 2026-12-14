package com.pedepro.menu;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MenuItemRepository extends JpaRepository<MenuItem, UUID> {

    List<MenuItem> findAllByRestaurantIdAndDeletedAtIsNullOrderByNameAsc(UUID restaurantId);

    Optional<MenuItem> findByIdAndRestaurantIdAndDeletedAtIsNull(UUID id, UUID restaurantId);

    long countByRestaurantIdAndDeletedAtIsNull(UUID restaurantId);

    List<MenuItem> findAllByRestaurantIdAndIdInAndDeletedAtIsNull(UUID restaurantId, Collection<UUID> ids);
}
