package com.freshmart.model;

import com.freshmart.util.Validator;

public class Customer extends User {
    private static final long serialVersionUID = 1L;

    private final String nic;
    private String contactNumber;
    private String deliveryAddress;
    private String email;

    public Customer(String nic, String fullName, String contactNumber, String deliveryAddress,
                    String email, String plainPassword) {
        super(fullName, plainPassword);
        this.nic = Validator.nic(nic);
        setContactNumber(contactNumber);
        setDeliveryAddress(deliveryAddress);
        setEmail(email);
    }

    private Customer(String nic, String fullName, String contactNumber, String deliveryAddress,
                     String email, String storedHash, boolean restoring) {
        super(fullName, storedHash, restoring);
        this.nic = Validator.nic(nic);
        setContactNumber(contactNumber);
        setDeliveryAddress(deliveryAddress);
        setEmail(email);
    }

    public static Customer restore(String nic, String fullName, String contactNumber, String deliveryAddress,
                                   String email, String storedHash) {
        return new Customer(nic, fullName, contactNumber, deliveryAddress, email, storedHash, true);
    }

    @Override
    public String getId() { return nic; }

    @Override
    public String getLoginId() { return email; }

    @Override
    public Role getRole() { return Role.CUSTOMER; }

    public String getNic() { return nic; }
    public String getContactNumber() { return contactNumber; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public String getEmail() { return email; }

    public void setContactNumber(String contactNumber) { this.contactNumber = Validator.phone(contactNumber); }

    public void setDeliveryAddress(String deliveryAddress) {
        this.deliveryAddress = Validator.requireText(deliveryAddress, "Delivery address");
    }

    public void setEmail(String email) { this.email = Validator.email(email); }
}
