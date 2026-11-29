package com.freshmart.ui.admin;

import com.freshmart.Services;
import com.freshmart.model.Category;
import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;
import com.freshmart.model.Product;
import com.freshmart.model.StockStatus;
import com.freshmart.ui.Portals;
import com.freshmart.ui.Shell;
import com.freshmart.ui.Ui;
import com.freshmart.util.Money;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Administrator home: summary cards, stock chart, stock alerts and the latest orders. */
public class AdminDashboardView extends VBox {

    public AdminDashboardView(Services s, Shell shell) {
        super(18);
        setMinHeight(USE_PREF_SIZE); // scroll rather than squash the tables on small windows
        List<Product> low = s.products().findByStatus(StockStatus.LOW_STOCK);
        List<Product> out = s.products().findByStatus(StockStatus.OUT_OF_STOCK);

        HBox firstRow = new HBox(14,
                Ui.statCard("Total Products", String.valueOf(s.products().count()), "", () -> shell.show(Portals.ADMIN_PRODUCTS)),
                Ui.statCard("Total Customers", String.valueOf(s.customers().count()), "info", () -> shell.show(Portals.ADMIN_CUSTOMERS)),
                Ui.statCard("Total Orders", String.valueOf(s.orders().count()), "info", () -> shell.show(Portals.ADMIN_ORDERS)),
                Ui.statCard("Awaiting confirmation", String.valueOf(s.orders().countByStatus(OrderStatus.PLACED)), "warning", () -> shell.show(Portals.ADMIN_ORDERS)));
        HBox secondRow = new HBox(14,
                Ui.statCard("Out for Delivery", String.valueOf(s.orders().countByStatus(OrderStatus.OUT_FOR_DELIVERY)), "info", () -> shell.show(Portals.ADMIN_ORDERS)),
                Ui.statCard("Low Stock Products", String.valueOf(low.size()), "warning", () -> shell.show(Portals.ADMIN_INVENTORY)),
                Ui.statCard("Out of Stock Products", String.valueOf(out.size()), "danger", () -> shell.show(Portals.ADMIN_INVENTORY)));

        Map<Category, List<Product>> byCategory = s.products().inventoryByCategory();
        VBox chartCard = Ui.card(Ui.label("Units in stock by category", "section-title"), stockChart(byCategory), chartLegend(byCategory));
        chartCard.getStyleClass().add("chart-card");
        HBox.setHgrow(chartCard, Priority.ALWAYS);
        chartCard.setPrefWidth(520);

        List<Product> alerts = new ArrayList<>(out);
        alerts.addAll(low);
        TableView<Product> alertTable = Ui.table("All products are well stocked.");
        alertTable.getColumns().addAll(List.of(
                Ui.column("ID", Product::getProductId, 60),
                Ui.column("Product", Product::getName, 170),
                Ui.column("Stock", p -> String.valueOf(p.getStockQuantity()), 55),
                Ui.nodeColumn("Status", p -> Ui.stockBadge(p.getStockStatus()), 110)));
        Ui.setRows(alertTable, alerts);
        alertTable.setPrefHeight(260);
        VBox alertCard = Ui.card(Ui.label("Stock alerts", "section-title"), alertTable);
        HBox.setHgrow(alertCard, Priority.ALWAYS);
        alertCard.setPrefWidth(420);

        List<Order> recent = s.orders().findOrders(null);
        TableView<Order> recentTable = Ui.table("No orders have been placed yet.");
        recentTable.getColumns().addAll(List.of(
                Ui.column("Order ID", Order::getOrderId, 110),
                Ui.column("Customer", o -> s.orders().customerOf(o).map(c -> c.getFullName()).orElse(o.getCustomerNic()), 180),
                Ui.column("Placed", o -> Ui.dateTime(o.getOrderDate()), 150),
                Ui.column("Delivery", o -> Ui.date(o.getDeliveryDate()), 140),
                Ui.column("Total", o -> Money.format(o.getBill().finalAmount()), 120),
                Ui.nodeColumn("Status", o -> Ui.orderBadge(o.getStatus()), 130)));
        Ui.setRows(recentTable, recent.subList(0, Math.min(6, recent.size())));
        recentTable.setPrefHeight(250);

        getChildren().addAll(
                Ui.header("Dashboard", "Overview of FreshMart operations  |  " + Ui.date(s.orders().today())),
                firstRow, secondRow,
                new HBox(14, chartCard, alertCard),
                Ui.card(Ui.label("Latest orders", "section-title"), recentTable));
    }

    private static BarChart<String, Number> stockChart(Map<Category, List<Product>> byCategory) {
        CategoryAxis x = new CategoryAxis();
        NumberAxis y = new NumberAxis();
        y.setLabel("Units");
        x.setAnimated(false); // axes animate separately from the chart
        y.setAnimated(false);
        BarChart<String, Number> chart = new BarChart<>(x, y);
        XYChart.Series<String, Number> units = new XYChart.Series<>();
        units.setName("Units in stock");
        byCategory.forEach((category, products) -> {
            XYChart.Data<String, Number> bar = new XYChart.Data<>(category.toString(), unitsOf(products), category);
            // The bar node is created by the chart; colour it as soon as it exists.
            bar.nodeProperty().addListener((obs, old, node) -> { if (node != null) colourBar(node, category); });
            units.getData().add(bar);
        });
        chart.getData().add(units);
        units.getData().forEach(bar -> { if (bar.getNode() != null) colourBar(bar.getNode(), (Category) bar.getExtraValue()); });
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setPrefHeight(250);
        return chart;
    }

    /** One colour per category, used for the bars and the legend. */
    private static String colourOf(Category category) {
        return switch (category) {
            case VEGETABLES -> "#43A047";
            case FRUITS -> "#FB8C00";
            case DAIRY -> "#1E88E5";
            case HOUSEHOLD_ESSENTIALS -> "#8E24AA";
        };
    }

    private static void colourBar(javafx.scene.Node node, Category category) {
        node.setStyle("-fx-bar-fill: " + colourOf(category) + ";");
    }

    private static int unitsOf(List<Product> products) {
        return products.stream().mapToInt(Product::getStockQuantity).sum();
    }

    /** Colour dot + category name + unit count under the chart. */
    private static FlowPane chartLegend(Map<Category, List<Product>> byCategory) {
        FlowPane legend = new FlowPane(18, 6);
        byCategory.forEach((category, products) -> {
            Circle dot = new Circle(5, Color.web(colourOf(category)));
            legend.getChildren().add(Ui.row(6, dot, Ui.label(category.toString(), "small"),
                    Ui.label(unitsOf(products) + " units", "small", "muted")));
        });
        return legend;
    }
}
