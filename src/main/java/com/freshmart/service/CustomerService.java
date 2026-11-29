package com.freshmart.service;

import com.freshmart.exception.ValidationException;
import com.freshmart.model.Customer;
import com.freshmart.repository.Database;
import com.freshmart.util.Validator;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Customer registration and account maintenance, including NIC and email uniqueness. */
public class CustomerService {
    private final Database db;

    public CustomerService(Database db) { this.db = db; }

    public Customer register(String nic, String fullName, String contactNumber, String deliveryAddress,
                             String email, String password) {
        // The constructor validates every field format; uniqueness needs the other customers, so it is checked here.
        Customer customer = new Customer(nic, fullName, contactNumber, deliveryAddress, email, password);
        if (db.data().customers().exists(customer.getNic())) {
            throw new ValidationException("A customer with NIC " + customer.getNic() + " is already registered.");
        }
        ensureEmailAvailable(customer.getEmail(), null);

        db.data().customers().save(customer);
        db.data().customerNicByEmail().put(customer.getEmail(), customer.getNic());
        db.commit();
        return customer;
    }

    /** Updates the editable details. Everything is validated before anything changes, so no partial updates. */
    public void updateProfile(Customer customer, String fullName, String contactNumber, String deliveryAddress, String email) {
        String name = Validator.fullName(fullName);
        String phone = Validator.phone(contactNumber);
        String address = Validator.requireText(deliveryAddress, "Delivery address");
        String newEmail = Validator.email(email);
        ensureEmailAvailable(newEmail, customer.getNic());

        Map<String, String> emailIndex = db.data().customerNicByEmail();
        Customer saved = stored(customer);
        emailIndex.remove(saved.getEmail());
        for (Customer target : List.of(saved, customer)) {
            target.setFullName(name);
            target.setContactNumber(phone);
            target.setDeliveryAddress(address);
            target.setEmail(newEmail);
        }
        emailIndex.put(newEmail, customer.getNic());
        db.commit();
    }

    public void changePassword(Customer customer, String currentPassword, String newPassword) {
        Customer saved = stored(customer);
        if (!saved.checkPassword(currentPassword)) throw new ValidationException("Current password is incorrect.");
        saved.changePassword(newPassword);
        if (saved != customer) customer.changePassword(newPassword);
        db.commit();
    }

    public List<Customer> findAll() { return db.data().customers().findAll(); }

    public int count() { return db.data().customers().count(); }

    /**
     * The repository's object for this customer. It differs from the logged-in one after a failed
     * save, because the data is then reloaded.
     */
    private Customer stored(Customer customer) {
        return db.data().customers().findById(customer.getNic()).orElseThrow();
    }

    /** O(1) uniqueness check through the email -> NIC HashMap index. */
    private void ensureEmailAvailable(String email, String ownerNic) {
        String existingNic = db.data().customerNicByEmail().get(email);
        if (existingNic != null && !Objects.equals(existingNic, ownerNic)) {
            throw new ValidationException("The email " + email + " is already registered.");
        }
    }
}
