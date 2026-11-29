package com.freshmart.ui.customer;

import com.freshmart.Services;
import com.freshmart.algorithm.ProductSortOption;
import com.freshmart.model.Category;
import com.freshmart.model.Product;
import com.freshmart.model.ShoppingCart;
import com.freshmart.ui.CustomerSession;
import com.freshmart.ui.ProduceArt;
import com.freshmart.ui.Ui;
import com.freshmart.util.Money;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import javafx.scene.layout.StackPane;

import java.util.List;
import java.util.Locale;

/** Product browsing for customers: category chips, search by name or ID, sorting and add-to-cart. */
public class ShopView extends VBox {
    private final Services s;
    private final CustomerSession session;
    private final ToggleGroup categories = new ToggleGroup();
    private final TextField search = new TextField();
    private final ComboBox<ProductSortOption> sort = new ComboBox<>(FXCollections.observableArrayList(ProductSortOption.values()));
    private final CheckBox inStockOnly = new CheckBox("Available only");
    private final FlowPane grid = new FlowPane(14, 14);
    private final Label resultInfo = Ui.label("", "muted");
    private final Label feedback = Ui.label("", "success-text");

    public ShopView(Services s, CustomerSession session, Category preset) {
        super(14);
        this.s = s;
        this.session = session;

        HBox chips = Ui.row(6, chip("All", null));
        for (Category c : Category.values()) chips.getChildren().add(chip(c.toString(), c));
        categories.getToggles().stream().filter(t -> t.getUserData() == preset).findFirst().ifPresent(t -> t.setSelected(true));
        categories.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null) old.setSelected(true); else refresh();
        });

        search.setPromptText("Search by product name or product ID (e.g. milk, D001)");
        search.setPrefWidth(340);
        search.textProperty().addListener((o, a, b) -> refresh());
        sort.getSelectionModel().select(ProductSortOption.NAME);
        sort.setOnAction(e -> refresh());
        inStockOnly.setOnAction(e -> refresh());

        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(
                Ui.header("Shop Products", "Browse by category, search by name or product ID, and add items to your cart. Prices in LKR."),
                chips,
                Ui.row(10, search, Ui.label("Sort:", "muted"), sort, inStockOnly, Ui.spacer(), feedback),
                resultInfo, scroll);
        refresh();
    }

    private ToggleButton chip(String text, Category category) {
        ToggleButton chip = new ToggleButton(text);
        chip.getStyleClass().add("chip");
        chip.setUserData(category);
        chip.setToggleGroup(categories);
        chip.setSelected(category == null);
        return chip;
    }

    private void refresh() {
        Category category = (Category) categories.getSelectedToggle().getUserData();
        List<Product> products = s.products().browse(category, search.getText(), sort.getValue());
        if (inStockOnly.isSelected()) products.removeIf(p -> !p.getStockStatus().isOrderable());
        grid.getChildren().clear();
        for (Product p : products) grid.getChildren().add(productCard(p));
        resultInfo.setText(products.isEmpty() ? "No products match your search. Try another name, ID or category."
                : products.size() + " product" + (products.size() == 1 ? "" : "s") + " found");
    }

    private VBox productCard(Product p) {
        int inCart = session.cart().getLines().stream().filter(l -> l.product() == p).mapToInt(ShoppingCart.Line::quantity).sum();
        boolean orderable = p.getStockStatus().isOrderable();

        Label name = Ui.label(p.getName(), "product-name");
        name.setWrapText(true);
        Spinner<Integer> qty = new Spinner<>(1, Math.max(1, p.getStockQuantity()), 1);
        qty.setPrefWidth(80);
        qty.setEditable(true);
        Button add = new Button(orderable ? "Add to cart" : "Not available");
        add.getStyleClass().add("primary");
        add.setDisable(!orderable);
        qty.setDisable(!orderable);
        add.setOnAction(e -> addToCart(p, qty));

        // Product picture on a background tinted by category; faded when the product cannot be ordered.
        StackPane picture = new StackPane(ProduceArt.productImage(p, s.images(), 198, 120));
        picture.getStyleClass().addAll("product-image", "cat-" + p.getCategory().name().toLowerCase(Locale.ROOT));
        if (!orderable) picture.setOpacity(0.45);

        VBox card = Ui.card(
                picture,
                Ui.row(6, Ui.label(p.getCategory().toString(), "muted", "small"), Ui.spacer(), Ui.stockBadge(p.getStockStatus())),
                name,
                Ui.label("Product ID: " + p.getProductId(), "muted", "small"),
                Ui.label(Money.format(p.getUnitPrice()), "product-price"),
                Ui.label(orderable ? p.getStockQuantity() + " units available" : "Only In Stock products can be ordered", "small"),
                Ui.label(inCart > 0 ? inCart + " already in your cart" : " ", "success-text", "small"),
                Ui.row(8, qty, add));
        card.getStyleClass().add("product-card");
        return card;
    }

    private void addToCart(Product p, Spinner<Integer> qty) {
        if (Ui.attempt(() -> session.cart().add(p, Ui.parseWholeNumber(qty.getEditor().getText(), "Quantity")))) {
            session.refreshCartLabel();
            feedback.setText("Added to cart: " + p.getName());
            refresh();
        }
    }
}
