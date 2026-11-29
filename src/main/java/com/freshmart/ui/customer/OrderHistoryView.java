package com.freshmart.ui.customer;

import com.freshmart.Services;
import com.freshmart.model.Order;
import com.freshmart.ui.CustomerSession;
import com.freshmart.ui.InvoiceView;
import com.freshmart.ui.Ui;
import com.freshmart.util.Money;
import javafx.scene.control.Button;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

import java.util.List;

/** The customer's order history with order details/invoice and cancellation of eligible orders. */
public class OrderHistoryView extends VBox {
    private final Services s;
    private final CustomerSession session;
    private final TableView<Order> table = Ui.table("You have not placed any orders yet.");
    private final Button details = new Button("View details / invoice");
    private final Button cancel = new Button("Cancel order");

    public OrderHistoryView(Services s, CustomerSession session) {
        super(14);
        this.s = s;
        this.session = session;

        table.getColumns().addAll(List.of(
                Ui.column("Order ID", Order::getOrderId, 110),
                Ui.column("Placed On", o -> Ui.dateTime(o.getOrderDate()), 150),
                Ui.column("Delivery Date", o -> Ui.date(o.getDeliveryDate()), 140),
                Ui.column("Time Slot", o -> o.getDeliverySlot().toString(), 170),
                Ui.column("Products", o -> o.getItems().size() + " (" + o.getTotalUnits() + " units)", 110),
                Ui.column("Total", o -> Money.format(o.getBill().finalAmount()), 120),
                Ui.nodeColumn("Status", o -> Ui.orderBadge(o.getStatus()), 130)));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> updateButtons());
        table.setRowFactory(t -> {
            TableRow<Order> row = new TableRow<>();
            row.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !row.isEmpty()) openDetails(); });
            return row;
        });

        details.getStyleClass().add("primary");
        details.setOnAction(e -> openDetails());
        cancel.getStyleClass().add("danger");
        cancel.setOnAction(e -> cancelSelected());

        getChildren().addAll(
                Ui.header("My Orders", "Orders can be cancelled until they are Out for Delivery. Double-click an order to see its invoice."),
                Ui.row(10, Ui.spacer(), cancel, details), table);
        refresh();
    }

    private void refresh() {
        Ui.setRows(table, s.orders().ordersFor(session.customer()));
        updateButtons();
    }

    private void updateButtons() {
        Order o = table.getSelectionModel().getSelectedItem();
        details.setDisable(o == null);
        cancel.setDisable(o == null || !o.canCancel());
    }

    private void openDetails() {
        Order o = table.getSelectionModel().getSelectedItem();
        if (o != null) Ui.attempt(() -> InvoiceView.showWindow(getScene().getWindow(), s.orders().getInvoice(o.getOrderId()), o));
    }

    private void cancelSelected() {
        Order o = table.getSelectionModel().getSelectedItem();
        if (o != null && Ui.confirm("Cancel order " + o.getOrderId() + "?",
                "This cannot be undone. The order total of " + Money.format(o.getBill().finalAmount()) + " will not be charged.")
                && Ui.attempt(() -> s.orders().cancelOrder(session.customer(), o.getOrderId()))) {
            Ui.info("Order cancelled", "Order " + o.getOrderId() + " has been cancelled.");
            refresh();
        }
    }
}
