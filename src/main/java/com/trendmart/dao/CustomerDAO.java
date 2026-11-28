package com.trendmart.dao;

import com.trendmart.exception.ConflictException;
import com.trendmart.exception.DataAccessException;
import com.trendmart.model.Credentials;
import com.trendmart.model.Role;
import com.trendmart.model.User;
import com.trendmart.util.ConnectionProvider;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC implementation of {@link CustomerRepository} for the customers table. */
public class CustomerDAO implements CustomerRepository {

    private static final String SELECT_USER =
        "SELECT customer_id, full_name, email, address, role, password_hash FROM customers";

    private final ConnectionProvider connections;

    public CustomerDAO(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public Optional<User> findById(Integer id) {
        return findOne(SELECT_USER + " WHERE customer_id = ?", id).map(Credentials::user);
    }

    @Override
    public List<User> findAll() {
        List<User> users = new ArrayList<>();
        try (Connection con = connections.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_USER + " ORDER BY customer_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(map(rs).user());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read customers", e);
        }
        return users;
    }

    @Override
    public Optional<Credentials> findCredentialsByEmail(String email) {
        return findOne(SELECT_USER + " WHERE email = ?", email);
    }

    @Override
    public boolean existsByEmail(String email) {
        return findOne(SELECT_USER + " WHERE email = ?", email).isPresent();
    }

    @Override
    public User create(String fullName, String email, String passwordHash, String address, Role role) {
        String sql = "INSERT INTO customers(full_name, email, password_hash, address, role) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = connections.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, passwordHash);
            ps.setString(4, address);
            ps.setString(5, role.name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No generated key returned for new customer");
                }
                return User.create(role, keys.getInt(1), fullName, email, address);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            // The UNIQUE index on email fired: someone registered the same address a moment ago.
            throw new ConflictException("That e-mail address is already registered");
        } catch (SQLException e) {
            throw new DataAccessException("Could not create the account", e);
        }
    }

    // ---------------------------------------------------------------- helpers

    private Optional<Credentials> findOne(String sql, Object parameter) {
        try (Connection con = connections.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (parameter instanceof Integer number) {
                ps.setInt(1, number);
            } else {
                ps.setString(1, String.valueOf(parameter));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the customer", e);
        }
    }

    private static Credentials map(ResultSet rs) throws SQLException {
        User user = User.create(
            Role.valueOf(rs.getString("role")),
            rs.getInt("customer_id"),
            rs.getString("full_name"),
            rs.getString("email"),
            rs.getString("address"));
        return new Credentials(user, rs.getString("password_hash"));
    }
}
