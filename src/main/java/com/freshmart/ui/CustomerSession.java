package com.freshmart.ui;

import com.freshmart.model.Customer;
import com.freshmart.model.ShoppingCart;

public record CustomerSession(Customer customer, ShoppingCart cart, Shell shell) {

    public void refreshCartLabel() {
        int count = cart.getItemCount();
        shell.setLabel(Portals.CART, count == 0 ? "Cart & Checkout" : "Cart & Checkout  (" + count + ")");
    }

    public void go(int screen) { shell.show(screen); }
}
