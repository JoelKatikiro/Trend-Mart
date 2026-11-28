package com.trendmart.model;

/**
 * A person who can sign in to Trend Mart.
 *
 * <p>This is an abstract base class: {@link Customer} and {@link Admin} extend it and
 * override the abstract methods, so code that only holds a {@code User} behaves
 * differently depending on the real type (polymorphism). Password hashes are never stored
 * here, so a {@code User} can be serialised to JSON safely.
 */
public abstract class User {
    private final int id;
    private final String fullName;
    private final String email;
    private final String address;
    private final Role role;

    protected User(int id, String fullName, String email, String address, Role role) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.address = address;
        this.role = role;
    }

    /** May this user create, edit or delete products and see low-stock reports? */
    public abstract boolean canManageCatalog();

    /** Short text for the page header, for example "Asha (Customer)". */
    public abstract String displayLabel();

    /** Factory that picks the right subclass for a role read from the database. */
    public static User create(Role role, int id, String fullName, String email, String address) {
        return switch (role) {
            case ADMIN -> new Admin(id, fullName, email, address);
            case CUSTOMER -> new Customer(id, fullName, email, address);
        };
    }

    public int getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getAddress() {
        return address;
    }

    public Role getRole() {
        return role;
    }
}
