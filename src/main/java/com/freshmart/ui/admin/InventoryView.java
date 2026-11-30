package com.freshmart.ui.admin;

import com.freshmart.Services;
import com.freshmart.algorithm.ProductSortOption;
import com.freshmart.model.Category;
import com.freshmart.model.Product;
import com.freshmart.model.StockStatus;
import com.freshmart.ui.Ui;
import com.freshmart.util.Money;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Stock levels by category, low/out-of-stock filters and stock quantity updates. */
public class InventoryView extends VBox {
    private final Services s;
    private final ToggleGroup statusGroup = new ToggleGroup();
    private final ComboBox<String> category = Ui.categoryFilter();
    private final ComboBox<ProductSortOption> sort = new ComboBox<>(FXCollections.observableArrayList(ProductSortOption.values()));
    private final TableView<Product> table = Ui.table("No products in this view.");
    private final TableView<CategoryRow> summary = Ui.table("No products yet.");
    private final Label selectedLabel = Ui.label("Select a product in the table.", "muted");
    private final Spinner<Integer> quantity = new Spinner<>(0, 100_000, 0, 5);
    private final Button update = new Button("Update stock");
    private final ComboBox<StockStatus> newStatus = new ComboBox<>(FXCollections.observableArrayList(StockStatus.values()));
    private final Button updateStatus = new Button("Set status");

    /** One row of the "inventory by category" summary table. */
    private record CategoryRow(Category category, int products, int units, int low, int out) { }

