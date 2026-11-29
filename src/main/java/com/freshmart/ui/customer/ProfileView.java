package com.freshmart.ui.customer;

import com.freshmart.Services;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Customer;
import com.freshmart.ui.CustomerSession;
import com.freshmart.ui.Ui;
import javafx.scene.control.Button;
import com.freshmart.ui.PasswordInput;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Lets a customer maintain their account details and change their password. */
public class ProfileView extends VBox {

    public ProfileView(Services s, CustomerSession session) {
        super(16);
        setMinHeight(Region.USE_PREF_SIZE);
        Customer c = session.customer();

        TextField nic = new TextField(c.getNic());
        nic.setDisable(true);
        TextField name = new TextField(c.getFullName());
        TextField phone = new TextField(c.getContactNumber());
        TextField email = new TextField(c.getEmail());
        TextArea address = new TextArea(c.getDeliveryAddress());
        address.setPrefRowCount(3);
        address.setWrapText(true);

        GridPane details = Ui.form();
        Ui.addField(details, 0, "NIC (cannot be changed)", nic);
        Ui.addField(details, 1, "Full name", name);
        Ui.addField(details, 2, "Contact number", phone);
        Ui.addField(details, 3, "Email address", email);
        Ui.addField(details, 4, "Delivery address", address);
        Button save = new Button("Save changes");
        save.getStyleClass().add("primary");
        save.setOnAction(e -> {
            if (Ui.attempt(() -> s.customers().updateProfile(c, name.getText(), phone.getText(), address.getText(), email.getText()))) {
                session.shell().setUser(c.getFullName(), "Customer  |  " + c.getEmail());
                Ui.info("Profile updated", "Your details have been saved. New orders will use this delivery address.");
            }
        });
        VBox detailsCard = Ui.card(Ui.label("Personal details", "section-title"), details, Ui.row(0, Ui.spacer(), save));

        PasswordInput current = new PasswordInput();
        PasswordInput fresh = new PasswordInput();
        PasswordInput confirm = new PasswordInput();
        GridPane passwordForm = Ui.form();
        Ui.addField(passwordForm, 0, "Current password", current);
        Ui.addField(passwordForm, 1, "New password", fresh);
        Ui.addField(passwordForm, 2, "Confirm new password", confirm);
        Button change = new Button("Change password");
        change.getStyleClass().add("primary");
        change.setOnAction(e -> {
            boolean ok = Ui.attempt(() -> {
                if (!fresh.getText().equals(confirm.getText())) throw new ValidationException("The new passwords do not match.");
                s.customers().changePassword(c, current.getText(), fresh.getText());
            });
            if (ok) {
                current.clear(); fresh.clear(); confirm.clear();
                Ui.info("Password changed", "Use your new password next time you sign in.");
            }
        });
        VBox passwordCard = Ui.card(Ui.label("Change password", "section-title"), passwordForm,
                Ui.label("At least 8 characters, including a letter and a digit.", "muted", "small"), Ui.row(0, Ui.spacer(), change));

        HBox.setHgrow(detailsCard, Priority.ALWAYS);
        HBox.setHgrow(passwordCard, Priority.ALWAYS);
        detailsCard.setPrefWidth(520);
        passwordCard.setPrefWidth(400);
        HBox cards = new HBox(18, detailsCard, passwordCard);
        cards.setFillHeight(false);

        getChildren().addAll(Ui.header("My Profile", "Keep your contact and delivery details up to date."), cards);
    }
}
