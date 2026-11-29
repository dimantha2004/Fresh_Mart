package com.freshmart.ui.customer;

import com.freshmart.Services;
import com.freshmart.notification.Notification;
import com.freshmart.ui.CustomerSession;
import com.freshmart.ui.Ui;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

import java.util.List;

/** The messages the customer has received about order status changes, newest first. */
public class NotificationsView extends VBox {

    public NotificationsView(Services s, CustomerSession session) {
        super(14);
        TableView<Notification> table = Ui.table("You have no notifications yet.");
        table.getColumns().addAll(List.of(
                Ui.column("Received", n -> Ui.dateTime(n.createdAt()), 170),
                Ui.column("Order ID", Notification::orderId, 120),
                Ui.column("Message", Notification::message, 560),
                Ui.nodeColumn("Status", n -> Ui.orderBadge(n.status()), 150)));
        Ui.setRows(table, s.notifications().notificationsFor(session.customer()));
        VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);
        getChildren().addAll(Ui.header("Notifications", "Updates about your orders, newest first."), table);
    }
}
