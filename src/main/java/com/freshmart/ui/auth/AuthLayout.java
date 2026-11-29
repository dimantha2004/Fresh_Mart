package com.freshmart.ui.auth;

import com.freshmart.ui.ProduceArt;
import com.freshmart.ui.Ui;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.RotateTransition;
import javafx.animation.Transition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/**
 * The sign-in / create-account screen: a green brand panel with floating grocery illustrations on
 * the left, and a form area on the right. Switching between the login and registration forms only
 * replaces the right-hand side, so the user stays on the same screen.
 */
public class AuthLayout extends HBox {
    private final StackPane formHolder = new StackPane();
    private final List<Animation> animations = new ArrayList<>();

    public AuthLayout() {
        StackPane brand = brandPanel();
        HBox.setHgrow(brand, Priority.ALWAYS);

        formHolder.getStyleClass().add("auth-form-holder");
        ScrollPane scroll = new ScrollPane(formHolder);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setPrefWidth(560);
        scroll.setMinWidth(480);
        getChildren().addAll(brand, scroll);

        // The floating animations run forever; stop them once this screen is replaced (e.g. after login).
        sceneProperty().addListener((obs, old, scene) -> {
            if (scene == null) animations.forEach(Animation::stop);
        });
    }

    /** Replaces the right-hand form with a short fade and slide. */
    public void showForm(Parent form) {
        if (form instanceof Region region) region.setMinHeight(Region.USE_PREF_SIZE); // scroll instead of squashing
        formHolder.getChildren().setAll(form);
        FadeTransition fade = new FadeTransition(Duration.millis(220), form);
        fade.setFromValue(0);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(220), form);
        slide.setFromX(24);
        slide.setToX(0);
        new ParallelTransition(fade, slide).play();
    }

    private StackPane brandPanel() {
        Label title = Ui.label("FreshMart", "login-brand-title");
        Label text = Ui.label("Fresh vegetables, fruits, dairy and household essentials delivered to your door.", "login-brand-text");
        text.setMaxWidth(420);
        Label offer = Ui.label("Next-day delivery in three time slots  •  Category discounts on orders over LKR 10,000",
                "login-feature");
        offer.setWrapText(true);
        offer.setMaxWidth(420);
        VBox copy = new VBox(16, title, text, offer);
        copy.setAlignment(Pos.CENTER_LEFT);
        copy.setPadding(new Insets(48));

        StackPane panel = new StackPane(floatingArt(), copy);
        panel.getStyleClass().add("login-brand-panel");
        panel.setMinWidth(0);
        return panel;
    }

    /**
     * Illustrations spread around the edges of the panel (clear of the text in the middle), each
     * bobbing and swaying on its own timing. Positions are fractions of the panel size, so they
     * follow the window when it is resized.
     */
    private Pane floatingArt() {
        Pane layer = new Pane();
        layer.setMouseTransparent(true);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(layer.widthProperty());
        clip.heightProperty().bind(layer.heightProperty());
        layer.setClip(clip);

        // Soft background circles for depth.
        layer.getChildren().addAll(glow(layer, 0.92, 0.08, 150), glow(layer, 0.05, 0.95, 180), glow(layer, 0.55, 0.55, 110));

        // drawing, x fraction, y fraction, size
        Object[][] items = {
                {ProduceArt.carrot(), 0.10, 0.12, 84}, {ProduceArt.apple(), 0.33, 0.08, 66},
                {ProduceArt.milk(), 0.56, 0.13, 82}, {ProduceArt.banana(), 0.80, 0.10, 76},
                {ProduceArt.tomato(), 0.90, 0.33, 62}, {ProduceArt.cheese(), 0.88, 0.58, 70},
                {ProduceArt.pineapple(), 0.84, 0.84, 84}, {ProduceArt.sprayBottle(), 0.62, 0.88, 74},
                {ProduceArt.orange(), 0.40, 0.91, 60}, {ProduceArt.broccoli(), 0.18, 0.87, 80},
                {ProduceArt.yoghurt(), 0.04, 0.66, 58}, {ProduceArt.mango(), 0.72, 0.36, 50},
        };
        for (int i = 0; i < items.length; i++) {
            Object[] it = items[i];
            layer.getChildren().add(floating(layer, (Group) it[0], (double) it[1], (double) it[2], (int) it[3], i));
        }
        return layer;
    }

    private Pane floating(Pane layer, Group drawing, double fx, double fy, double size, int index) {
        Pane item = ProduceArt.sized(drawing, size);
        item.layoutXProperty().bind(layer.widthProperty().multiply(fx).subtract(size / 2));
        item.layoutYProperty().bind(layer.heightProperty().multiply(fy).subtract(size / 2));
        item.setEffect(new DropShadow(14, 0, 6, Color.rgb(0, 0, 0, 0.25)));

        // Different durations per item so they never move in step.
        double seconds = 2.6 + (index % 5) * 0.45;
        TranslateTransition bob = new TranslateTransition(Duration.seconds(seconds), item);
        bob.setFromY(-12);
        bob.setToY(12);
        bob.setFromX(index % 2 == 0 ? -5 : 5);
        bob.setToX(index % 2 == 0 ? 5 : -5);
        RotateTransition sway = new RotateTransition(Duration.seconds(seconds * 1.4), item);
        sway.setFromAngle(index % 2 == 0 ? -8 : 8);
        sway.setToAngle(index % 2 == 0 ? 8 : -8);
        for (Transition a : new Transition[] {bob, sway}) {
            a.setInterpolator(Interpolator.EASE_BOTH);
            a.setAutoReverse(true);
            a.setCycleCount(Animation.INDEFINITE);
            a.play();
            a.jumpTo(Duration.seconds(seconds * ((index * 0.37) % 1))); // start each one at a different phase
            animations.add(a);
        }
        return item;
    }

    private static Circle glow(Pane layer, double fx, double fy, double radius) {
        Circle c = new Circle(radius, Color.rgb(255, 255, 255, 0.06));
        c.centerXProperty().bind(layer.widthProperty().multiply(fx));
        c.centerYProperty().bind(layer.heightProperty().multiply(fy));
        return c;
    }
}
