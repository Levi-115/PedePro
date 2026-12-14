package com.pedepro.order;

import com.pedepro.common.exception.BusinessRuleException;
import com.pedepro.restaurant.Restaurant;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "restaurant_id", nullable = false)
    private Restaurant restaurant;

    @Column(name = "public_code", nullable = false, length = 16)
    private String publicCode;

    @Column(name = "customer_name", nullable = false, length = 120)
    private String customerName;

    @Column(name = "customer_phone", nullable = false, length = 25)
    private String customerPhone;

    @Column(name = "address", length = 300)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(name = "fulfillment", nullable = false, length = 20)
    private FulfillmentType fulfillment;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    private OrderStatus status;

    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "delivery_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal deliveryFee;

    @Column(name = "total", nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {}

    public Order(
            Restaurant restaurant,
            String publicCode,
            String customerName,
            String customerPhone,
            String address,
            FulfillmentType fulfillment,
            BigDecimal subtotal,
            BigDecimal deliveryFee) {
        this.restaurant = Objects.requireNonNull(restaurant, "restaurant must not be null");
        this.publicCode = Objects.requireNonNull(publicCode, "publicCode must not be null");
        this.customerName = Objects.requireNonNull(customerName, "customerName must not be null");
        this.customerPhone = Objects.requireNonNull(customerPhone, "customerPhone must not be null");
        this.address = address;
        this.fulfillment = Objects.requireNonNull(fulfillment, "fulfillment must not be null");
        this.status = OrderStatus.NEW;
        this.subtotal =
                Objects.requireNonNull(subtotal, "subtotal must not be null").setScale(2, RoundingMode.HALF_UP);
        this.deliveryFee = Objects.requireNonNull(deliveryFee, "deliveryFee must not be null")
                .setScale(2, RoundingMode.HALF_UP);
        this.total = this.subtotal.add(this.deliveryFee).setScale(2, RoundingMode.HALF_UP);
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void addItem(OrderItem item) {
        Objects.requireNonNull(item, "item must not be null");
        item.assignOrder(this);
        this.items.add(item);
    }

    public void transitionTo(OrderStatus nextStatus) {
        if (!this.status.canTransitionTo(nextStatus, this.fulfillment)) {
            throw new BusinessRuleException(
                    "INVALID_ORDER_STATUS_TRANSITION",
                    "Cannot transition order from " + this.status + " to " + nextStatus + " for " + this.fulfillment);
        }
        this.status = nextStatus;
    }

    public UUID getId() {
        return id;
    }

    public Restaurant getRestaurant() {
        return restaurant;
    }

    public String getPublicCode() {
        return publicCode;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public String getAddress() {
        return address;
    }

    public FulfillmentType getFulfillment() {
        return fulfillment;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDeliveryFee() {
        return deliveryFee;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Order other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