    public InventoryView(Services s) {
        super(14);
        this.s = s;

        summary.getColumns().addAll(List.of(
                Ui.column("Category", r -> r.category().toString(), 180),
                Ui.column("Products", r -> String.valueOf(r.products()), 90),
                Ui.column("Units in stock", r -> String.valueOf(r.units()), 110),
                Ui.column("Low stock", r -> String.valueOf(r.low()), 90),
                Ui.column("Out of stock", r -> String.valueOf(r.out()), 100)));
        summary.setFixedCellSize(36);
        summary.setPrefHeight(36 * 5 + 6);
        summary.setMinHeight(36 * 5 + 6);
        VBox.setVgrow(summary, Priority.NEVER);

        HBox chips = Ui.row(6, chip("All", null), chip("In Stock", StockStatus.IN_STOCK),
                chip("Low Stock", StockStatus.LOW_STOCK), chip("Out of Stock", StockStatus.OUT_OF_STOCK));
        statusGroup.getToggles().get(0).setSelected(true);
        statusGroup.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null) old.setSelected(true); else refresh();
        });
        sort.getSelectionModel().select(ProductSortOption.STOCK_LOW_HIGH);
        category.setOnAction(e -> refresh());
        sort.setOnAction(e -> refresh());

        table.getColumns().addAll(List.of(
                Ui.column("Product ID", Product::getProductId, 90),
                Ui.column("Product Name", Product::getName, 220),
                Ui.column("Category", p -> p.getCategory().toString(), 150),
                Ui.column("Unit Price", p -> Money.format(p.getUnitPrice()), 110),
                Ui.column("Stock Qty", p -> String.valueOf(p.getStockQuantity()), 80),
                Ui.nodeColumn("Status", p -> Ui.stockBadge(p.getStockStatus()), 120)));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, p) -> showSelected(p));

        quantity.setEditable(true);
        quantity.setMaxWidth(Double.MAX_VALUE);
        update.getStyleClass().add("primary");
        update.setMaxWidth(Double.MAX_VALUE);
        update.setDisable(true);
        update.setOnAction(e -> updateStock());
        newStatus.setMaxWidth(Double.MAX_VALUE);
        updateStatus.getStyleClass().add("secondary");
        updateStatus.setMaxWidth(Double.MAX_VALUE);
        updateStatus.setDisable(true);
        updateStatus.setOnAction(e -> updateStatus());
        Label hint = Ui.label("By default the status follows the quantity: 0 = Out of Stock, 1-"
                + StockStatus.LOW_STOCK_THRESHOLD + " = Low Stock, above that = In Stock. A status you set lasts until you edit the quantity or an order takes stock.", "muted", "small");
        hint.setWrapText(true);
        hint.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        selectedLabel.setWrapText(true);
        selectedLabel.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE); // otherwise the quantity line is cut off
        VBox side = Ui.card(Ui.label("Update stock", "section-title"), selectedLabel,
                Ui.label("NEW QUANTITY", "field-label"), quantity, update,
                Ui.label("STOCK STATUS", "field-label"), newStatus, updateStatus, hint);
        side.setSpacing(8); // leaves room for the two-line product label without scrolling the page
        side.setPrefWidth(270);
        side.setMinWidth(250);
        side.setMaxHeight(VBox.USE_PREF_SIZE);

        HBox.setHgrow(table, Priority.ALWAYS);
        HBox main = new HBox(16, table, side);
        VBox.setVgrow(main, Priority.ALWAYS);

        getChildren().addAll(
                Ui.header("Inventory Management", "Monitor stock by category, find low or out-of-stock items and update quantities."),
                Ui.label("Inventory by category", "section-title"), summary,
                Ui.row(10, chips, Ui.spacer(), category, Ui.label("Sort:", "muted"), sort), main);
        refresh();
    }

    private ToggleButton chip(String text, StockStatus status) {
        ToggleButton chip = new ToggleButton(text);
        chip.getStyleClass().add("chip");
        chip.setUserData(status);
        chip.setToggleGroup(statusGroup);
        return chip;
    }

    private void refresh() {
        String keep = table.getSelectionModel().getSelectedItem() == null ? null : table.getSelectionModel().getSelectedItem().getProductId();
        StockStatus status = (StockStatus) statusGroup.getSelectedToggle().getUserData();
        List<Product> products = new ArrayList<>();
        for (Product p : s.products().browse(Ui.selectedCategory(category), null, sort.getValue())) {
            if (status == null || p.getStockStatus() == status) products.add(p);
        }
        Ui.setRows(table, products);
        products.stream().filter(p -> p.getProductId().equals(keep)).findFirst().ifPresent(p -> table.getSelectionModel().select(p));

        List<CategoryRow> rows = new ArrayList<>();
        for (Map.Entry<Category, List<Product>> e : s.products().inventoryByCategory().entrySet()) {
            List<Product> list = e.getValue();
            rows.add(new CategoryRow(e.getKey(), list.size(),
                    list.stream().mapToInt(Product::getStockQuantity).sum(),
                    (int) list.stream().filter(p -> p.getStockStatus() == StockStatus.LOW_STOCK).count(),
                    (int) list.stream().filter(p -> p.getStockStatus() == StockStatus.OUT_OF_STOCK).count()));
        }
        Ui.setRows(summary, rows);
    }

    private void showSelected(Product p) {
        update.setDisable(p == null);
        updateStatus.setDisable(p == null);
        if (p == null) return;
        newStatus.setValue(p.getStockStatus());
        selectedLabel.setText(p.getProductId() + "  " + p.getName() + "\nCurrently " + p.getStockQuantity() + " units (" + p.getStockStatus() + ")");
        quantity.getValueFactory().setValue(p.getStockQuantity());
    }

    private void updateStatus() {
        Product p = table.getSelectionModel().getSelectedItem();
        if (p != null && Ui.attempt(() -> s.products().updateStockStatus(p.getProductId(), newStatus.getValue()))) {
            refresh();
            showSelected(p);
        }
    }

    private void updateStock() {
        Product p = table.getSelectionModel().getSelectedItem();
        if (p == null) return;
        // Read the editor text so a typed (not yet committed) value is used, and rejected if it is not a number.
        if (Ui.attempt(() -> s.products().updateStock(p.getProductId(),
                Ui.parseWholeNumber(quantity.getEditor().getText(), "Stock quantity")))) {
            refresh();
            showSelected(p);
        }
    }
}
