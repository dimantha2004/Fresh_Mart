package com.freshmart;

import com.freshmart.model.Category;
import com.freshmart.model.Order;
import com.freshmart.model.OrderStatus;
import com.freshmart.ui.Portals;
import com.freshmart.ui.Shell;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Labeled;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Manual GUI walkthrough tool (not a unit test). It starts the real application on a separate
 * database (freshmart_tour), drives the real controls (typing, clicking, dialogs) through the main customer and
 * administrator workflows, and saves a PNG of each state to docs/screenshots. Any exception stops
 * the run with a stack trace, so a clean run is evidence that every step behaved as scripted.
 *
 * Run: java -cp <test classpath incl. JavaFX jars> com.freshmart.ScreenshotTour
 */
public final class ScreenshotTour {
    private static final Path OUT = Path.of("docs", "screenshots");

    public static void main(String[] args) throws IOException {
        Path temp = Files.createTempDirectory("freshmart-tour");
        System.setProperty("freshmart.images", temp.resolve("product-images").toString());
        // A separate database, emptied first, so the walkthrough never touches the real data.
        var config = com.freshmart.repository.DatabaseConfig.load().withSchema("freshmart_tour");
        try (var c = java.sql.DriverManager.getConnection(config.url(), config.user(), config.password());
             var statement = c.createStatement()) {
            statement.execute("DROP DATABASE freshmart_tour");
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException(e);
        }
        System.setProperty("db.url", config.url());
        var db = new com.freshmart.repository.Database(new com.freshmart.repository.MySqlStorage(config));
        SampleData.seed(db, Services.create(db, java.time.Clock.systemDefaultZone(), temp.resolve("product-images")));
        Files.createDirectories(OUT);
        try (var old = Files.list(OUT)) {
            for (Path p : old.toList()) Files.deleteIfExists(p);
        }
        Application.launch(Tour.class, args);
    }

    public static class Tour extends Application {
        private final List<Runnable> steps = new ArrayList<>();
        private int shotNumber;
        private Stage stage;

