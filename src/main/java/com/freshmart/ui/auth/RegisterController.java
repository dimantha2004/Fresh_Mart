package com.freshmart.ui.auth;

import com.freshmart.FreshMartApp;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Customer;
import com.freshmart.ui.Ui;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import com.freshmart.ui.PasswordInput;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.io.UncheckedIOException;

/** Customer registration. Field rules live in Validator/CustomerService; this class only collects input. */
public class RegisterController {
    @FXML private TextField nicField;
    @FXML private TextField nameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextArea addressField;
    @FXML private PasswordInput passwordField;
    @FXML private PasswordInput confirmField;
    @FXML private Label errorLabel;

    private FreshMartApp app;

    public void init(FreshMartApp app) { this.app = app; }

    @FXML
    private void onRegister() {
        errorLabel.setVisible(false); // an error from an earlier attempt must not stay behind the success message
        errorLabel.setManaged(false);
        try {
            if (!passwordField.getText().equals(confirmField.getText())) {
                throw new ValidationException("The two passwords do not match.");
            }
            Customer customer = app.services().customers().register(nicField.getText(), nameField.getText(),
                    phoneField.getText(), addressField.getText(), emailField.getText(), passwordField.getText());
            Ui.info("Account created", "Welcome to FreshMart, " + customer.getFullName() + "!");
            app.showCustomerPortal(customer);
        } catch (ValidationException | UncheckedIOException e) {
            errorLabel.setText(e.getMessage());
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
        }
    }

    @FXML
    private void onBack() { app.showLogin(); }
}
