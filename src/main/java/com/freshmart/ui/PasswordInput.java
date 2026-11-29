package com.freshmart.ui;

import javafx.beans.property.StringProperty;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.Line;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.QuadCurveTo;
import javafx.scene.shape.StrokeLineCap;

/**
 * A password field with an eye button that shows or hides the typed password.
 * A masked PasswordField and a plain TextField share the same text, and the button swaps which
 * one is visible. Usable from FXML: {@code <PasswordInput fx:id="passwordField" promptText="..."/>}.
 */
public class PasswordInput extends StackPane {
    private final PasswordField hidden = new PasswordField();
    private final TextField shown = new TextField();
    private final Button toggle = new Button();

    public PasswordInput() {
        getStyleClass().add("password-input");
        shown.textProperty().bindBidirectional(hidden.textProperty());
        shown.setVisible(false);
        shown.setManaged(false);

        toggle.getStyleClass().add("eye-button");
        toggle.setFocusTraversable(false); // Tab goes straight to the next field
        toggle.setOnAction(e -> setRevealed(!shown.isVisible()));
        StackPane.setAlignment(toggle, Pos.CENTER_RIGHT);

        getChildren().addAll(hidden, shown, toggle);
        setRevealed(false);
    }

    private void setRevealed(boolean reveal) {
        TextField from = reveal ? hidden : shown;
        TextField to = reveal ? shown : hidden;
        int caret = from.getCaretPosition();
        boolean hadFocus = from.isFocused();
        to.setVisible(true);
        to.setManaged(true);
        from.setVisible(false);
        from.setManaged(false);
        if (hadFocus) to.requestFocus();
        to.positionCaret(caret);
        toggle.setGraphic(eyeIcon(!reveal));
        toggle.setTooltip(new Tooltip(reveal ? "Hide password" : "Show password"));
    }

    public String getText() { return hidden.getText(); }

    public void setText(String text) { hidden.setText(text); }

    public void clear() { hidden.clear(); }

    public StringProperty textProperty() { return hidden.textProperty(); }

    public boolean isRevealed() { return shown.isVisible(); }

    public String getPromptText() { return hidden.getPromptText(); }

    public void setPromptText(String prompt) {
        hidden.setPromptText(prompt);
        shown.setPromptText(prompt);
    }

    /** An outline eye; crossed out when the password is currently visible (click to hide). */
    private static Group eyeIcon(boolean open) {
        Path outline = new Path(new MoveTo(1, 8), new QuadCurveTo(9, -2, 17, 8), new QuadCurveTo(9, 18, 1, 8), new ClosePath());
        outline.setFill(null);
        outline.setStroke(Color.web("#66736b"));
        outline.setStrokeWidth(1.6);
        Circle pupil = new Circle(9, 8, 2.6, Color.web("#66736b"));
        Group icon = new Group(outline, pupil);
        if (!open) {
            Line slash = new Line(2, 15, 16, 1);
            slash.setStroke(Color.web("#66736b"));
            slash.setStrokeWidth(1.8);
            slash.setStrokeLineCap(StrokeLineCap.ROUND);
            icon.getChildren().add(slash);
        }
        return icon;
    }
}
