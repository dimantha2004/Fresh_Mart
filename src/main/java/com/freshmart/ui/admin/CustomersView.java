package com.freshmart.ui.admin;

import com.freshmart.Services;
import com.freshmart.model.Customer;
import com.freshmart.model.Order;
import com.freshmart.ui.Ui;
import com.freshmart.util.Money;
import javafx.collections.FXCollections;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Registered customers and, for the selected customer, their orders. */
public class CustomersView extends VBox {
    private final Services s;
    private final TextField search = new TextField();
    private final TableView<Customer> customers = Ui.table("No customers found.");
    private final TableView<Order> orders = Ui.table("Select a customer to see their orders.");
    private final Label ordersTitle = Ui.label("Orders", "section-title");

    public CustomersView(Services s) {
        super(14);
        this.s = s;
        search.setPromptText("Search by name, NIC, email or phone");
        search.setPrefWidth(320);
        search.textProperty().addListener((o, a, b) -> refresh());

        customers.getColumns().addAll(List.of(
                Ui.column("NIC", Customer::getNic, 120),
                Ui.column("Full Name", Customer::getFullName, 170),
                Ui.column("Contact", Customer::getContactNumber, 110),
                Ui.column("Email", Customer::getEmail, 190),
                Ui.column("Delivery Address", Customer::getDeliveryAddress, 230),
                Ui.column("Orders", c -> String.valueOf(s.orders().ordersFor(c).size()), 70)));
        customers.getSelectionModel().selectedItemProperty().addListener((o, a, c) -> showOrders(c));

        orders.getColumns().addAll(List.of(
                Ui.column("Order ID", Order::getOrderId, 110),
                Ui.column("Placed", o -> Ui.dateTime(o.getOrderDate()), 150),
                Ui.column("Delivery", o -> Ui.date(o.getDeliveryDate()) + ", " + o.getDeliverySlot(), 260),
                Ui.column("Total", o -> Money.format(o.getBill().finalAmount()), 120),
                Ui.nodeColumn("Status", o -> Ui.orderBadge(o.getStatus()), 130)));
        orders.setPrefHeight(220);

        getChildren().addAll(Ui.header("Customers", "Registered customer accounts and their order history."),
                Ui.row(10, search), customers, ordersTitle, orders);
        refresh();
    }

    /** Linear filter across the text fields an administrator is likely to search by. */
    private void refresh() {
        String q = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
        List<Customer> matches = new ArrayList<>();
        for (Customer c : s.customers().findAll()) {
            if (q.isEmpty() || (c.getFullName() + " " + c.getNic() + " " + c.getEmail() + " " + c.getContactNumber())
                    .toLowerCase(Locale.ROOT).contains(q)) {
                matches.add(c);
            }
        }
        Ui.setRows(customers, matches);
    }

    private void showOrders(Customer c) {
        ordersTitle.setText(c == null ? "Orders" : "Orders of " + c.getFullName());
        orders.setItems(c == null ? FXCollections.observableArrayList() : FXCollections.observableArrayList(s.orders().ordersFor(c)));
    }
}
