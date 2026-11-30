package com.freshmart.model;

import com.freshmart.billing.BillingService;
import com.freshmart.exception.InsufficientStockException;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.state.OrderState;
import com.freshmart.model.state.PlacedState;
import com.freshmart.pricing.PricingCatalogue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Builder pattern: all rules are checked before the order is created. */
public class OrderBuilder {
    private final LocalDate today;
    private final PricingCatalogue pricing;
    private final Map<Product, Integer> selections = new LinkedHashMap<>();
    private Customer customer;
    private LocalDate deliveryDate;
    private DeliverySlot deliverySlot;
    private OrderState initialState = new PlacedState();

    public OrderBuilder(LocalDate today, PricingCatalogue pricing) {
        this.today = today;
        this.pricing = pricing;
    }

    public OrderBuilder customer(Customer customer) {
        this.customer = customer;
        return this;
    }

    public OrderBuilder addProduct(Product product, int quantity) {
        if (quantity <= 0) throw new ValidationException("Quantity for " + product.getName() + " must be at least 1.");
        selections.merge(product, quantity, Integer::sum);
        return this;
    }

    public OrderBuilder deliveryDate(LocalDate date) {
        this.deliveryDate = date;
        return this;
    }

    public OrderBuilder deliverySlot(DeliverySlot slot) {
        this.deliverySlot = slot;
        return this;
    }

    public OrderBuilder initialState(OrderState state) {
        this.initialState = state;
        return this;
    }

    public Order build(Supplier<String> orderIds, LocalDateTime placedAt) {
        if (customer == null) throw new ValidationException("An order needs a registered customer.");
        validateDelivery();
        List<OrderItem> items = validatedItems();
        if (initialState == null || initialState.status() != OrderStatus.PLACED) {
            throw new ValidationException("A new order must start as Placed.");
        }
        Bill bill = BillingService.calculate(items, pricing);
        BillingService.checkMinimumOrder(items, bill, pricing);
        return new Order(orderIds.get(), customer.getNic(), items, placedAt,
                deliveryDate, deliverySlot, bill, initialState);
    }

    private void validateDelivery() {
        if (deliveryDate == null) throw new ValidationException("Please select a delivery date.");
        if (deliverySlot == null) throw new ValidationException("Please select a delivery time slot.");
        if (deliveryDate.isBefore(today)) throw new ValidationException("The delivery date cannot be in the past.");
        if (deliveryDate.isEqual(today)) {
            throw new ValidationException("Same-day delivery is not available. Please choose tomorrow or later.");
        }
    }

    private List<OrderItem> validatedItems() {
        if (selections.isEmpty()) throw new ValidationException("An order must contain at least one product.");
        List<OrderItem> items = new ArrayList<>();
        selections.forEach((product, quantity) -> {
            if (!product.getStockStatus().isOrderable()) {
                throw new ValidationException(product.getName() + " cannot be ordered because it is "
                        + product.getStockStatus() + ". Only In Stock products can be ordered.");
            }
            if (quantity > product.getStockQuantity()) {
                throw new InsufficientStockException(product.getName(), quantity, product.getStockQuantity());
            }
            items.add(OrderItem.of(product, quantity));
        });
        return items;
    }
}
