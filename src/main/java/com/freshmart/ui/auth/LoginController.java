package com.freshmart.ui.auth;

import com.freshmart.FreshMartApp;
import com.freshmart.exception.ValidationException;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import com.freshmart.ui.PasswordInput;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;

/** Login screen: one form, with a toggle choosing whether a customer or an administrator signs in. */
public class LoginController {
    @FXML private ToggleGroup roleGroup;
    @FXML private ToggleButton customerRole;
    @FXML private ToggleButton adminRole;
    @FXML private Label identifierLabel;
    @FXML private TextField identifierField;
    @FXML private PasswordInput passwordField;
    @FXML private Label errorLabel;
    @FXML private HBox registerBox;

    private FreshMartApp app;

    public void init(FreshMartApp app) {
        this.app = app;
        // Keep one role always selected, and adapt the form to it.
        roleGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null) old.setSelected(true);
            else updateForRole();
        });
        updateForRole();
    }

    private boolean isAdmin() { return adminRole.isSelected(); }

    private void updateForRole() {
        identifierLabel.setText(isAdmin() ? "USERNAME" : "EMAIL ADDRESS");
        identifierField.setPromptText(isAdmin() ? "admin" : "you@example.com");
        registerBox.setVisible(!isAdmin());
        registerBox.setManaged(!isAdmin());
        showError(null);
    }

    @FXML
    private void onLogin() {
        String id = identifierField.getText();
        String password = passwordField.getText();
        try {
            if (isAdmin()) app.showAdministratorPortal(app.services().auth().loginAdministrator(id, password));
            else app.showCustomerPortal(app.services().auth().loginCustomer(id, password));
        } catch (ValidationException e) {
            showError(e.getMessage());
            passwordField.clear();
        }
    }

    @FXML
    private void onRegister() { app.showRegistration(); }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(message != null);
        errorLabel.setManaged(message != null);
    }
}
