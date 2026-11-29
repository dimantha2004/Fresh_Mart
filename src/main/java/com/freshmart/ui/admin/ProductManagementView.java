package com.freshmart.ui.admin;

import com.freshmart.Services;
import com.freshmart.algorithm.ProductSortOption;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Category;
import com.freshmart.model.Product;
import com.freshmart.ui.ProduceArt;
import com.freshmart.ui.Ui;
import com.freshmart.util.Money;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.io.UncheckedIOException;
import java.util.List;

/** Add, update, remove, search, filter and sort products. */
public class ProductManagementView extends VBox {
    private final Services s;
    private final TextField search = new TextField();
    private final ComboBox<String> category = Ui.categoryFilter();
    private final ComboBox<ProductSortOption> sort = new ComboBox<>(FXCollections.observableArrayList(ProductSortOption.values()));
    private final TableView<Product> table = Ui.table("No products match your search.");
    private final Label count = Ui.label("", "muted");

    public ProductManagementView(Services s) {
        super(14);
        this.s = s;

        search.setPromptText("Search by product name or ID");
        search.setPrefWidth(280);
        sort.getSelectionModel().select(ProductSortOption.ID);
        search.textProperty().addListener((o, a, b) -> refresh());
        category.setOnAction(e -> refresh());
        sort.setOnAction(e -> refresh());

        Button add = new Button("+ Add product");
        add.getStyleClass().add("primary");
        add.setOnAction(e -> { if (showProductDialog(null)) refresh(); });
        Button edit = new Button("Edit");
        edit.getStyleClass().add("secondary");
        edit.setOnAction(e -> editSelected());
        Button remove = new Button("Remove");
        remove.getStyleClass().add("danger");
        remove.setOnAction(e -> removeSelected());
        edit.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        remove.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());

        table.getColumns().addAll(List.of(
                Ui.nodeColumn("Image", p -> ProduceArt.productImage(p, s.images(), 52, 32), 70),
                Ui.column("Product ID", Product::getProductId, 90),
                Ui.column("Product Name", Product::getName, 240),
                Ui.column("Category", p -> p.getCategory().toString(), 160),
                Ui.column("Unit Price", p -> Money.format(p.getUnitPrice()), 120),
                Ui.column("Stock Qty", p -> String.valueOf(p.getStockQuantity()), 90),
                Ui.nodeColumn("Stock Status", p -> Ui.stockBadge(p.getStockStatus()), 130)));
        table.setRowFactory(t -> {
            var row = new javafx.scene.control.TableRow<Product>();
            row.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !row.isEmpty()) editSelected(); });
            return row;
        });

        getChildren().addAll(
                Ui.header("Product Management", "Add, update and remove product records. Double-click a row to edit it."),
                Ui.row(10, search, category, Ui.label("Sort:", "muted"), sort, Ui.spacer(), edit, remove, add),
                table, count);
        refresh();
    }

    private void refresh() {
        List<Product> products = s.products().browse(Ui.selectedCategory(category), search.getText(), sort.getValue());
        Ui.setRows(table, products);
        count.setText(products.size() + " of " + s.products().count() + " products shown");
    }

    private void editSelected() {
        Product selected = table.getSelectionModel().getSelectedItem();
        if (selected != null && showProductDialog(selected)) refresh();
    }

    private void removeSelected() {
        Product p = table.getSelectionModel().getSelectedItem();
        if (p != null && Ui.confirm("Remove " + p.getName() + "?",
                "Product " + p.getProductId() + " will be removed from the catalogue. Existing orders and invoices keep their copy of its details.")
                && Ui.attempt(() -> s.products().removeProduct(p.getProductId()))) {
            refresh();
        }
    }

    /**
     * Add/edit form. The Save button's event filter calls the service and keeps the dialog open
     * with the error message if validation fails, so the administrator does not lose their input.
     * @return true if the product was saved
     */
    private boolean showProductDialog(Product existing) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add product" : "Edit product " + existing.getProductId());
        dialog.setHeaderText(existing == null ? "New product details" : "Update " + existing.getName());
        dialog.getDialogPane().getStylesheets().add(Ui.STYLESHEET);
        ButtonType saveType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, saveType);

        TextField id = new TextField(existing == null ? "" : existing.getProductId());
        id.setPromptText("e.g. V007");
        id.setDisable(existing != null); // the ID is the permanent key
        TextField name = new TextField(existing == null ? "" : existing.getName());
        ComboBox<Category> cat = new ComboBox<>(FXCollections.observableArrayList(Category.values()));
        cat.setValue(existing == null ? null : existing.getCategory());
        cat.setPromptText("Choose a category");
        cat.setMaxWidth(Double.MAX_VALUE);
        TextField price = new TextField(existing == null ? "" : existing.getUnitPrice().toPlainString());
        price.setPromptText("LKR, e.g. 450.00");
        TextField stock = new TextField(existing == null ? "" : String.valueOf(existing.getStockQuantity()));
        stock.setPromptText("Units available");
        Label error = Ui.label("", "error-text");
        error.setWrapText(true);

        ProductImagePicker image = new ProductImagePicker(existing, s.images(), id.textProperty(), name.textProperty());

        GridPane form = Ui.form();
        Ui.addField(form, 0, "Product ID", id);
        Ui.addField(form, 1, "Product name", name);
        Ui.addField(form, 2, "Category", cat);
        Ui.addField(form, 3, "Unit price (LKR)", price);
        Ui.addField(form, 4, "Stock quantity", stock);
        Ui.addField(form, 5, "Product image", image);
        form.add(error, 0, 6, 2, 1);
        form.setPrefWidth(560);
        dialog.getDialogPane().setContent(form);

        Button save = (Button) dialog.getDialogPane().lookupButton(saveType);
        save.getStyleClass().add("primary");
        // Set once a new product has been created, so a retry after an image error updates it instead of re-adding.
        String[] savedId = {existing == null ? null : existing.getProductId()};
        save.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                var unitPrice = Ui.parseMoney(price.getText(), "Unit price");
                int quantity = Ui.parseWholeNumber(stock.getText(), "Stock quantity");
                if (savedId[0] == null) {
                    savedId[0] = s.products().addProduct(id.getText(), name.getText(), cat.getValue(), unitPrice, quantity).getProductId();
                    id.setDisable(true);
                } else {
                    s.products().updateProduct(savedId[0], name.getText(), cat.getValue(), unitPrice, quantity);
                }
                image.apply(s.products(), savedId[0]); // copy/delete the image only once the product details are saved
            } catch (ValidationException | UncheckedIOException e) {
                error.setText(e.getMessage());
                event.consume(); // keep the dialog open
            }
        });
        return dialog.showAndWait().filter(saveType::equals).isPresent();
    }
}
