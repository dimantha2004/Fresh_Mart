package com.freshmart.ui;

import com.freshmart.ui.customer.NotificationsView;
import com.freshmart.FreshMartApp;
import com.freshmart.Services;
import com.freshmart.model.Administrator;
import com.freshmart.model.Customer;
import com.freshmart.model.ShoppingCart;
import com.freshmart.ui.admin.AdminDashboardView;
import com.freshmart.ui.admin.CustomersView;
import com.freshmart.ui.admin.InventoryView;
import com.freshmart.ui.admin.OrderManagementView;
import com.freshmart.ui.admin.ProductManagementView;
import com.freshmart.ui.customer.CartView;
import com.freshmart.ui.customer.CustomerHomeView;
import com.freshmart.ui.customer.OrderHistoryView;
import com.freshmart.ui.customer.ProfileView;
import com.freshmart.ui.customer.ShopView;
import javafx.scene.Parent;

/** Assembles the navigation for each role. Indexes match the order the screens are added. */
public final class Portals {
    // Administrator screens
    public static final int ADMIN_DASHBOARD = 0, ADMIN_PRODUCTS = 1, ADMIN_INVENTORY = 2, ADMIN_CUSTOMERS = 3, ADMIN_ORDERS = 4;
    // Customer screens
    public static final int HOME = 0, SHOP = 1, CART = 2, MY_ORDERS = 3, PROFILE = 4, NOTIFICATIONS = 5;

    private Portals() { }

    public static Parent administrator(FreshMartApp app, Administrator admin) {
        Services s = app.services();
        Shell shell = new Shell(admin.getFullName(), "Administrator", app::showLogin);
        shell.addScreen("Dashboard", () -> new AdminDashboardView(s, shell));
        shell.addScreen("Products", () -> new ProductManagementView(s));
        shell.addScreen("Inventory", () -> new InventoryView(s));
        shell.addScreen("Customers", () -> new CustomersView(s));
        shell.addScreen("Orders", () -> new OrderManagementView(s));
        shell.show(ADMIN_DASHBOARD);
        return shell;
    }

    public static Parent customer(FreshMartApp app, Customer customer) {
        Services s = app.services();
        Shell shell = new Shell(customer.getFullName(), "Customer  |  " + customer.getEmail(), app::showLogin);
        CustomerSession session = new CustomerSession(customer, new ShoppingCart(), shell);
        shell.addScreen("Home", () -> new CustomerHomeView(s, session));
        shell.addScreen("Shop Products", () -> new ShopView(s, session, null));
        shell.addScreen("Cart & Checkout", () -> new CartView(s, session));
        shell.addScreen("My Orders", () -> new OrderHistoryView(s, session));
        shell.addScreen("My Profile", () -> new ProfileView(s, session));
        shell.addScreen("Notifications", () -> new NotificationsView(s, session));
        shell.show(HOME);
        return shell;
    }
}
