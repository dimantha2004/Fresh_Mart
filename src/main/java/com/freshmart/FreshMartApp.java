package com.freshmart;

import javafx.application.Platform;
import com.freshmart.repository.StorageException;
import com.freshmart.repository.DatabaseConfig;
import com.freshmart.repository.MySqlStorage;
import com.freshmart.model.Administrator;
import com.freshmart.model.Customer;
import com.freshmart.repository.Database;
import com.freshmart.ui.Portals;
import com.freshmart.ui.Ui;
import com.freshmart.ui.auth.AuthLayout;
import com.freshmart.ui.auth.LoginController;
import com.freshmart.ui.auth.RegisterController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Clock;

/** JavaFX entry point: connects to MySQL and switches between screens. */
public class FreshMartApp extends Application {
    /** Folder for product pictures. Their paths are saved in the database. */
    public static final Path IMAGE_FOLDER = Path.of(System.getProperty("freshmart.images", "product-images"));

    private Stage stage;
    private Services services;

    @Override
    public void start(Stage stage) {
        try {
            Database db = new Database(new MySqlStorage(DatabaseConfig.load()));
            services = Services.create(db, Clock.systemDefaultZone(), IMAGE_FOLDER);
        } catch (StorageException e) {
            Ui.error("Database unavailable", e.getMessage()
                    + "\n\nCheck that MySQL is running and that db.properties has the right user and password.");
            Platform.exit();
            return;
        }

        this.stage = stage;
        stage.setTitle("FreshMart Grocery Delivery System");
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        showLogin();
        stage.show();
    }

    public Services services() { return services; }

    public Stage stage() { return stage; }

    public void showLogin() {
        FXMLLoader loader = loader("/fxml/login.fxml");
        Parent form = load(loader);
        loader.<LoginController>getController().init(this);
        showAuthForm(form);
    }

    public void showRegistration() {
        FXMLLoader loader = loader("/fxml/register.fxml");
        Parent form = load(loader);
        loader.<RegisterController>getController().init(this);
        showAuthForm(form);
    }

    /** Login and registration share one screen: only the form on the right is swapped. */
    private void showAuthForm(Parent form) {
        if (stage.getScene() == null || !(stage.getScene().getRoot() instanceof AuthLayout)) setRoot(new AuthLayout());
        ((AuthLayout) stage.getScene().getRoot()).showForm(form);
    }

    public void showAdministratorPortal(Administrator admin) { setRoot(Portals.administrator(this, admin)); }

    public void showCustomerPortal(Customer customer) { setRoot(Portals.customer(this, customer)); }

    private void setRoot(Parent root) {
        if (stage.getScene() == null) {
            Scene scene = new Scene(root, 1280, 800);
            scene.getStylesheets().add(Ui.STYLESHEET);
            stage.setScene(scene);
        } else {
            stage.getScene().setRoot(root);
        }
    }

    private static FXMLLoader loader(String resource) {
        return new FXMLLoader(FreshMartApp.class.getResource(resource));
    }

    private static Parent load(FXMLLoader loader) {
        try {
            return loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load screen " + loader.getLocation(), e);
        }
    }

    public static void main(String[] args) { launch(args); }
}
