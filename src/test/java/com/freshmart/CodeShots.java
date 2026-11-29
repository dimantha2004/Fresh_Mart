package com.freshmart;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Manual tool (not a unit test): renders selected methods from the real source files as PNG images
 * with their actual line numbers, for the "screenshots of the code" required by the coursework.
 * Each shot is located by text anchors, so the images always match the current code.
 * Writes docs/report/code/*.png and docs/report/code/index.csv (name, file, first line, last line).
 */
public final class CodeShots {
    private static final Path SRC = Path.of("src", "main", "java", "com", "freshmart");
    private static final Path OUT = Path.of("docs", "report", "code");

    /** name, file under com/freshmart, first anchor, last anchor (the method containing it ends the shot; null = same as first). */
    private static final String[][] SHOTS = {
            {"i-product-crud", "service/ProductService.java", "public Product addProduct(", "public void removeProduct("},
            {"i-stock-update", "service/ProductService.java", "public void updateStock(", "public Map<Category, List<Product>> inventoryByCategory()"},
            {"i-product-status", "model/Product.java", "public StockStatus getStockStatus()", "public void setStockStatus("},
            {"i-register", "service/CustomerService.java", "public Customer register(", "public void updateProfile("},
            {"i-validator", "util/Validator.java", "public static String nic(", "public static String phone("},
            {"i-password-hash", "util/PasswordHasher.java", "public static String hash(", "public static boolean matches("},
            {"i-search", "service/ProductService.java", "public List<Product> search(", "public List<Product> browse("},
            {"i-search-algorithms", "algorithm/ProductSearch.java", "public static List<Product> linearSearchByName(", "public static List<Product> binarySearchByIdPrefix("},
            {"i-merge-sort", "algorithm/MergeSort.java", "public static <T> List<T> sort(", "private static <T> List<T> merge("},
            {"i-place-order", "service/OrderService.java", "public Order placeOrder(", null},
            {"i-cancel-history", "service/OrderService.java", "public void cancelOrder(Customer", "private void cancel(Order order)"},
            {"i-fifo", "service/OrderService.java", "public Queue<Order> pendingQueue()", "public Optional<Order> confirmNextPending()"},
            {"i-invoice-issue", "model/Invoice.java", "public static Invoice issue(", null},
            {"i-snapshot", "model/OrderItem.java", "public record OrderItem(", null},
            {"i-db-save", "repository/MySqlStorage.java", "public void save(DataStore data)", null},
            {"i-db-insert", "repository/MySqlStorage.java", "private static void insert(Connection c", null},
            {"i-image-store", "repository/ProductImageStore.java", "public String save(String productId, InputStream image", null},
            {"i-image-service", "service/ProductService.java", "public void setImage(", "public void removeImage("},
            {"p-builder-steps", "model/OrderBuilder.java", "public OrderBuilder(LocalDate today", "public OrderBuilder initialState("},
            {"p-builder-build", "model/OrderBuilder.java", "public Order build(", "private List<OrderItem> validatedItems()"},
            {"p-observer-interface", "notification/OrderObserver.java", "public interface OrderObserver", null},
            {"p-observer-subject", "notification/OrderStatusPublisher.java", "public class OrderStatusPublisher", null},
            {"p-observer-concrete", "notification/CustomerNotifier.java", "public void orderStatusChanged(", null},
            {"p-observer-wiring", "Services.java", "public static Services create(", null},
            {"p-strategy-interface", "pricing/PricingStrategy.java", "public interface PricingStrategy", null},
            {"p-strategy-concrete", "pricing/DairyPricing.java", "public class DairyPricing", null},
            {"p-strategy-catalogue", "pricing/PricingCatalogue.java", "public static PricingCatalogue standard()", "public PricingStrategy of("},
            {"p-state-interface", "model/state/OrderState.java", "public interface OrderState", null},
            {"p-state-preparing", "model/state/PreparingState.java", "public record PreparingState", null},
            {"p-state-out", "model/state/OutForDeliveryState.java", "public record OutForDeliveryState", null},
            {"p-state-context", "model/Order.java", "public void advance()", "public OrderStatus getStatus()"},
            {"p-decorator-base", "billing/BillDecorator.java", "public abstract class BillDecorator", null},
            {"p-decorator-discount", "billing/DiscountDecorator.java", "public class DiscountDecorator", null},
            {"p-decorator-delivery-tax", "billing/TaxDecorator.java", "public class TaxDecorator", null},
            {"p-decorator-chain", "billing/BillingService.java", "public static Bill calculate(", null},
    };

    private static final Set<String> KEYWORDS = Set.of("public", "private", "protected", "static", "final", "abstract", "class",
            "interface", "enum", "record", "extends", "implements", "return", "if", "else", "for", "while", "new", "throw",
            "throws", "try", "catch", "void", "int", "long", "double", "boolean", "null", "true", "false", "this", "super",
            "switch", "case", "default", "var", "import", "package");
    private static final Pattern TOKENS = Pattern.compile("(\"(?:\\\\.|[^\"\\\\])*\")|(//.*$)|(@\\w+)|(\\b[A-Za-z_]\\w*\\b)|(\\b\\d[\\d_.]*\\b)|(.)");

    public static void main(String[] args) throws IOException {
        Files.createDirectories(OUT);
        Application.launch(Renderer.class, args);
    }

