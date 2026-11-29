package com.freshmart.service;

import com.freshmart.exception.ValidationException;
import com.freshmart.model.Administrator;
import com.freshmart.model.Customer;
import com.freshmart.model.User;
import com.freshmart.repository.Database;

import java.util.Optional;

/** Checks login credentials for both roles. */
public class AuthService {
    // Same message for "unknown user" and "wrong password" so the form does not reveal which accounts exist.
    private static final String FAILED = "Incorrect login details. Please check and try again.";

    private final Database db;

    public AuthService(Database db) { this.db = db; }

    public Customer loginCustomer(String email, String password) {
        Optional<Customer> customer = Optional.ofNullable(email)
                .map(e -> db.data().customerNicByEmail().get(e.trim().toLowerCase()))
                .flatMap(nic -> db.data().customers().findById(nic));
        return verify(customer, password);
    }

    public Administrator loginAdministrator(String username, String password) {
        Optional<Administrator> admin = Optional.ofNullable(username)
                .flatMap(u -> db.data().administrators().findById(u.trim().toLowerCase()));
        return verify(admin, password);
    }

    private static <T extends User> T verify(Optional<T> user, String password) {
        if (user.isEmpty() || !user.get().checkPassword(password)) throw new ValidationException(FAILED);
        return user.get();
    }
}