        @Override
        public void start(Stage primary) {
            stage = primary;
            FreshMartApp app = new FreshMartApp();
            app.start(primary);
            Services s = app.services();

            // ---------- Login and registration ----------
            shoot("login-customer");
            step(() -> { type(main(), ".password-field", 0, "Customer@123"); ((ButtonBase) main().lookup(".eye-button")).fire(); });
            shoot("login-password-revealed");
            step(() -> {
                if (!((com.freshmart.ui.PasswordInput) main().lookup(".password-input")).isRevealed()) {
                    throw new IllegalStateException("Eye button did not reveal the password");
                }
                ((ButtonBase) main().lookup(".eye-button")).fire(); // hide again
            });
            step(() -> { type(main(), ".text-field", 0, SampleData.CUSTOMER_EMAIL); type(main(), ".password-field", 0, "WrongPass1"); click(main(), "Sign in"); });
            shoot("login-wrong-password-error");
            step(() -> click(main(), "Administrator"));
            shoot("login-administrator");
            step(() -> click(main(), "Customer"));
            step(() -> click(main(), "Create a customer account"));   // swaps the form in place
            shoot("registration");
            step(() -> {
                type(main(), ".text-field", 0, "12345");            // invalid NIC
                type(main(), ".text-field", 1, "Test Customer");
                type(main(), ".text-field", 2, "0771112233");
                type(main(), ".text-field", 3, "test@example.com");
                type(main(), ".text-area", 0, "1 Main Street, Galle");
                type(main(), ".password-field", 0, "Secret123");
                type(main(), ".password-field", 1, "Secret123");
                click(main(), "Create account");
            });
            shoot("registration-invalid-nic-error");
            step(() -> type(main(), ".text-field", 0, "200198765432"));
            blockingStep(() -> click(main(), "Create account"));
            shootTop("registration-success");
            step(() -> click(top(), "OK"));
            shoot("new-customer-home");
            step(() -> click(main(), "Log out"));
            shoot("after-logout-login-screen");

            // ---------- Administrator ----------
            step(() -> app.showAdministratorPortal(s.auth().loginAdministrator(SampleData.ADMIN_USERNAME, SampleData.ADMIN_PASSWORD)));
            shoot("admin-dashboard");
            step(() -> shell().show(Portals.ADMIN_PRODUCTS));
            shoot("admin-products");
            // The Add dialog is modal; the following steps run inside its event loop.
            blockingStep(() -> click(main(), "+ Add product"));
            step(() -> {
                Parent d = top();
                type(d, ".text-field", 0, "V007");
                type(d, ".text-field", 1, "Pumpkin (1kg)");
                ((ComboBox<Category>) d.lookup(".combo-box")).setValue(Category.VEGETABLES);
                type(d, ".text-field", 2, "-50");
                type(d, ".text-field", 3, "40");
                click(d, "Save");
            });
            shootTop("admin-add-product-invalid-price");
            step(() -> { type(top(), ".text-field", 2, "275.00"); click(top(), "Save"); });
            step(() -> type(main(), ".text-field", 0, "pumpkin"));
            shoot("admin-product-added-and-searched");
            // The native file chooser cannot be scripted, so store an image for V007 directly (same code path the
            // dialog uses after "Choose image…"), then check it shows in the table and in the Edit dialog.
            step(() -> {
                try (var in = FreshMartApp.class.getResourceAsStream("/images/products/V005.jpg")) {
                    Path tmp = Files.createTempFile("pumpkin", ".jpg");
                    Files.copy(in, tmp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    s.products().setImage("V007", tmp);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                shell().show(Portals.ADMIN_PRODUCTS);
            });
            step(() -> type(main(), ".text-field", 0, "pumpkin"));
            shoot("admin-product-uploaded-image-thumbnail");
            step(() -> selectRow(table(0), o -> true));
            blockingStep(() -> click(main(), "Edit"));
            shootTop("admin-edit-product-image-preview");
            step(() -> click(top(), "Cancel"));

            step(() -> shell().show(Portals.ADMIN_INVENTORY));
            shoot("admin-inventory");
            step(() -> click(main(), "Low Stock"));
            shoot("admin-inventory-low-stock-filter");
            step(() -> {
                selectRow(table(1), o -> o instanceof com.freshmart.model.Product p && p.getProductId().equals("H004"));
            });
            step(() -> {
                ((Spinner<?>) main().lookup(".spinner")).getEditor().setText("40");
                click(main(), "Update stock");
                click(main(), "All");
            });
            shoot("admin-inventory-stock-updated");
            step(() -> selectRow(table(1), o -> o instanceof com.freshmart.model.Product p && p.getProductId().equals("H002")));
            step(() -> {
                setStatusBox(com.freshmart.model.StockStatus.OUT_OF_STOCK);
                click(main(), "Set status");
            });
            step(() -> selectRow(table(1), o -> o instanceof com.freshmart.model.Product p && p.getProductId().equals("H002")));
            shoot("admin-inventory-status-set");
            // GUI-M4: cancelling the remove confirmation keeps the product
            step(() -> shell().show(Portals.ADMIN_PRODUCTS));
            step(() -> selectRow(table(0), o -> true));
            int[] before = new int[1];
            step(() -> before[0] = s.products().count());
            blockingStep(() -> click(main(), "Remove"));
            shootTop("remove-product-confirm-dialog");
            step(() -> click(top(), "Cancel"));
            step(() -> check(s.products().count() == before[0], "product was removed after Cancel"));
            shoot("remove-product-cancelled");

            step(() -> shell().show(Portals.ADMIN_CUSTOMERS));
            step(() -> selectRow(table(0), o -> true));
            shoot("admin-customers");

            step(() -> shell().show(Portals.ADMIN_ORDERS));
            shoot("admin-orders");
            blockingStep(() -> click(main(), "Confirm next order"));   // FIFO: oldest pending first
            shootTop("admin-confirm-next-pending");
            step(() -> click(top(), "OK"));
            step(() -> selectRow(table(0), o -> ((Order) o).getStatus() == OrderStatus.CONFIRMED));
            step(() -> click(main(), "Mark as Preparing"));
            shoot("admin-order-advanced-to-preparing");
            step(() -> selectRow(table(0), o -> ((Order) o).getStatus() == OrderStatus.OUT_FOR_DELIVERY));
            shoot("admin-order-out-for-delivery-cannot-cancel");

            // ---------- Customer ----------
            step(() -> app.showCustomerPortal(s.auth().loginCustomer(SampleData.CUSTOMER_EMAIL, SampleData.CUSTOMER_PASSWORD)));
            shoot("customer-home");
            step(() -> shell().show(Portals.SHOP));
            shoot("shop-browse");
            step(() -> click(main(), "Dairy"));
            shoot("shop-category-dairy");
            step(() -> { click(main(), "All"); type(main(), ".text-field", 0, "milk"); });
            shoot("shop-search-by-name");
            step(() -> type(main(), ".text-field", 0, "D0"));
            shoot("shop-search-by-id-prefix");
            step(() -> type(main(), ".text-field", 0, ""));
            // Add three products with the real buttons; 11 detergents take the order above LKR 10,000.
            addToCart("Bananas - Ambul (1kg)", "1");
            addToCart("Curd (1L clay pot)", "1");
            addToCart("Laundry Detergent (1kg)", "11");
            shoot("shop-added-to-cart");

            step(() -> shell().show(Portals.CART));
            step(() -> ((DatePicker) main().lookup(".date-picker")).setValue(s.orders().earliestDeliveryDate()));
            shoot("checkout-discount-applied");
            blockingStep(() -> click(main(), "Place order"));        // no time slot chosen yet
            shootTop("checkout-missing-slot-error");
            step(() -> click(top(), "OK"));
            step(() -> ((RadioButton) main().lookup(".radio-button")).setSelected(true));
            blockingStep(() -> click(main(), "Place order"));
            shootTop("order-placed-confirmation");
            step(() -> click(top(), "OK"));
            shootTop("invoice-new-order");
            step(() -> ((Stage) top().getScene().getWindow()).close());
            shoot("my-orders");

            step(() -> selectRow(table(0), o -> ((Order) o).getStatus() == OrderStatus.PLACED));
            blockingStep(() -> click(main(), "Cancel order"));
            shootTop("cancel-order-confirm-dialog");
            step(() -> click(top(), "OK"));                           // confirm -> service cancels -> info alert
            step(() -> click(top(), "OK"));
            shoot("my-orders-after-cancel");
            step(() -> selectRow(table(0), o -> ((Order) o).getStatus() == OrderStatus.OUT_FOR_DELIVERY));
            shoot("my-orders-out-for-delivery-cannot-cancel");

            step(() -> shell().show(Portals.PROFILE));
            shoot("profile");
            // GUI-M6: mismatched new passwords
            step(() -> {
                type(main(), ".password-field", 0, SampleData.CUSTOMER_PASSWORD);
                type(main(), ".password-field", 1, "Newpass123");
                type(main(), ".password-field", 2, "Different123");
            });
            blockingStep(() -> click(main(), "Change password"));
            shootTop("password-mismatch-error");
            step(() -> click(top(), "OK"));
            // GUI-M5: change email to another customer's
            step(() -> type(main(), ".text-field", 3, "kavindi@example.com"));
            blockingStep(() -> click(main(), "Save changes"));
            shootTop("profile-duplicate-email-error");
            step(() -> click(top(), "OK"));
            step(() -> check(s.auth().loginCustomer(SampleData.CUSTOMER_EMAIL, SampleData.CUSTOMER_PASSWORD) != null, "email changed"));
            step(() -> shell().show(Portals.NOTIFICATIONS));
            shoot("customer-notifications");
            step(() -> shell().show(Portals.HOME));
            shoot("customer-home-latest-update");
            // GUI-M8: minimum window size
            step(() -> { stage.setWidth(1100); stage.setHeight(700); });
            step(() -> shell().show(Portals.SHOP));
            shoot("minimum-window-size");
            steps.add(() -> { System.out.println("Tour finished: " + shotNumber + " screenshots in " + OUT.toAbsolutePath()); Platform.exit(); });
            runNext(0);
        }

        // ---------- Step plumbing ----------

        private void step(Runnable action) { steps.add(action); }

        /** Marks a step that opens a modal dialog: the next step is scheduled before it runs. */
        private void blockingStep(Runnable action) { steps.add(new Blocking(action)); }

        private record Blocking(Runnable action) implements Runnable {
            public void run() { action.run(); }
        }

        private void shoot(String name) { steps.add(() -> save(stage.getScene(), name)); }

        private void shootTop(String name) { steps.add(() -> save(top().getScene(), name)); }

        private void runNext(int i) {
            if (i >= steps.size()) return;
            PauseTransition pause = new PauseTransition(Duration.millis(500));
            pause.setOnFinished(e -> {
                Runnable step = steps.get(i);
                if (step instanceof Blocking) {
                    // Modal dialogs cannot open inside an animation callback, so run it as a normal event,
                    // and keep the tour going inside the dialog's nested event loop.
                    runNext(i + 1);
                    Platform.runLater(() -> runSafely(i, step));
                } else {
                    runSafely(i, step);
                    runNext(i + 1);
                }
            });
            pause.play();
        }

        private static void runSafely(int i, Runnable step) {
            try {
                step.run();
            } catch (RuntimeException ex) {
                System.err.println("Tour step " + i + " failed:");
                ex.printStackTrace();
                Platform.exit();
                System.exit(1);
            }
        }

        // ---------- UI helpers ----------

        private Parent main() { return stage.getScene().getRoot(); }

        /** The most recently opened window other than the main one (dialog, alert or invoice). */
        private Parent top() {
            List<Window> others = Window.getWindows().stream().filter(w -> w != stage && w.isShowing()).toList();
            if (others.isEmpty()) throw new IllegalStateException("No dialog is open");
            return others.get(others.size() - 1).getScene().getRoot();
        }

        private Shell shell() { return (Shell) main(); }

        private static void click(Parent root, String text) {
            List<Node> all = new ArrayList<>();
            collect(root, all);
            ButtonBase button = all.stream()
                    .filter(n -> n instanceof ButtonBase b && text.equals(b.getText()) && !b.isDisabled())
                    .map(n -> (ButtonBase) n).findFirst()
                    .orElseThrow(() -> new IllegalStateException("No enabled button '" + text + "'"));
            button.fire();
        }

        /** Depth-first walk of the rendered scene graph (includes skin children such as ScrollPane content). */
        private static void collect(Parent parent, List<Node> into) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                into.add(child);
                if (child instanceof Parent p) collect(p, into);
            }
        }

