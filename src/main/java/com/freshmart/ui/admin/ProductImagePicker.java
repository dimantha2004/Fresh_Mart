package com.freshmart.ui.admin;

import com.freshmart.service.ProductService;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Product;
import com.freshmart.repository.ProductImageStore;
import com.freshmart.ui.ProduceArt;
import com.freshmart.ui.Ui;
import javafx.beans.value.ObservableStringValue;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.UncheckedIOException;
import java.nio.file.Path;

/**
 * The "Product image" part of the add/edit product dialog: a preview, a button to choose a JPG/PNG
 * file and a button to remove the uploaded image. Nothing is copied until {@link #apply} is called
 * after the product itself has been saved.
 */
class ProductImagePicker extends HBox {
    private static final double W = 160, H = 96;

    private final Product existing;
    private final ProductImageStore store;
    private final ObservableStringValue idText;
    private final ObservableStringValue nameText;
    private final StackPane preview = new StackPane();
    private final Button remove = new Button("Remove image");
    private final Label message = Ui.label("JPG, JFIF or PNG, up to 5 MB. Optional: without one, a matching picture is shown.", "muted", "small");

    private Path chosen;             // new file picked in this dialog
    private boolean removeRequested; // the current uploaded image should be deleted on save

    ProductImagePicker(Product existing, ProductImageStore store, ObservableStringValue idText, ObservableStringValue nameText) {
        super(14);
        this.existing = existing;
        this.store = store;
        this.idText = idText;
        this.nameText = nameText;

        preview.getStyleClass().add("image-preview");
        preview.setMinSize(W, H);
        preview.setPrefSize(W, H);
        preview.setMaxSize(W, H);

        Button choose = new Button("Choose image…");
        choose.getStyleClass().add("secondary");
        choose.setOnAction(e -> choose());
        remove.getStyleClass().add("danger");
        remove.setOnAction(e -> removeImage());
        message.setWrapText(true);
        message.setMaxWidth(240);

        VBox controls = new VBox(8, Ui.row(8, choose, remove), message);
        getChildren().addAll(preview, controls);

        // Drawings depend on the name/ID, so keep the preview in step while the admin types.
        nameText.addListener((o, a, b) -> refresh());
        idText.addListener((o, a, b) -> refresh());
        refresh();
    }

    private void choose() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose a product image");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images (JPG, JFIF, PNG)", "*.jpg", "*.jpeg", "*.jfif", "*.png"));
        File file = chooser.showOpenDialog(getScene().getWindow());
        if (file == null) return;
        try {
            ProductImageStore.validate(file.toPath());
            if (ProduceArt.preview(file.toPath(), W, H) == null) throw new ValidationException("That file could not be opened as an image.");
            chosen = file.toPath();
            removeRequested = false;
            showMessage(file.getName() + " selected.", false);
        } catch (ValidationException | UncheckedIOException ex) {
            showMessage(ex.getMessage(), true);
        }
        refresh();
    }

    private void removeImage() {
        if (chosen != null) chosen = null;     // undo a selection made in this dialog
        else removeRequested = true;           // delete the saved upload when the product is saved
        showMessage("The image will be removed when you save.", false);
        refresh();
    }

    private boolean hasSavedUpload() {
        return existing != null && store.resolve(existing.getImagePath()).isPresent();
    }

    private void refresh() {
        Node picture;
        if (chosen != null) {
            picture = ProduceArt.preview(chosen, W, H);
        } else if (existing != null && !removeRequested && hasSavedUpload()) {
            picture = ProduceArt.productImage(existing, store, W, H);
        } else {
            String id = existing != null ? existing.getProductId() : idText.get();
            picture = ProduceArt.withoutUpload(id == null ? "" : id, nameText.get() == null ? "" : nameText.get(), W, H);
        }
        preview.getChildren().setAll(picture);
        remove.setDisable(chosen == null && (removeRequested || !hasSavedUpload()));
    }

    private void showMessage(String text, boolean error) {
        message.setText(text);
        message.getStyleClass().setAll("label", error ? "error-text" : "muted", "small");
    }

    /** Called after the product is saved: stores the chosen image or removes the current one. */
    void apply(ProductService products, String productId) {
        if (chosen != null) products.setImage(productId, chosen);
        else if (removeRequested) products.removeImage(productId);
    }
}
