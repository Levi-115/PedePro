package com.pedepro.order;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    Optional<Order> findByRestaurantIdAndPublicCode(UUID restaurantId, String publicCode);

    Optional<Order> findByIdAndRestaurantId(UUID id, UUID restaurantId);

    List<Order> findAllByRestaurantIdOrderByCreatedAtDesc(UUID restaurantId);

    List<Order> findAllByRestaurantIdAndStatusOrderByCreatedAtDesc(UUID restaurantId, OrderStatus status);
}
