package com.freshmart.ui.customer;

import com.freshmart.pricing.PricingCatalogue;
import com.freshmart.billing.BillingService;
import com.freshmart.Services;
import com.freshmart.model.Bill;
import com.freshmart.model.DeliverySlot;
import com.freshmart.model.Order;
import com.freshmart.model.OrderItem;
import com.freshmart.model.ShoppingCart.Line;
import com.freshmart.ui.CustomerSession;
import com.freshmart.ui.InvoiceView;
import com.freshmart.ui.Portals;
import com.freshmart.ui.Ui;
import com.freshmart.util.Money;
import javafx.scene.control.Button;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import javafx.util.converter.LocalDateStringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Cart review, delivery scheduling (date + time slot), live bill preview and order placement. */
public class CartView extends VBox {
    private final Services s;
    private final CustomerSession session;
    private final TableView<Line> table = Ui.table("Your cart is empty.");
    private final Spinner<Integer> quantity = new Spinner<>(1, 100_000, 1);
    private final DatePicker deliveryDate = new DatePicker();
    private final ToggleGroup slots = new ToggleGroup();
    private final VBox billBox = new VBox(10);

    public CartView(Services s, CustomerSession session) {
        super(16);
        this.s = s;
        this.session = session;
        getChildren().add(Ui.header("Cart & Checkout", "Review your items, choose a delivery date and time slot, then place your order."));
        if (session.cart().isEmpty()) {
            Button browse = new Button("Browse products");
            browse.getStyleClass().add("primary");
            browse.setOnAction(e -> session.go(Portals.SHOP));
            getChildren().add(Ui.card(Ui.label("Your cart is empty", "section-title"),
                    Ui.label("Add products from the shop and they will appear here.", "muted"), browse));
            return;
        }

        HBox layout = new HBox(18, cartSection(), checkoutSection());
        VBox.setVgrow(layout, Priority.ALWAYS);
        getChildren().add(layout);
        refresh();
    }

    private VBox cartSection() {
        // ID and category sit under the name, so the money columns can keep their full width.
        var price = Ui.<Line>column("Unit Price", l -> Money.format(l.product().getUnitPrice()), 105);
        var units = Ui.<Line>column("Qty", l -> String.valueOf(l.quantity()), 45);
        var subtotal = Ui.<Line>column("Subtotal", l -> Money.format(OrderItem.of(l.product(), l.quantity()).subtotal()), 115);
        price.setMinWidth(105);
        units.setMinWidth(40);
        subtotal.setMinWidth(115);
        table.getColumns().addAll(List.of(
                Ui.column("Product", l -> l.product().getName() + "\n" + l.product().getProductId() + "  |  "
                        + l.product().getCategory(), 235),
                price, units, subtotal));
        table.setFixedCellSize(52); // room for the two lines
        table.getSelectionModel().selectedItemProperty().addListener((o, a, line) -> {
            if (line != null) quantity.getValueFactory().setValue(line.quantity());
        });

        quantity.setEditable(true);
        quantity.setPrefWidth(90);
        Button update = new Button("Update quantity");
        update.getStyleClass().add("secondary");
        update.setOnAction(e -> updateQuantity());
        Button remove = new Button("Remove");
        remove.getStyleClass().add("danger");
        remove.setOnAction(e -> removeSelected());
        update.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        remove.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        Button more = new Button("Continue shopping");
        more.getStyleClass().add("secondary");
        more.setOnAction(e -> session.go(Portals.SHOP));

        VBox box = Ui.card(Ui.row(8, Ui.label("Items in your cart", "section-title"), Ui.spacer(), more), table,
                Ui.row(8, Ui.label("Selected item quantity", "field-label"), quantity, update, remove));
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private VBox checkoutSection() {
        LocalDate earliest = s.orders().earliestDeliveryDate();
        deliveryDate.setEditable(false); // pick from the calendar only
        DateTimeFormatter shown = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy");
        deliveryDate.setConverter(new LocalDateStringConverter(shown, shown));
        deliveryDate.setPromptText("Choose a date");
        deliveryDate.setMaxWidth(Double.MAX_VALUE);
        // Grey out today and the past in the calendar; the service enforces the same rule.
        deliveryDate.setDayCellFactory(p -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setDisable(empty || date.isBefore(earliest));
            }
        });

