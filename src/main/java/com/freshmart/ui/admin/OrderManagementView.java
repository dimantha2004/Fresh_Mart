package com.freshmart.ui.admin;

import com.freshmart.Services;
import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;
import com.freshmart.ui.InvoiceView;
import com.freshmart.ui.Ui;
import com.freshmart.util.Money;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Queue;

/** View all orders, work through the pending queue and move orders along the delivery workflow. */
public class OrderManagementView extends VBox {
    private static final String ALL = "All statuses";

    private final Services s;
    private final ComboBox<Object> statusFilter = new ComboBox<>();
    private final TextField search = new TextField();
    private final TableView<Order> table = Ui.table("No orders match this filter.");
    private final Label queueInfo = new Label();
    private final Button confirmNext = new Button("Confirm next order");
    private final Button details = new Button("View details / invoice");
    private final Button advance = new Button("Advance status");
    private final Button cancel = new Button("Cancel order");

    public OrderManagementView(Services s) {
        super(14);
        this.s = s;

        statusFilter.getItems().add(ALL);
        statusFilter.getItems().addAll((Object[]) OrderStatus.values());
        statusFilter.getSelectionModel().selectFirst();
        statusFilter.setOnAction(e -> refresh());
        search.setPromptText("Search by order ID or customer name");
        search.setPrefWidth(280);
        search.textProperty().addListener((o, a, b) -> refresh());

        confirmNext.getStyleClass().add("primary");
        confirmNext.setOnAction(e -> confirmNextPending());
        details.getStyleClass().add("secondary");
        details.setOnAction(e -> openDetails());
        advance.getStyleClass().add("primary");
        advance.setOnAction(e -> advanceSelected());
        cancel.getStyleClass().add("danger");
        cancel.setOnAction(e -> cancelSelected());

        table.getColumns().addAll(List.of(
                Ui.column("Order ID", Order::getOrderId, 105),
                Ui.column("Customer", o -> s.orders().customerOf(o).map(c -> c.getFullName()).orElse(o.getCustomerNic()), 150),
                Ui.column("Placed", o -> Ui.dateTime(o.getOrderDate()), 140),
                Ui.column("Delivery Date", o -> Ui.date(o.getDeliveryDate()), 130),
                Ui.column("Time Slot", o -> o.getDeliverySlot().toString(), 160),
                Ui.column("Units", o -> String.valueOf(o.getTotalUnits()), 55),
                Ui.column("Total", o -> Money.format(o.getBill().finalAmount()), 115),
                Ui.nodeColumn("Status", o -> Ui.orderBadge(o.getStatus()), 130)));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> updateButtons());
        table.setRowFactory(t -> {
            TableRow<Order> row = new TableRow<>();
            row.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !row.isEmpty()) openDetails(); });
            return row;
        });

        VBox queueCard = Ui.card(Ui.row(14, new VBox(4, Ui.label("Orders awaiting confirmation (first in, first out)", "section-title"), queueInfo),
                Ui.spacer(), confirmNext));

        getChildren().addAll(
                Ui.header("Order Management", "Update delivery status, cancel eligible orders and view invoices."),
                queueCard,
                Ui.row(10, statusFilter, search, Ui.spacer(), details, cancel, advance),
                table);
        refresh();
    }

    private void refresh() {
        String keep = selected() == null ? null : selected().getOrderId();
        OrderStatus status = statusFilter.getValue() instanceof OrderStatus st ? st : null;
        String q = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
        List<Order> orders = new ArrayList<>();
        for (Order o : s.orders().findOrders(status)) {
            String customer = s.orders().customerOf(o).map(c -> c.getFullName()).orElse("");
            if (q.isEmpty() || (o.getOrderId() + " " + customer).toLowerCase(Locale.ROOT).contains(q)) orders.add(o);
        }
        Ui.setRows(table, orders);
        orders.stream().filter(o -> o.getOrderId().equals(keep)).findFirst().ifPresent(o -> table.getSelectionModel().select(o));

        Queue<Order> queue = s.orders().pendingQueue();
        queueInfo.setText(queue.isEmpty() ? "No orders are waiting for confirmation."
                : queue.size() + " waiting. Next in line: " + queue.peek().getOrderId() + " (placed " + Ui.dateTime(queue.peek().getOrderDate()) + ")");
        confirmNext.setDisable(queue.isEmpty());
        updateButtons();
    }

    private Order selected() { return table.getSelectionModel().getSelectedItem(); }

    private void updateButtons() {
        Order o = selected();
        OrderStatus next = o == null ? null : o.getState().nextStatus().orElse(null);
        details.setDisable(o == null);
        advance.setDisable(next == null);
        advance.setText(next == null ? "Advance status" : "Mark as " + next);
        cancel.setDisable(o == null || !o.canCancel());
    }

    private void confirmNextPending() {
        Ui.attempt(() -> s.orders().confirmNextPending().ifPresent(o ->
                Ui.info("Order confirmed", o.getOrderId() + " has been confirmed.")));
        refresh();
    }

    private void advanceSelected() {
        Order o = selected();
        if (o != null && Ui.attempt(() -> s.orders().advanceStatus(o.getOrderId()))) refresh();
    }

    private void cancelSelected() {
        Order o = selected();
        if (o != null && Ui.confirm("Cancel order " + o.getOrderId() + "?",
                "The order will be cancelled and its " + o.getTotalUnits() + " units returned to stock.")
                && Ui.attempt(() -> s.orders().cancelOrder(o.getOrderId()))) {
            refresh();
        }
    }

    private void openDetails() {
        Order o = selected();
        if (o != null) Ui.attempt(() -> InvoiceView.showWindow(getScene().getWindow(), s.orders().getInvoice(o.getOrderId()), o));
    }
}
