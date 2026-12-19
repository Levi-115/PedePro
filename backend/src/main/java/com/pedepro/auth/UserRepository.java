package com.pedepro.auth;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("SELECT u FROM User u JOIN FETCH u.restaurant WHERE LOWER(u.email) = LOWER(:email)")
    Optional<User> findByEmailIgnoreCaseWithRestaurant(@Param("email") String email);

    @Query("SELECT u FROM User u JOIN FETCH u.restaurant WHERE u.id = :userId AND u.restaurant.id = :restaurantId")
    Optional<User> findByIdAndRestaurantIdWithRestaurant(
            @Param("userId") UUID userId, @Param("restaurantId") UUID restaurantId);
}
