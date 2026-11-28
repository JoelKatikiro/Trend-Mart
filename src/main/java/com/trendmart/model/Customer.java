package com.trendmart.model;

/** A shopper. Can browse and place orders, but cannot change the catalogue. */
public class Customer extends User {

    public Customer(int id, String fullName, String email, String address) {
        super(id, fullName, email, address, Role.CUSTOMER);
    }

    @Override
    public boolean canManageCatalog() {
        return false;
    }

    @Override
    public String displayLabel() {
        return getFullName() + " (Customer)";
    }
}
