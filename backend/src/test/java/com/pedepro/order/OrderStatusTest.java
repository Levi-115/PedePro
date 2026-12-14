package com.pedepro.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pedepro.common.exception.BusinessRuleException;
import com.pedepro.restaurant.PlanType;
import com.pedepro.restaurant.Restaurant;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class OrderStatusTest {

    @Test
    void allowsFullDeliveryLifecycle() {
        assertThat(OrderStatus.NEW.canTransitionTo(OrderStatus.CONFIRMED, FulfillmentType.DELIVERY))
                .isTrue();
        assertThat(OrderStatus.CONFIRMED.canTransitionTo(OrderStatus.PREPARING, FulfillmentType.DELIVERY))
                .isTrue();
        assertThat(OrderStatus.PREPARING.canTransitionTo(OrderStatus.OUT_FOR_DELIVERY, FulfillmentType.DELIVERY))
                .isTrue();
        assertThat(OrderStatus.OUT_FOR_DELIVERY.canTransitionTo(OrderStatus.DELIVERED, FulfillmentType.DELIVERY))
                .isTrue();
    }

    @Test
    void allowsPickupLifecycleAndRejectsOutForDelivery() {
        assertThat(OrderStatus.PREPARING.canTransitionTo(OrderStatus.DELIVERED, FulfillmentType.PICKUP))
                .isTrue();
        assertThat(OrderStatus.PREPARING.canTransitionTo(OrderStatus.OUT_FOR_DELIVERY, FulfillmentType.PICKUP))
                .isFalse();
        assertThat(OrderStatus.PREPARING.canTransitionTo(OrderStatus.DELIVERED, FulfillmentType.DELIVERY))
                .isFalse();
    }

    @Test
    void allowsCancellationFromNonTerminalStatesOnly() {
        assertThat(OrderStatus.NEW.canTransitionTo(OrderStatus.CANCELLED, FulfillmentType.DELIVERY))
                .isTrue();
        assertThat(OrderStatus.CONFIRMED.canTransitionTo(OrderStatus.CANCELLED, FulfillmentType.PICKUP))
                .isTrue();
        assertThat(OrderStatus.PREPARING.canTransitionTo(OrderStatus.CANCELLED, FulfillmentType.DELIVERY))
                .isTrue();
        assertThat(OrderStatus.OUT_FOR_DELIVERY.canTransitionTo(OrderStatus.CANCELLED, FulfillmentType.DELIVERY))
                .isTrue();

        assertThat(OrderStatus.DELIVERED.isTerminal()).isTrue();
        assertThat(OrderStatus.CANCELLED.isTerminal()).isTrue();

        for (OrderStatus target : OrderStatus.values()) {
            assertThat(OrderStatus.DELIVERED.canTransitionTo(target, FulfillmentType.DELIVERY))
                    .isFalse();
            assertThat(OrderStatus.CANCELLED.canTransitionTo(target, FulfillmentType.PICKUP))
                    .isFalse();
        }
    }

    @Test
    void rejectsNullArguments() {
        assertThat(OrderStatus.NEW.canTransitionTo(null, FulfillmentType.DELIVERY))
                .isFalse();
        assertThat(OrderStatus.NEW.canTransitionTo(OrderStatus.CONFIRMED, null)).isFalse();
    }

    @Test
    void orderEntityEnforcesStateMachineTransitions() {
        Restaurant restaurant = new Restaurant(
                "Burger do Ze", "burger-do-ze", PlanType.FREE, "5511999999999", new BigDecimal("6.50"), true);
        Order order = new Order(
                restaurant,
                "PP-1001",
                "Maria",
                "5511988887777",
                "Rua das Flores, 123",
                FulfillmentType.DELIVERY,
                new BigDecimal("35.00"),
                new BigDecimal("6.50"));

        order.transitionTo(OrderStatus.CONFIRMED);
        order.transitionTo(OrderStatus.PREPARING);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PREPARING);
        assertThat(order.getTotal()).isEqualByComparingTo("41.50");

        assertThatThrownBy(() -> order.transitionTo(OrderStatus.DELIVERED))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(ex -> assertThat(((BusinessRuleException) ex).getCode())
                        .isEqualTo("INVALID_ORDER_STATUS_TRANSITION"));
    }
}
