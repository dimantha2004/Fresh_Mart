package com.freshmart.service;

import com.freshmart.TestFixture;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Customer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CustomerServiceTest {
    @TempDir Path dir;
    private TestFixture f;
    private CustomerService customers;

    @BeforeEach
    void setUp() {
        f = TestFixture.empty(dir);
        customers = f.services.customers();
    }

    @Test
    @DisplayName("TC-CUS-01 Valid registration stores the customer with a hashed password")
    void registerSuccess() {
        Customer c = f.registerNimal();
        assertEquals("200012345678", c.getNic());
        assertEquals(1, customers.count());
        assertTrue(c.checkPassword("Secret123"));
        assertFalse(c.checkPassword("secret123"));
    }

    @Test
    @DisplayName("TC-CUS-02 Registering a NIC that already exists is rejected")
    void duplicateNic() {
        f.registerNimal();
        assertThrows(ValidationException.class, () -> customers.register("200012345678", "Other Person", "0711111111",
                "Somewhere", "other@example.com", "Secret123"));
        assertEquals(1, customers.count());
    }

    @Test
    @DisplayName("TC-CUS-03 Registering an email that already exists is rejected (case-insensitive)")
    void duplicateEmail() {
        f.registerNimal();
        assertThrows(ValidationException.class, () -> customers.register("199912345V", "Other Person", "0711111111",
                "Somewhere", "NIMAL@Example.com", "Secret123"));
    }

    @ParameterizedTest(name = "TC-CUS-04 invalid input rejected: {0}")
    @DisplayName("TC-CUS-04 Invalid or missing registration fields are rejected")
    @CsvSource(delimiter = '|', nullValues = "NULL", value = {
            "invalid email      | 200012345678 | Nimal Perera | 0771234567 | Colombo | nimal.example.com | Secret123",
            "missing NIC        | NULL         | Nimal Perera | 0771234567 | Colombo | n@example.com     | Secret123",
            "invalid NIC        | 12345        | Nimal Perera | 0771234567 | Colombo | n@example.com     | Secret123",
            "missing name       | 200012345678 | ''           | 0771234567 | Colombo | n@example.com     | Secret123",
            "invalid phone      | 200012345678 | Nimal Perera | 12345      | Colombo | n@example.com     | Secret123",
            "missing address    | 200012345678 | Nimal Perera | 0771234567 | ''      | n@example.com     | Secret123",
            "weak password      | 200012345678 | Nimal Perera | 0771234567 | Colombo | n@example.com     | short",
            "no digit password  | 200012345678 | Nimal Perera | 0771234567 | Colombo | n@example.com     | password",
    })
    void invalidFields(String caseName, String nic, String name, String phone, String address, String email, String password) {
        assertThrows(ValidationException.class, () -> customers.register(nic, name, phone, address, email, password));
        assertEquals(0, customers.count());
    }

    @Test
    @DisplayName("TC-CUS-05 Old-format NIC (9 digits + V) and +94 phone numbers are accepted")
    void alternativeFormats() {
        Customer c = customers.register("199512345v", "Kavindi Silva", "+94719876543", "Kandy", "k@example.com", "Secret123");
        assertEquals("199512345V", c.getNic());
    }

    @Test
    @DisplayName("TC-AUTH-01 Customer logs in with email and password; wrong password or unknown email fails")
    void customerLogin() {
        f.registerNimal();
        assertEquals("200012345678", f.services.auth().loginCustomer("Nimal@Example.com", "Secret123").getNic());
        assertThrows(ValidationException.class, () -> f.services.auth().loginCustomer("nimal@example.com", "Wrong123"));
        assertThrows(ValidationException.class, () -> f.services.auth().loginCustomer("nobody@example.com", "Secret123"));
    }

    @Test
    @DisplayName("TC-CUS-06 Profile update changes details and the new email works for login")
    void updateProfile() {
        Customer c = f.registerNimal();
        customers.updateProfile(c, "Nimal Perera", "0770000000", "1 Lake Drive, Colombo 08", "nimal.p@example.com");
        assertEquals("1 Lake Drive, Colombo 08", c.getDeliveryAddress());
        assertNotNull(f.services.auth().loginCustomer("nimal.p@example.com", "Secret123"));
        assertThrows(ValidationException.class, () -> f.services.auth().loginCustomer("nimal@example.com", "Secret123"));
    }

    @Test
    @DisplayName("TC-CUS-07 Profile update to another customer's email is rejected and nothing changes")
    void updateProfileDuplicateEmail() {
        Customer c = f.registerNimal();
        customers.register("199512345V", "Kavindi Silva", "0719876543", "Kandy", "kavindi@example.com", "Secret123");
        assertThrows(ValidationException.class,
                () -> customers.updateProfile(c, "New Name", "0770000000", "New address", "kavindi@example.com"));
        assertEquals("Nimal Perera", c.getFullName());
        assertEquals("nimal@example.com", c.getEmail());
    }

    @Test
    @DisplayName("TC-CUS-08 Password change requires the correct current password")
    void changePassword() {
        Customer c = f.registerNimal();
        assertThrows(ValidationException.class, () -> customers.changePassword(c, "Wrong123", "NewSecret9"));
        customers.changePassword(c, "Secret123", "NewSecret9");
        assertTrue(c.checkPassword("NewSecret9"));
    }

    @Test
    @DisplayName("TC-CUS-09 An update made after a failed save is still saved")
    void updateAfterFailedSave() {
        Customer c = f.registerNimal();
        f.storage.failNextSave = true;
        assertThrows(java.io.UncheckedIOException.class,
                () -> customers.updateProfile(c, "Nimal Perera", "0770000000", "Galle", "nimal@example.com"));
        customers.updateProfile(c, "Nimal Perera", "0771111111", "Kandy", "nimal@example.com");
        assertEquals("Kandy", f.reopen().auth().loginCustomer("nimal@example.com", "Secret123").getDeliveryAddress());
        assertEquals("Kandy", c.getDeliveryAddress());
        f.storage.failNextSave = true;
        assertThrows(java.io.UncheckedIOException.class, () -> customers.changePassword(c, "Secret123", "Newpass123"));
        customers.changePassword(c, "Secret123", "Newpass123");
        assertNotNull(f.reopen().auth().loginCustomer("nimal@example.com", "Newpass123"));
    }
}