    public static class Renderer extends Application {
        @Override
        public void start(Stage stage) throws IOException {
            List<String> index = new ArrayList<>(List.of("name,file,firstLine,lastLine"));
            for (String[] shot : SHOTS) {
                Path file = SRC.resolve(shot[1]);
                List<String> lines = Files.readAllLines(file);
                int first = withLeadingComment(lines, find(lines, shot[2], 0));
                int lastAnchor = shot[3] == null ? find(lines, shot[2], 0) : find(lines, shot[3], first);
                int last = blockEnd(lines, lastAnchor);
                VBox image = render("src/main/java/com/freshmart/" + shot[1], lines, first, last);
                Scene scene = new Scene(image);
                stage.setScene(scene);
                save(scene, OUT.resolve(shot[0] + ".png").toFile());
                index.add(String.join(",", shot[0], shot[1], String.valueOf(first + 1), String.valueOf(last + 1)));
                System.out.printf("%-28s %s lines %d-%d%n", shot[0], shot[1], first + 1, last + 1);
            }
            Files.write(OUT.resolve("index.csv"), index);
            Platform.exit();
        }
    }

    /** Index of the first line at or after {@code from} containing the anchor text. */
    static int find(List<String> lines, String anchor, int from) {
        for (int i = from; i < lines.size(); i++) if (lines.get(i).contains(anchor)) return i;
        throw new IllegalStateException("Anchor not found: " + anchor);
    }

    /** Moves the start up over a Javadoc/comment block and annotations directly above the anchor. */
    static int withLeadingComment(List<String> lines, int start) {
        int i = start;
        while (i > 0) {
            String prev = lines.get(i - 1).trim();
            if (prev.startsWith("*") || prev.startsWith("/**") || prev.startsWith("/*") || prev.startsWith("//") || prev.startsWith("@")) i--;
            else break;
        }
        return i;
    }

    /** Last line of the block (method/class) that starts on {@code start}, by brace matching outside strings and comments. */
    static int blockEnd(List<String> lines, int start) {
        int depth = 0;
        boolean opened = false;
        for (int i = start; i < lines.size(); i++) {
            String code = lines.get(i).replaceAll("\"(?:\\\\.|[^\"\\\\])*\"", "\"\"").replaceAll("'.'", "''").replaceAll("//.*$", "");
            for (char c : code.toCharArray()) {
                if (c == '{') { depth++; opened = true; }
                else if (c == '}') depth--;
                else if (c == ';' && !opened && depth == 0) return i; // abstract/interface method
            }
            if (opened && depth == 0) return i;
        }
        throw new IllegalStateException("Unbalanced braces from line " + (start + 1));
    }

    private static VBox render(String path, List<String> lines, int first, int last) {
        // Remove the common indentation so the snippet starts at the left margin.
        int indent = Integer.MAX_VALUE;
        for (int i = first; i <= last; i++) {
            String l = lines.get(i);
            if (!l.isBlank()) indent = Math.min(indent, l.length() - l.stripLeading().length());
        }
        Font mono = Font.font("Consolas", 13);
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(1);
        boolean inBlockComment = false;
        for (int i = first; i <= last; i++) {
            String l = lines.get(i);
            String code = l.length() >= indent ? l.substring(indent) : l.strip();
            Label number = new Label(String.valueOf(i + 1));
            number.setFont(mono);
            number.setTextFill(Color.web("#9AA5A0"));
            number.setMinWidth(34);
            number.setStyle("-fx-alignment: center-right;");
            TextFlow flow = new TextFlow();
            String trimmed = code.trim();
            if (inBlockComment || trimmed.startsWith("/*") || trimmed.startsWith("*")) {
                flow.getChildren().add(text(code, "#6A8759", mono, false, true));
                inBlockComment = !trimmed.endsWith("*/") && (inBlockComment || trimmed.startsWith("/*"));
            } else {
                highlight(code, flow, mono);
            }
            grid.add(number, 0, i - first);
            grid.add(flow, 1, i - first);
        }
        Label header = new Label(path + "   (lines " + (first + 1) + "-" + (last + 1) + ")");
        header.setFont(Font.font("Segoe UI", FontWeight.BOLD, 12));
        header.setTextFill(Color.web("#1B5E20"));
        VBox box = new VBox(10, header, grid);
        box.setPadding(new Insets(14, 20, 16, 12));
        box.setStyle("-fx-background-color: #FBFCFB; -fx-border-color: #D5DED8; -fx-border-width: 1;");
        return box;
    }

    private static void highlight(String code, TextFlow flow, Font mono) {
        Matcher m = TOKENS.matcher(code);
        while (m.find()) {
            String tok = m.group();
            if (m.group(1) != null) flow.getChildren().add(text(tok, "#2E7D32", mono, false, false));
            else if (m.group(2) != null) flow.getChildren().add(text(tok, "#6A8759", mono, false, true));
            else if (m.group(3) != null) flow.getChildren().add(text(tok, "#9C6500", mono, false, false));
            else if (m.group(4) != null && KEYWORDS.contains(tok)) flow.getChildren().add(text(tok, "#0B3D91", mono, true, false));
            else if (m.group(5) != null) flow.getChildren().add(text(tok, "#B35C00", mono, false, false));
            else flow.getChildren().add(text(tok, "#1F2A24", mono, false, false));
        }
    }

    private static Text text(String s, String color, Font base, boolean bold, boolean italic) {
        Text t = new Text(s);
        t.setFont(Font.font(base.getFamily(), bold ? FontWeight.BOLD : FontWeight.NORMAL, italic ? FontPosture.ITALIC : FontPosture.REGULAR, base.getSize()));
        t.setFill(Color.web(color));
        return t;
    }

    private static void save(Scene scene, File file) {
        WritableImage image = scene.snapshot(null);
        int w = (int) image.getWidth(), h = (int) image.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        PixelReader reader = image.getPixelReader();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) out.setRGB(x, y, reader.getArgb(x, y));
        try {
            ImageIO.write(out, "png", file);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
