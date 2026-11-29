package com.freshmart.ui;

import com.freshmart.exception.ValidationException;
import com.freshmart.model.Category;
import com.freshmart.model.OrderStatus;
import com.freshmart.model.StockStatus;
import com.freshmart.util.Validator;
import javafx.scene.control.ComboBox;
import java.math.BigDecimal;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;

import javafx.collections.FXCollections;

import java.io.UncheckedIOException;
import java.util.Collection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.function.Function;

/** Small reusable building blocks so every screen looks and behaves the same way. */
public final class Ui {
    public static final String STYLESHEET =
            Objects.requireNonNull(Ui.class.getResource("/css/freshmart.css")).toExternalForm();
    private static final String ALL_CATEGORIES = "All categories";
    private static final DateTimeFormatter DATE =DateTimeFormatter.ofPattern("EEE, dd MMM yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private Ui() { }

    // ---------- Text ----------

    public static Label label(String text, String... styleClasses) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        return label;
    }

    /** Page heading with a grey line underneath. */
    public static VBox header(String title, String subtitle) {
        VBox box = new VBox(2, label(title, "page-title"), label(subtitle, "page-subtitle"));
        box.setPadding(new Insets(0, 0, 8, 0));
        return box;
    }

    public static String date(LocalDate date) { return date.format(DATE); }

    public static String dateTime(LocalDateTime dateTime) { return dateTime.format(DATE_TIME); }

