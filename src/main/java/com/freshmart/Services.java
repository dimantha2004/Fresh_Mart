package com.freshmart;

import java.nio.file.Path;
import com.freshmart.pricing.PricingCatalogue;
import com.freshmart.notification.OrderStatusPublisher;
import com.freshmart.notification.CustomerNotifier;
import com.freshmart.repository.Database;
import com.freshmart.repository.ProductImageStore;
import com.freshmart.service.AuthService;
import com.freshmart.service.CustomerService;
import com.freshmart.service.OrderService;
import com.freshmart.service.ProductService;

import java.time.Clock;

/** The application's services, created once and handed to every screen. */
public record Services(AuthService auth, CustomerService customers, ProductService products, OrderService orders,
                       ProductImageStore images, CustomerNotifier notifications) {

    public static Services create(Database db, Clock clock, Path imageFolder) {
        ProductImageStore images = new ProductImageStore(imageFolder);
        // Observer pattern: the notifier subscribes to every order status change.
        CustomerNotifier notifier = new CustomerNotifier(db, clock);
        OrderStatusPublisher publisher = new OrderStatusPublisher();
        publisher.subscribe(notifier);
        return new Services(new AuthService(db), new CustomerService(db), new ProductService(db, images),
                new OrderService(db, clock, PricingCatalogue.standard(), publisher), images, notifier);
    }
}
