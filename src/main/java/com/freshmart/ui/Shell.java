package com.freshmart.ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The layout shared by the administrator and customer portals: a sidebar with navigation on the
 * left and the selected screen on the right. Screens are rebuilt every time they are opened, so
 * they always show the latest data without manual refresh logic.
 */
public class Shell extends BorderPane {
    private final VBox nav = new VBox(4);
    private final ToggleGroup group = new ToggleGroup();
    private final List<ToggleButton> buttons = new ArrayList<>();
    private final List<Supplier<Node>> screens = new ArrayList<>();
    private final Label userName = Ui.label("", "user-name");
    private final Label userRole = Ui.label("", "user-role");

    public Shell(String name, String roleLabel, Runnable onLogout) {
        Circle mark = new Circle(7);
        mark.getStyleClass().add("brand-mark");
        HBox brand = Ui.row(8, mark, Ui.label("FreshMart", "brand"));
        VBox brandBox = new VBox(2, brand, Ui.label("Grocery Delivery System", "brand-sub"));
        brandBox.setPadding(new Insets(0, 6, 22, 6));

        Button logout = new Button("Log out");
        logout.getStyleClass().add("logout");
        logout.setMaxWidth(Double.MAX_VALUE);
        logout.setOnAction(e -> onLogout.run());
        setUser(name, roleLabel);
        userRole.setWrapText(true);
        VBox user = new VBox(2, userName, userRole);
        user.getStyleClass().add("user-box");

        VBox sidebar = new VBox(brandBox, nav, Ui.spacer(), user, new Region(), logout);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setSpacing(10);
        setLeft(sidebar);
    }

    public void addScreen(String label, Supplier<Node> screen) {
        ToggleButton button = new ToggleButton(label);
        button.getStyleClass().add("nav-button");
        button.setToggleGroup(group);
        button.setMaxWidth(Double.MAX_VALUE);
        int index = screens.size();
        button.setOnAction(e -> show(index));
        buttons.add(button);
        screens.add(screen);
        nav.getChildren().add(button);
    }

    public void show(int index) { show(index, screens.get(index).get()); }

    /** Shows a specific instance of a screen (e.g. the shop pre-filtered to one category). */
    public void show(int index, Node screen) {
        buttons.get(index).setSelected(true);
        // Wrap in a ScrollPane so small windows can still reach everything.
        ScrollPane scroll = new ScrollPane(screen);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        screen.getStyleClass().add("content");
        setCenter(scroll);
    }

    public void setLabel(int index, String label) { buttons.get(index).setText(label); }

    public void setUser(String name, String roleLabel) {
        userName.setText(name);
        userRole.setText(roleLabel);
    }
}
