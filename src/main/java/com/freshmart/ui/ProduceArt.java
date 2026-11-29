package com.freshmart.ui;

import com.freshmart.model.Product;
import com.freshmart.repository.ProductImageStore;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.QuadCurveTo;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.transform.Scale;

import java.io.InputStream;
import java.util.Optional;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Grocery illustrations drawn with JavaFX shapes, so no image files are needed and they stay sharp
 * at any size. Each drawing uses a 100 x 100 coordinate box and is scaled by {@link #sized}.
 */
public final class ProduceArt {

    /**
     * Name keyword -> drawing. Checked in insertion order, so more specific keywords come first
     * ("milk powder" before "milk", "pineapple" before "apple").
     */
    private static final Map<String, Supplier<Group>> BY_KEYWORD = new LinkedHashMap<>();
    static {
        BY_KEYWORD.put("milk powder", ProduceArt::milkPowder);
        BY_KEYWORD.put("pineapple", ProduceArt::pineapple);
        BY_KEYWORD.put("carrot", ProduceArt::carrot);
        BY_KEYWORD.put("leek", ProduceArt::leek);
        BY_KEYWORD.put("tomato", ProduceArt::tomato);
        BY_KEYWORD.put("bean", ProduceArt::greenBeans);
        BY_KEYWORD.put("potato", ProduceArt::potato);
        BY_KEYWORD.put("onion", ProduceArt::onion);
        BY_KEYWORD.put("broccoli", ProduceArt::broccoli);
        BY_KEYWORD.put("banana", ProduceArt::banana);
        BY_KEYWORD.put("papaya", ProduceArt::papaya);
        BY_KEYWORD.put("mango", ProduceArt::mango);
        BY_KEYWORD.put("apple", ProduceArt::apple);
        BY_KEYWORD.put("orange", ProduceArt::orange);
        BY_KEYWORD.put("yoghurt", ProduceArt::yoghurt);
        BY_KEYWORD.put("yogurt", ProduceArt::yoghurt);
        BY_KEYWORD.put("cheese", ProduceArt::cheese);
        BY_KEYWORD.put("butter", ProduceArt::butter);
        BY_KEYWORD.put("curd", ProduceArt::curd);
        BY_KEYWORD.put("milk", ProduceArt::milk);
        BY_KEYWORD.put("detergent", ProduceArt::laundryDetergent);
        BY_KEYWORD.put("dishwash", ProduceArt::dishwashLiquid);
        BY_KEYWORD.put("tissue", ProduceArt::toiletTissue);
        BY_KEYWORD.put("floor", ProduceArt::floorCleaner);
        BY_KEYWORD.put("soap", ProduceArt::soap);
        BY_KEYWORD.put("garbage", ProduceArt::garbageBags);
        BY_KEYWORD.put("spray", ProduceArt::sprayBottle);
    }

    private ProduceArt() { }

    /**
     * The picture for a product, width x height. In order of preference:
     * 1. the image the administrator uploaded for this product (ProductImageStore);
     * 2. a photo bundled with the app at /images/products/&lt;productId&gt;.jpg (or .png);
     * 3. the drawing matching the product name, or a generic grocery bag.
     * Photos are cropped to fill the area without stretching.
     */
    public static Node productImage(Product product, ProductImageStore uploads, double width, double height) {
        // java.nio.file.Path is written in full: "Path" in this class is the JavaFX shape used by the drawings.
        Optional<java.nio.file.Path> uploaded = uploads.resolve(product.getImagePath());
        if (uploaded.isPresent()) {
            Image photo = new Image(uploaded.get().toUri().toString(), width * 2, 0, true, true);
            if (!photo.isError()) return coverPhoto(photo, width, height);
        }
        return withoutUpload(product.getProductId(), product.getName(), width, height);
    }

    /** What a product shows when it has no uploaded image: its bundled photo, or else its drawing. */
    public static Node withoutUpload(String productId, String productName, double width, double height) {
        for (String ext : new String[] {".jpg", ".png"}) {
            try (InputStream in = ProduceArt.class.getResourceAsStream("/images/products/" + productId.trim().toUpperCase() + ext)) {
                if (in != null) return coverPhoto(new Image(in), width, height);
            } catch (java.io.IOException ignored) {
                // unreadable photo: fall back to the drawing
            }
        }
        return drawing(productName, height);
    }

    /** Preview of an image file chosen in the product dialog; null if the file is not a readable image. */
    public static Node preview(java.nio.file.Path file, double width, double height) {
        Image photo = new Image(file.toUri().toString(), width * 2, 0, true, true);
        return photo.isError() ? null : coverPhoto(photo, width, height);
    }

    /** The drawing for a product name, sized to leave some breathing room in larger areas. */
    public static Pane drawing(String productName, double height) {
        return sized(drawingFor(productName), height >= 60 ? height - 24 : height);
    }

    /** Crops the centre of the photo to the target aspect ratio ("cover"), with rounded corners. */
    private static ImageView coverPhoto(Image photo, double width, double height) {
        double targetRatio = width / height;
        double w = photo.getWidth(), h = photo.getHeight();
        double cropW = Math.min(w, h * targetRatio);
        double cropH = cropW / targetRatio;
        ImageView view = new ImageView(photo);
        view.setViewport(new javafx.geometry.Rectangle2D((w - cropW) / 2, (h - cropH) / 2, cropW, cropH));
        view.setFitWidth(width);
        view.setFitHeight(height);
        view.setSmooth(true);
        Rectangle clip = new Rectangle(width, height);
        double arc = Math.min(20, height / 3);
        clip.setArcWidth(arc);
        clip.setArcHeight(arc);
        view.setClip(clip);
        return view;
    }

    /** First drawing whose keyword appears in the name; a grocery bag when nothing matches. */
    public static Group drawingFor(String productName) {
        String name = productName.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, Supplier<Group>> entry : BY_KEYWORD.entrySet()) {
            if (name.contains(entry.getKey())) return entry.getValue().get();
        }
        return groceryBag();
    }

    /** Wraps a 100x100 drawing in a fixed-size box. */
    public static Pane sized(Group art, double size) {
        art.getTransforms().add(new Scale(size / 100, size / 100, 0, 0));
        Pane box = new Pane(art);
        box.setPrefSize(size, size);
        box.setMinSize(size, size);
        box.setMaxSize(size, size);
        return box;
    }

    // ---------------- Vegetables ----------------

    public static Group carrot() {
        return new Group(
                leaf(22, 16, 4, 13, -40), leaf(31, 10, 4, 14, -5), leaf(41, 13, 4, 13, 35),
                poly("#FB8C00", 24, 36, 38, 22, 48, 26, 86, 88, 80, 90),
                line(44, 40, 52, 36, "#E65100", 2.5), line(54, 54, 61, 50, "#E65100", 2.5), line(64, 68, 70, 65, "#E65100", 2.5));
    }

    public static Group leek() {
        Rectangle stalk = rect(41, 50, 18, 40, 10, "#F1F8E9");
        stalk.setStroke(Color.web("#C5E1A5"));
        return new Group(
                poly("#2E7D32", 42, 54, 22, 10, 34, 6, 52, 52),
                poly("#43A047", 47, 54, 54, 4, 66, 8, 57, 54),
                poly("#66BB6A", 52, 58, 78, 14, 86, 22, 59, 60),
                stalk, rect(41, 50, 18, 12, 6, "#DCEDC8"),
                line(45, 90, 41, 97, "#BCAAA4", 2), line(50, 91, 50, 98, "#BCAAA4", 2), line(55, 90, 59, 97, "#BCAAA4", 2));
    }

    public static Group tomato() {
        return new Group(
                ellipse(50, 60, 33, 28, "#E53935"),
                rotated(ellipse(37, 50, 6, 10, "#FFFFFF", 0.3), 30),
                poly("#2E7D32", 50, 29, 54, 36, 64, 32, 58, 40, 67, 44, 54, 43, 50, 49, 46, 43, 33, 44, 42, 40, 36, 32, 46, 36),
                line(50, 31, 52, 22, "#2E7D32", 3));
    }

    public static Group greenBeans() {
        return new Group(
                curve(18, 38, 48, 26, 84, 46, "#689F38", 9),
                curve(16, 58, 50, 46, 86, 66, "#7CB342", 9),
                curve(20, 78, 52, 68, 82, 86, "#8BC34A", 9),
                dot(84, 46, 2.5, "#33691E"), dot(86, 66, 2.5, "#33691E"), dot(82, 86, 2.5, "#33691E"));
    }

    public static Group potato() {
        return new Group(
                rotated(ellipse(70, 70, 18, 13, "#B98B4E"), 20),
                rotated(ellipse(46, 54, 34, 24, "#C8A165"), -12),
                rotated(ellipse(38, 45, 9, 4, "#FFFFFF", 0.25), -12),
                dot(36, 52, 2.2, "#8D6E63"), dot(54, 46, 2, "#8D6E63"), dot(62, 60, 2.2, "#8D6E63"), dot(42, 64, 1.8, "#8D6E63"));
    }

    public static Group onion() {
        Shape body = Shape.union(new Circle(50, 62, 26), new Polygon(39, 46, 50, 16, 61, 46));
        body.setFill(Color.web("#8E244D"));
        return new Group(
                body,
                curve(50, 18, 32, 52, 40, 86, "#B5547A", 2), curve(50, 18, 68, 52, 60, 86, "#B5547A", 2),
                curve(50, 18, 50, 52, 50, 88, "#B5547A", 2),
                line(50, 18, 48, 6, "#7CB342", 3),
                line(45, 88, 41, 95, "#D7CCC8", 2), line(50, 88, 50, 96, "#D7CCC8", 2), line(55, 88, 59, 95, "#D7CCC8", 2));
    }

    public static Group broccoli() {
        Shape crown = Shape.union(Shape.union(Shape.union(new Circle(32, 46, 15), new Circle(50, 34, 17)),
                Shape.union(new Circle(68, 46, 15), new Circle(42, 58, 12))), new Circle(58, 58, 12));
        crown.setFill(Color.web("#2E7D32"));
        return new Group(poly("#AED581", 43, 58, 57, 58, 62, 92, 38, 92), crown,
                dot(46, 30, 5, "#66BB6A"), dot(30, 42, 4, "#66BB6A"), dot(66, 42, 4, "#66BB6A"));
    }

    // ---------------- Fruits ----------------

    public static Group apple() {
        Shape body = Shape.union(new Circle(40, 60, 26), new Circle(60, 60, 26));
        body.setFill(Color.web("#E53935"));
        return new Group(body, rotated(ellipse(34, 52, 6, 11, "#FFFFFF", 0.35), 20),
                line(50, 36, 55, 20, "#6D4C41", 4), leaf(66, 24, 11, 5, -30));
    }

    public static Group banana() {
        Path banana = new Path(new MoveTo(18, 36), new QuadCurveTo(34, 88, 88, 62), new QuadCurveTo(46, 72, 28, 32), new ClosePath());
        banana.setFill(Color.web("#FDD835"));
        banana.setStroke(Color.web("#F9A825"));
        banana.setStrokeWidth(2);
        return new Group(banana, line(23, 34, 17, 24, "#6D4C41", 5), dot(87, 62, 3, "#6D4C41"));
    }

    public static Group papaya() {
        // Drawn upright, then tilted as a whole.
        Group cut = new Group(
                ellipse(50, 52, 26, 40, "#9CCC65"),
                ellipse(50, 52, 21, 35, "#FF7043"),
                ellipse(50, 54, 9, 20, "#FFAB91"),
                dot(48, 42, 2.6, "#212121"), dot(53, 47, 2.6, "#212121"), dot(47, 53, 2.6, "#212121"),
                dot(53, 58, 2.6, "#212121"), dot(49, 64, 2.6, "#212121"), dot(52, 69, 2.2, "#212121"));
        cut.setRotate(28);
        return new Group(cut);
    }

    public static Group pineapple() {
        Ellipse body = ellipse(50, 64, 22, 28, "#FBC02D");
        Group pattern = new Group();
        for (int i = -40; i <= 40; i += 10) {
            pattern.getChildren().add(line(30 + i, 36, 70 + i, 92, "#F57F17", 1.5));
            pattern.getChildren().add(line(70 + i, 36, 30 + i, 92, "#F57F17", 1.5));
        }
        pattern.setClip(new Ellipse(50, 64, 22, 28));
        return new Group(
                poly("#2E7D32", 50, 40, 56, 6, 58, 34), poly("#388E3C", 50, 40, 32, 14, 47, 36),
                poly("#43A047", 50, 40, 70, 14, 54, 36), poly("#66BB6A", 50, 40, 26, 30, 46, 40),
                poly("#66BB6A", 50, 40, 76, 28, 55, 40),
                body, pattern);
    }

    public static Group mango() {
        return new Group(
                rotated(ellipse(50, 58, 26, 34, "#FFB300"), -35),
                rotated(ellipse(58, 48, 12, 17, "#FB8C00", 0.85), -35),
                rotated(ellipse(61, 45, 7, 10, "#E53935", 0.45), -35),
                line(66, 30, 72, 20, "#6D4C41", 3), leaf(78, 20, 10, 4.5, -20));
    }

    public static Group orange() {
        return new Group(
                circle(50, 58, 30, "#FB8C00"),
                dot(40, 70, 1.5, "#FFA726"), dot(62, 72, 1.5, "#FFA726"), dot(66, 52, 1.5, "#FFA726"), dot(48, 82, 1.5, "#FFA726"),
                rotated(ellipse(38, 46, 7, 11, "#FFFFFF", 0.3), 30),
                dot(50, 29, 3, "#6D4C41"), leaf(62, 26, 11, 5, -25));
    }

    // ---------------- Dairy ----------------

    public static Group milk() {
        Rectangle body = rect(28, 42, 44, 52, 16, "#FFFFFF");
        body.setStroke(Color.web("#CFD8DC"));
        return new Group(body, poly("#FFFFFF", 37, 30, 63, 30, 72, 46, 28, 46), rect(38, 20, 24, 14, 0, "#FFFFFF"),
                rect(35, 11, 30, 11, 5, "#1E88E5"), rect(28, 58, 44, 20, 0, "#BBDEFB"), text(35, 72, "MILK", 11, "#1565C0"));
    }

    public static Group yoghurt() {
        return new Group(yoghurtCup(14, "#F06292", "#F8BBD0"), yoghurtCup(54, "#BA68C8", "#E1BEE7"));
    }

    private static Group yoghurtCup(double x, String lid, String band) {
        Polygon cup = poly("#FFFFFF", x, 42, x + 32, 42, x + 27, 88, x + 5, 88);
        cup.setStroke(Color.web("#B0BEC5"));
        return new Group(cup, poly(band, x + 1.5, 56, x + 30.5, 56, x + 29.3, 68, x + 2.7, 68), rect(x - 2, 35, 36, 8, 4, lid));
    }

    public static Group cheese() {
        return new Group(
                poly("#FFCA28", 14, 60, 86, 48, 86, 80, 14, 84),
                poly("#FFE082", 14, 60, 60, 30, 86, 48),
                dot(36, 70, 5, "#F9A825"), dot(62, 66, 4, "#F9A825"), dot(76, 74, 3, "#F9A825"), dot(56, 44, 3.5, "#FFCA28"));
    }

    public static Group butter() {
        Polygon wrapFront = poly("#FFFFFF", 16, 48, 46, 58, 46, 80, 16, 70);
        wrapFront.setStroke(Color.web("#90CAF9"));
        Polygon wrapTop = poly("#FFFFFF", 16, 48, 36, 41, 66, 51, 46, 58);
        wrapTop.setStroke(Color.web("#90CAF9"));
        return new Group(
                poly("#FFF59D", 16, 48, 56, 34, 86, 44, 46, 58),
                poly("#FDD835", 46, 58, 86, 44, 86, 66, 46, 80),
                wrapFront, wrapTop, line(20, 60, 42, 67, "#64B5F6", 2));
    }

    public static Group curd() {
        return new Group(
                ellipse(50, 66, 33, 25, "#A1563A"),
                curve(20, 66, 50, 78, 80, 66, "#C0774F", 3),
                ellipse(50, 45, 27, 8, "#7B3F26"),
                ellipse(50, 45, 22, 5.5, "#FFFDE7"));
    }

    public static Group milkPowder() {
        return new Group(
                ellipse(50, 88, 24, 6, "#1565C0"),
                rect(26, 28, 48, 60, 0, "#1E88E5"),
                rect(26, 45, 48, 26, 0, "#FFFFFF"),
                text(36, 57, "MILK", 10, "#1565C0"), text(32, 67, "POWDER", 8, "#1E88E5"),
                ellipse(50, 28, 24, 6, "#90CAF9"));
    }

    // ---------------- Household ----------------

    public static Group sprayBottle() {
        return new Group(
                rect(28, 40, 44, 54, 14, "#7986CB"), rect(40, 28, 20, 14, 0, "#3949AB"),
                poly("#3949AB", 34, 14, 72, 14, 72, 28, 34, 28), rect(72, 16, 10, 6, 0, "#3949AB"),
                rect(35, 54, 30, 26, 8, "#FFFFFF", 0.9), dot(44, 64, 4, "#90CAF9"), dot(55, 70, 3, "#90CAF9"),
                ring(88, 30, 5), ring(92, 46, 3.5), ring(84, 10, 3));
    }

    public static Group laundryDetergent() {
        Circle swirl = circle(46, 56, 8, "#FFFFFF");
        swirl.setStroke(Color.web("#1E88E5"));
        swirl.setStrokeWidth(3);
        return new Group(
                poly("#FB8C00", 24, 26, 36, 18, 80, 18, 68, 26),
                poly("#E65100", 68, 26, 80, 18, 80, 82, 68, 90),
                rect(24, 26, 44, 64, 3, "#EF6C00"),
                circle(46, 56, 14, "#FFFFFF"), swirl,
                ring(86, 12, 4), ring(92, 28, 3));
    }

    public static Group dishwashLiquid() {
        Rectangle cap = rect(42, 12, 16, 14, 4, "#FFFFFF");
        cap.setStroke(Color.web("#B0BEC5"));
        return new Group(
                poly("#43A047", 40, 34, 60, 34, 57, 24, 43, 24), rect(34, 32, 32, 58, 14, "#43A047"), cap,
                circle(50, 62, 11, "#FFEB3B"), circle(50, 62, 7, "#FFF59D"),
                line(50, 55, 50, 69, "#FBC02D", 1.2), line(43, 62, 57, 62, "#FBC02D", 1.2),
                ring(78, 30, 5), ring(84, 46, 3.5), ring(22, 24, 3.5));
    }

    public static Group toiletTissue() {
        return new Group(tissueRoll(52), tissueRoll(16));
    }

    private static Group tissueRoll(double x) {
        Ellipse bottom = ellipse(x + 16, 86, 16, 5, "#FFFFFF");
        Rectangle body = rect(x, 36, 32, 50, 0, "#FFFFFF");
        Ellipse top = ellipse(x + 16, 36, 16, 5, "#F5F5F5");
        for (Shape s : new Shape[] {bottom, body, top}) s.setStroke(Color.web("#B0BEC5"));
        return new Group(bottom, body, top, ellipse(x + 16, 36, 4.5, 1.8, "#90A4AE"));
    }

    public static Group floorCleaner() {
        Rectangle handle = rect(52, 20, 24, 28, 12, "#FFFFFF", 0);
        handle.setStroke(Color.web("#26A69A"));
        handle.setStrokeWidth(7);
        return new Group(handle, rect(26, 34, 48, 56, 14, "#26A69A"),
                rect(30, 24, 16, 12, 3, "#00897B"), rect(28, 16, 20, 9, 3, "#00695C"),
                rect(32, 52, 30, 26, 6, "#FFFFFF", 0.9), poly("#4DD0E1", 42, 66, 47, 56, 52, 66), circle(47, 67, 5, "#4DD0E1"));
    }

    public static Group soap() {
        return new Group(
                rect(32, 36, 52, 24, 14, "#CE93D8"),
                rect(16, 54, 52, 26, 14, "#F48FB1"),
                rotated(ellipse(32, 62, 8, 2.5, "#FFFFFF", 0.6), -5),
                ring(82, 26, 6), ring(72, 14, 4), ring(90, 42, 3.5));
    }

    public static Group garbageBags() {
        return new Group(
                rotated(ellipse(40, 33, 9, 5, "#455A64"), -30), rotated(ellipse(60, 33, 9, 5, "#455A64"), 30),
                poly("#37474F", 42, 40, 58, 40, 56, 50, 44, 50),
                ellipse(50, 66, 29, 26, "#37474F"),
                dot(50, 40, 4, "#263238"),
                curve(34, 58, 38, 74, 50, 84, "#607D8B", 2));
    }

    /** Fallback for products without a specific drawing. */
    public static Group groceryBag() {
        return new Group(
                leaf(38, 24, 6, 16, -20), leaf(54, 20, 6, 17, 12), leaf(66, 28, 5, 13, 35),
                poly("#C8A165", 24, 38, 76, 38, 72, 92, 28, 92),
                rect(24, 34, 52, 8, 0, "#B08A52"),
                circle(50, 66, 9, "#FFFFFF", 0.35), leaf(50, 66, 3, 6, 30));
    }

    // ---------------- drawing helpers ----------------

    private static Ellipse leaf(double x, double y, double rx, double ry, double rotate) {
        return rotated(ellipse(x, y, rx, ry, "#43A047"), rotate);
    }

    private static <T extends Shape> T rotated(T shape, double degrees) {
        shape.setRotate(degrees);
        return shape;
    }

    private static Polygon poly(String color, double... points) {
        Polygon p = new Polygon(points);
        p.setFill(Color.web(color));
        return p;
    }

    private static Rectangle rect(double x, double y, double w, double h, double arc, String color) {
        return rect(x, y, w, h, arc, color, 1);
    }

    private static Rectangle rect(double x, double y, double w, double h, double arc, String color, double opacity) {
        Rectangle r = new Rectangle(x, y, w, h);
        r.setArcWidth(arc);
        r.setArcHeight(arc);
        r.setFill(Color.web(color, opacity));
        return r;
    }

    private static Ellipse ellipse(double x, double y, double rx, double ry, String color) {
        return ellipse(x, y, rx, ry, color, 1);
    }

    private static Ellipse ellipse(double x, double y, double rx, double ry, String color, double opacity) {
        Ellipse e = new Ellipse(x, y, rx, ry);
        e.setFill(Color.web(color, opacity));
        return e;
    }

    private static Circle circle(double x, double y, double r, String color) { return circle(x, y, r, color, 1); }

    private static Circle circle(double x, double y, double r, String color, double opacity) {
        Circle c = new Circle(x, y, r);
        c.setFill(Color.web(color, opacity));
        return c;
    }

    private static Circle dot(double x, double y, double r, String color) { return circle(x, y, r, color); }

    /** A soap bubble: light-blue outline, visible on both white cards and the green login panel. */
    private static Circle ring(double x, double y, double r) {
        Circle c = new Circle(x, y, r);
        c.setFill(Color.web("#E1F5FE", 0.35));
        c.setStroke(Color.web("#81D4FA"));
        c.setStrokeWidth(1.5);
        return c;
    }

    private static Line line(double x1, double y1, double x2, double y2, String color, double width) {
        Line line = new Line(x1, y1, x2, y2);
        line.setStroke(Color.web(color));
        line.setStrokeWidth(width);
        line.setStrokeLineCap(StrokeLineCap.ROUND);
        return line;
    }

    /** A thick quadratic curve, e.g. a bean pod or a stripe on an onion. */
    private static Path curve(double x1, double y1, double cx, double cy, double x2, double y2, String color, double width) {
        Path p = new Path(new MoveTo(x1, y1), new QuadCurveTo(cx, cy, x2, y2));
        p.setStroke(Color.web(color));
        p.setStrokeWidth(width);
        p.setStrokeLineCap(StrokeLineCap.ROUND);
        p.setFill(null);
        return p;
    }

    private static Text text(double x, double y, String value, double size, String color) {
        Text t = new Text(x, y, value);
        t.setFont(Font.font("Segoe UI", FontWeight.BOLD, size));
        t.setFill(Color.web(color));
        return t;
    }
}
