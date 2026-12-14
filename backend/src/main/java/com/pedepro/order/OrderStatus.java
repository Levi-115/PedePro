package com.pedepro.order;

public enum OrderStatus {
    NEW,
    CONFIRMED,
    PREPARING,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED;

    public boolean canTransitionTo(OrderStatus next, FulfillmentType fulfillment) {
        if (next == null || fulfillment == null) {
            return false;
        }
        return switch (this) {
            case NEW -> next == CONFIRMED || next == CANCELLED;
            case CONFIRMED -> next == PREPARING || next == CANCELLED;
            case PREPARING ->
                next == CANCELLED
                        || (fulfillment == FulfillmentType.DELIVERY && next == OUT_FOR_DELIVERY)
                        || (fulfillment == FulfillmentType.PICKUP && next == DELIVERED);
            case OUT_FOR_DELIVERY -> next == DELIVERED || next == CANCELLED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    public boolean isTerminal() {
        return this == DELIVERED || this == CANCELLED;
    }
}
