package com.freshmart.ui.customer;

import com.freshmart.notification.Notification;
import com.freshmart.pricing.PricingStrategy;
import com.freshmart.billing.BillingService;
import com.freshmart.Services;
import com.freshmart.model.Category;
import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;
import com.freshmart.ui.CustomerSession;
import com.freshmart.ui.Portals;
import com.freshmart.ui.Ui;
import com.freshmart.util.Money;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/** Customer home: order summary, category tiles showing each category's delivery rules, and recent orders. */
public class CustomerHomeView extends VBox {

    public CustomerHomeView(Services s, CustomerSession session) {
        super(18);
        setMinHeight(USE_PREF_SIZE); // scroll rather than squash on small windows
        List<Order> orders = s.orders().ordersFor(session.customer());
        long active = orders.stream().filter(Order::isActive).count();
        BigDecimal spent = orders.stream().filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .map(o -> o.getBill().finalAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);

        HBox stats = new HBox(14,
                Ui.statCard("Orders placed", String.valueOf(orders.size()), "info", () -> session.go(Portals.MY_ORDERS)),
                Ui.statCard("Active orders", String.valueOf(active), "warning", () -> session.go(Portals.MY_ORDERS)),
                Ui.statCard("Items in cart", String.valueOf(session.cart().getItemCount()), "", () -> session.go(Portals.CART)),
                Ui.statCard("Total spent", Money.format(spent), "", () -> session.go(Portals.MY_ORDERS)));

        FlowPane tiles = new FlowPane(14, 14);
        for (Category c : Category.values()) tiles.getChildren().add(categoryTile(s, session, c));

        Button shop = new Button("Browse all products");
        shop.getStyleClass().add("primary");
        shop.setOnAction(e -> session.go(Portals.SHOP));

        List<BigDecimal> rates = Arrays.stream(Category.values())
                .map(c -> s.orders().pricing().of(c).discountRate()).sorted().toList();
        Label offer = Ui.label("Spend more than " + Money.format(BillingService.DISCOUNT_THRESHOLD)
                + " on products in one order and get the category discount (" + Money.percent(rates.get(0)) + " - "
                + Money.percent(rates.get(rates.size() - 1)) + ") before tax. Same-day delivery is not available.", "hint-box");
        offer.setWrapText(true);
        offer.setMaxWidth(Double.MAX_VALUE);

        VBox recent = new VBox(8);
        if (orders.isEmpty()) recent.getChildren().add(Ui.label("You have not placed any orders yet.", "empty-state"));
        for (Order o : orders.subList(0, Math.min(3, orders.size()))) {
            recent.getChildren().add(Ui.row(14, Ui.label(o.getOrderId(), "strong"),
                    Ui.label("Delivery " + Ui.date(o.getDeliveryDate()) + ", " + o.getDeliverySlot(), "muted"),
                    Ui.spacer(), Ui.label(Money.format(o.getBill().finalAmount())), Ui.orderBadge(o.getStatus())));
        }

        // The newest notification, so a status change is visible as soon as the customer signs in.
        List<Notification> updates = s.notifications().notificationsFor(session.customer());
        Button viewUpdates = new Button("View all notifications");
        viewUpdates.getStyleClass().add("secondary");
        viewUpdates.setOnAction(e -> session.go(Portals.NOTIFICATIONS));
        HBox latest = Ui.row(10, Ui.label(updates.isEmpty() ? "No order updates yet."
                : "Latest update: " + updates.get(0).message(), "strong"), Ui.spacer(), viewUpdates);

        getChildren().addAll(
                Ui.header("Hello, " + session.customer().getFullName(), "What would you like delivered?"),
                stats, Ui.card(latest), offer,
                Ui.row(10, Ui.label("Shop by category", "section-title"), Ui.spacer(), shop),
                tiles,
                Ui.card(Ui.label("Recent orders", "section-title"), recent));
    }

    /** A clickable tile per category that also shows its delivery fee, minimum order, discount and tax. */
    private VBox categoryTile(Services s, CustomerSession session, Category c) {
        long available = s.products().filterByCategory(s.products().findAll(), c).stream()
                .filter(p -> p.getStockStatus().isOrderable()).count();
        PricingStrategy rules = s.orders().pricing().of(c);
        VBox tile = Ui.card(Ui.label(c.toString(), "section-title"),
                Ui.label(available + " products in stock", "muted"),
                Ui.label("Delivery fee: " + Money.format(rules.deliveryFee()), "small"),
                Ui.label("Minimum order: " + Money.format(rules.minimumOrderValue()), "small"),
                Ui.label("Discount " + Money.percent(rules.discountRate()) + "  |  Tax " + Money.percent(rules.taxRate()), "small"));
        tile.getStyleClass().add("category-tile");
        tile.setOnMouseClicked(e -> session.shell().show(Portals.SHOP, new ShopView(s, session, c)));
        return tile;
    }
}
