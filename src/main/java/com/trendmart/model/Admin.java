package com.trendmart.model;

/** A store administrator. Manages products and inventory. */
public class Admin extends User {

    public Admin(int id, String fullName, String email, String address) {
        super(id, fullName, email, address, Role.ADMIN);
    }

    @Override
    public boolean canManageCatalog() {
        return true;
    }

    @Override
    public String displayLabel() {
        return getFullName() + " (Admin)";
    }
}