        VBox slotBox = new VBox(6);
        for (DeliverySlot slot : DeliverySlot.values()) {
            RadioButton rb = new RadioButton(slot.toString());
            rb.setUserData(slot);
            rb.setToggleGroup(slots);
            slotBox.getChildren().add(rb);
        }

        Label address = new Label(session.customer().getDeliveryAddress());
        address.setWrapText(true);
        Label sameDay = Ui.label("Same-day delivery is not available. Earliest date: " + Ui.date(earliest), "muted", "small");
        sameDay.setWrapText(true);

        VBox delivery = Ui.card(Ui.label("Delivery details", "section-title"),
                Ui.label("DELIVER TO", "field-label"), address,
                Ui.label("Change your address in My Profile.", "muted", "small"),
                Ui.label("DELIVERY DATE", "field-label"), deliveryDate, sameDay,
                Ui.label("TIME SLOT", "field-label"), slotBox);

        Button place = new Button("Place order");
        place.getStyleClass().add("primary");
        place.setMaxWidth(Double.MAX_VALUE);
        place.setOnAction(e -> placeOrder());
        VBox bill = Ui.card(Ui.label("Bill summary", "section-title"), billBox, place);

        VBox side = new VBox(14, delivery, bill);
        side.setPrefWidth(440);
        side.setMinWidth(420);
        return side;
    }

    private void refresh() {
        Ui.setRows(table, session.cart().getLines());
        session.refreshCartLabel();
        billBox.getChildren().clear();
        if (session.cart().isEmpty()) {
            session.go(Portals.CART); // rebuild as the empty-cart screen
            return;
        }
        List<OrderItem> items = new ArrayList<>();
        for (Line line : session.cart().getLines()) items.add(OrderItem.of(line.product(), line.quantity()));
        PricingCatalogue pricing = s.orders().pricing();
        Bill bill = BillingService.calculate(items, pricing);
        billBox.getChildren().add(InvoiceView.billSummary(bill, BillingService.requiredMinimum(items, pricing)));
        if (bill.productTotal().compareTo(BillingService.requiredMinimum(items, pricing)) < 0) {
            Label warn = Ui.label("Add " + Money.format(BillingService.requiredMinimum(items, pricing).subtract(bill.productTotal()))
                    + " more to reach the minimum order value.", "warning-box");
            warn.setWrapText(true);
            warn.setMaxWidth(Double.MAX_VALUE);
            billBox.getChildren().add(warn);
        }
    }

    private void updateQuantity() {
        Line line = table.getSelectionModel().getSelectedItem();
        if (line != null && Ui.attempt(() -> session.cart().setQuantity(line.product(),
                Ui.parseWholeNumber(quantity.getEditor().getText(), "Quantity")))) {
            refresh();
        }
    }

    private void removeSelected() {
        Line line = table.getSelectionModel().getSelectedItem();
        if (line != null) {
            session.cart().remove(line.product().getProductId());
            refresh();
        }
    }

    private void placeOrder() {
        DeliverySlot slot = slots.getSelectedToggle() == null ? null : (DeliverySlot) slots.getSelectedToggle().getUserData();
        Order[] placed = new Order[1];
        if (!Ui.attempt(() -> placed[0] = s.orders().placeOrder(session.customer(), session.cart().toQuantities(),
                deliveryDate.getValue(), slot))) {
            return;
        }
        session.cart().clear();
        session.refreshCartLabel();
        session.go(Portals.MY_ORDERS);
        Ui.info("Order placed", "Order " + placed[0].getOrderId() + " has been placed. Total payable: "
                + Money.format(placed[0].getBill().finalAmount()));
        InvoiceView.showWindow(session.shell().getScene().getWindow(), s.orders().getInvoice(placed[0].getOrderId()), placed[0]);
    }
}