        private static void type(Parent root, String selector, int index, String text) {
            List<Node> fields = root.lookupAll(selector).stream().filter(n -> n instanceof TextInputControl).toList();
            ((TextInputControl) fields.get(index)).setText(text);
        }

        private TableView<Object> table(int index) {
            @SuppressWarnings("unchecked")
            List<TableView<Object>> tables = main().lookupAll(".table-view").stream().map(n -> (TableView<Object>) n).toList();
            return tables.get(index);
        }

        private static void selectRow(TableView<Object> table, Predicate<Object> which) {
            Object item = table.getItems().stream().filter(which).findFirst()
                    .orElseThrow(() -> new IllegalStateException("No matching table row"));
            table.getSelectionModel().select(item);
        }

        /** Sets the quantity on the named product's card and presses its Add to cart button. */
        private void addToCart(String productName, String quantity) {
            step(() -> {
                Parent card = (Parent) main().lookupAll(".product-card").stream().filter(n -> {
                    List<Node> inside = new ArrayList<>();
                    collect((Parent) n, inside);
                    return inside.stream().anyMatch(x -> x instanceof Labeled l && productName.equals(l.getText()));
                }).findFirst().orElseThrow(() -> new IllegalStateException("No card for " + productName));
                List<Node> inside = new ArrayList<>();
                collect(card, inside);
                Spinner<?> spinner = (Spinner<?>) inside.stream().filter(n -> n instanceof Spinner<?>).findFirst().orElseThrow();
                spinner.getEditor().setText(quantity);
                click(card, "Add to cart");
            });
        }

        @SuppressWarnings("unchecked")
        private void setStatusBox(com.freshmart.model.StockStatus status) {
            ComboBox<com.freshmart.model.StockStatus> box = (ComboBox<com.freshmart.model.StockStatus>) main().lookupAll(".combo-box").stream()
                    .filter(n -> ((ComboBox<?>) n).getItems().contains(status)).findFirst().orElseThrow();
            box.setValue(status);
        }

        private static void check(boolean condition, String problem) {
            if (!condition) throw new IllegalStateException(problem);
        }

        private void save(Scene scene, String name) {
            String file = String.format("%02d-%s.png", ++shotNumber, name);
            WritableImage image = scene.snapshot(null);
            int w = (int) image.getWidth(), h = (int) image.getHeight();
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            PixelReader reader = image.getPixelReader();
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) out.setRGB(x, y, reader.getArgb(x, y));
            try {
                ImageIO.write(out, "png", new File(OUT.toFile(), file));
                System.out.println("saved " + file);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }
}
