package com.pedepro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pedepro.auth.User;
import com.pedepro.auth.UserRepository;
import com.pedepro.auth.UserRole;
import com.pedepro.menu.Category;
import com.pedepro.menu.CategoryRepository;
import com.pedepro.menu.MenuItem;
import com.pedepro.menu.MenuItemRepository;
import com.pedepro.order.FulfillmentType;
import com.pedepro.order.Order;
import com.pedepro.order.OrderItem;
import com.pedepro.order.OrderRepository;
import com.pedepro.order.OrderStatus;
import com.pedepro.restaurant.PlanType;
import com.pedepro.restaurant.Restaurant;
import com.pedepro.restaurant.RestaurantRepository;
import com.pedepro.support.AbstractPostgresIT;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

class SchemaAndPersistenceIT extends AbstractPostgresIT {

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private MenuItemRepository menuItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @BeforeEach
    void cleanDatabase() {
        orderRepository.deleteAllInBatch();
        menuItemRepository.deleteAllInBatch();
        categoryRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
        restaurantRepository.deleteAllInBatch();
    }

    @Test
    void persistsEntityGraphAndRespectsSoftDeletesInPostgreSql() {
        Restaurant restaurant = restaurantRepository.saveAndFlush(new Restaurant(
                "Burger do Ze", "burger-do-ze", PlanType.FREE, "5511999999999", new BigDecimal("6.50"), true));
        User owner = userRepository.saveAndFlush(
                new User(restaurant, "Ze Silva", "ze@burgerdoze.com.br", "$2a$10$hashedpassword", UserRole.OWNER));
        Category burgers = categoryRepository.saveAndFlush(new Category(restaurant, "Burgers"));

        MenuItem xBacon = menuItemRepository.saveAndFlush(new MenuItem(
                restaurant,
                burgers,
                "X-Bacon Artesanal",
                "Blend 180g, bacon crocante e queijo cheddar",
                new BigDecimal("32.90"),
                null,
                true));
        MenuItem discontinued = menuItemRepository.saveAndFlush(new MenuItem(
                restaurant, burgers, "X-Antigo", "Item descontinuado", new BigDecimal("25.00"), null, true));

        discontinued.softDelete(Instant.now());
        menuItemRepository.saveAndFlush(discontinued);

        assertThat(menuItemRepository.countByRestaurantIdAndDeletedAtIsNull(restaurant.getId()))
                .isEqualTo(1L);
        assertThat(menuItemRepository.findByIdAndRestaurantIdAndDeletedAtIsNull(
                        discontinued.getId(), restaurant.getId()))
                .isEmpty();

        Order order = new Order(
                restaurant,
                "PP-1042",
                "Ana Paula",
                "5511977776666",
                "Av. Paulista, 1000",
                FulfillmentType.DELIVERY,
                new BigDecimal("65.80"),
                new BigDecimal("6.50"));
        order.addItem(new OrderItem(xBacon, xBacon.getName(), 2, xBacon.getPrice(), "Sem cebola"));
        Order savedOrder = orderRepository.saveAndFlush(order);

        Order reloaded = orderRepository
                .findByRestaurantIdAndPublicCode(restaurant.getId(), "PP-1042")
                .orElseThrow();
        assertThat(owner.getRestaurant().getId()).isEqualTo(restaurant.getId());
        assertThat(savedOrder.getId()).isNotNull();
        assertThat(reloaded.getStatus()).isEqualTo(OrderStatus.NEW);
        assertThat(reloaded.getSubtotal()).isEqualByComparingTo("65.80");
        assertThat(reloaded.getDeliveryFee()).isEqualByComparingTo("6.50");
        assertThat(reloaded.getTotal()).isEqualByComparingTo("72.30");
    }

    @Test
    void rejectsMenuItemLinkedToAnotherTenantsCategoryAtDatabaseLevel() {
        Restaurant burger = restaurantRepository.saveAndFlush(new Restaurant(
                "Burger do Ze", "burger-do-ze", PlanType.FREE, "5511999999999", new BigDecimal("6.50"), true));
        Restaurant acai = restaurantRepository.saveAndFlush(new Restaurant(
                "Acai da Praca", "acai-da-praca", PlanType.PRO, "5511988888888", new BigDecimal("5.00"), true));
        Category acaiCategory = categoryRepository.saveAndFlush(new Category(acai, "Tigelas"));

        MenuItem crossTenantItem =
                new MenuItem(burger, acaiCategory, "Combo Invalido", null, new BigDecimal("20.00"), null, true);

        assertThatThrownBy(() -> menuItemRepository.saveAndFlush(crossTenantItem))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void enforcesPickupZeroFeeAndDeliveryAddressCheckConstraints() {
        Restaurant restaurant = restaurantRepository.saveAndFlush(new Restaurant(
                "Burger do Ze", "burger-do-ze", PlanType.FREE, "5511999999999", new BigDecimal("6.50"), true));

        Order pickupWithFee = new Order(
                restaurant,
                "PP-2001",
                "Carlos",
                "5511911112222",
                null,
                FulfillmentType.PICKUP,
                new BigDecimal("30.00"),
                new BigDecimal("6.50"));

        assertThatThrownBy(() -> orderRepository.saveAndFlush(pickupWithFee))
                .isInstanceOf(DataIntegrityViolationException.class);

        Order deliveryWithoutAddress = new Order(
                restaurant,
                "PP-2002",
                "Carlos",
                "5511911112222",
                "   ",
                FulfillmentType.DELIVERY,
                new BigDecimal("30.00"),
                new BigDecimal("6.50"));

        assertThatThrownBy(() -> orderRepository.saveAndFlush(deliveryWithoutAddress))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