    public static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        VBox.setVgrow(region, Priority.ALWAYS);
        return region;
    }

    // ---------- Cards ----------

    public static VBox card(Node... children) {
        VBox box = new VBox(12, children);
        box.getStyleClass().add("card");
        return box;
    }

    /** Summary card with a coloured accent bar. accent: "", "warning", "danger" or "info". */
    public static HBox statCard(String caption, String value, String accent, Runnable onClick) {
        Region bar = new Region();
        bar.getStyleClass().addAll("stat-accent", accent);
        VBox text = new VBox(2, label(value, "stat-value"), label(caption, "stat-label"));
        HBox card = new HBox(14, bar, text);
        card.getStyleClass().addAll("card", "stat-card");
        card.setMinWidth(170);
        HBox.setHgrow(card, Priority.ALWAYS);
        if (onClick != null) card.setOnMouseClicked(e -> onClick.run());
        return card;
    }

    // ---------- Badges ----------

    public static Label badge(String text, String kind) {
        Label badge = label(text, "badge", "badge-" + kind);
        badge.setMinWidth(Region.USE_PREF_SIZE);
        return badge;
    }

    public static Label stockBadge(StockStatus status) {
        return badge(status.toString(), switch (status) {
            case IN_STOCK -> "success";
            case LOW_STOCK -> "warning";
            case OUT_OF_STOCK -> "danger";
        });
    }

    public static Label orderBadge(OrderStatus status) {
        return badge(status.toString(), switch (status) {
            case PLACED -> "warning";
            case CONFIRMED, PREPARING -> "info";
            case OUT_FOR_DELIVERY -> "neutral";
            case DELIVERED -> "success";
            case CANCELLED -> "danger";
        });
    }

    // ---------- Tables ----------

    public static <S> TableColumn<S, String> column(String title, Function<S, String> value, double prefWidth) {
        TableColumn<S, String> column = new TableColumn<>(title);
        column.setCellValueFactory(c -> new ReadOnlyStringWrapper(value.apply(c.getValue())));
        column.setPrefWidth(prefWidth);
        return column;
    }

    /** A column that shows a node (e.g. a status badge) instead of plain text. */
    public static <S> TableColumn<S, S> nodeColumn(String title, Function<S, Node> node, double prefWidth) {
        TableColumn<S, S> column = new TableColumn<>(title);
        column.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        column.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(S item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : node.apply(item));
            }
        });
        column.setPrefWidth(prefWidth);
        column.setSortable(false);
        return column;
    }

    public static <S> TableView<S> table(String emptyMessage) {
        TableView<S> table = new TableView<>();
        table.setPlaceholder(label(emptyMessage, "empty-state"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(table, Priority.ALWAYS);
        return table;
    }

    /**
     * Replaces a table's rows and forces every cell to redraw. Rows are the live model objects, so
     * after an edit (new status, stock or name) the "new" row is the same instance as the old one and
     * JavaFX would otherwise skip redrawing it, leaving stale values on screen.
     */
    public static <S> void setRows(TableView<S> table, Collection<S> rows) {
        table.setItems(FXCollections.observableArrayList(rows));
        table.refresh();
    }

    // ---------- Forms ----------

    public static GridPane form() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        return grid;
    }

    public static void addField(GridPane grid, int row, String caption, Node field) {
        Label label = label(caption, "field-label");
        label.setMinWidth(Region.USE_PREF_SIZE);
        grid.add(label, 0, row);
        grid.add(field, 1, row);
        GridPane.setHgrow(field, Priority.ALWAYS);
        GridPane.setValignment(label, javafx.geometry.VPos.CENTER);
    }

    /** Category drop-down whose first entry, "All categories", means no filter. */
    public static ComboBox<String> categoryFilter() {
        ComboBox<String> combo = new ComboBox<>();
        combo.getItems().add(ALL_CATEGORIES);
        for (Category c : Category.values()) combo.getItems().add(c.toString());
        combo.getSelectionModel().selectFirst();
        return combo;
    }

    /** The chosen category, or null for "All categories". */
    public static Category selectedCategory(ComboBox<String> combo) {
        for (Category c : Category.values()) if (c.toString().equals(combo.getValue())) return c;
        return null;
    }

    public static BigDecimal parseMoney(String text, String field) {
        try {
            return new BigDecimal(Validator.requireText(text, field).replace(",", ""));
        } catch (NumberFormatException e) {
            throw new ValidationException(field + " must be a number, e.g. 450.00");
        }
    }

    public static int parseWholeNumber(String text, String field) {
        try {
            return Integer.parseInt(Validator.requireText(text, field));
        } catch (NumberFormatException e) {
            throw new ValidationException(field + " must be a whole number.");
        }
    }

    public static HBox row(double spacing, Node... children) {
        HBox box = new HBox(spacing, children);
        box.setAlignment(Pos.CENTER_LEFT);
        // Buttons and labels keep their full text; text fields and spacers absorb any shortage of space.
        for (Node child : children) {
            if (child instanceof Labeled labeled) labeled.setMinWidth(Region.USE_PREF_SIZE);
        }
        return box;
    }

    // ---------- Dialogs ----------

    /**
     * Runs a user action and turns rule violations into a friendly error dialog. Event handlers
     * call services through this, so they contain no business logic themselves.
     * @return true when the action succeeded
     */
    public static boolean attempt(Runnable action) {
        try {
            action.run();
            return true;
        } catch (ValidationException e) {
            error("Please check your input", e.getMessage());
        } catch (UncheckedIOException e) {
            error("Save failed", e.getMessage());
        }
        return false;
    }

    public static void error(String header, String message) { show(Alert.AlertType.ERROR, "Error", header, message); }

    public static void info(String header, String message) { show(Alert.AlertType.INFORMATION, "FreshMart", header, message); }

    public static boolean confirm(String header, String message) {
        Alert alert = alert(Alert.AlertType.CONFIRMATION, "Please confirm", header, message);
        return alert.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    private static void show(Alert.AlertType type, String title, String header, String message) {
        alert(type, title, header, message).showAndWait();
    }

    private static Alert alert(Alert.AlertType type, String title, String header, String message) {
        Alert alert = new Alert(type, message);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.getDialogPane().getStylesheets().add(STYLESHEET);
        alert.getDialogPane().setMinWidth(420);
        return alert;
    }
}
