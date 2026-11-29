package com.freshmart.ui;

import com.freshmart.model.Customer;
import com.freshmart.model.ShoppingCart;

/** What the customer screens share while a customer is logged in. */
public record CustomerSession(Customer customer, ShoppingCart cart, Shell shell) {

    /** Keeps the item count on the "Cart" navigation button up to date. */
    public void refreshCartLabel() {
        int count = cart.getItemCount();
        shell.setLabel(Portals.CART, count == 0 ? "Cart & Checkout" : "Cart & Checkout  (" + count + ")");
    }

    public void go(int screen) { shell.show(screen); }
}
