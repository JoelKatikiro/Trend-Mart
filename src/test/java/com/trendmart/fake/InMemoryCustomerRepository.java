package com.trendmart.fake;

import com.trendmart.dao.CustomerRepository;
import com.trendmart.exception.ConflictException;
import com.trendmart.model.Credentials;
import com.trendmart.model.Role;
import com.trendmart.model.User;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** Test double: a {@link CustomerRepository} backed by a map. */
public class InMemoryCustomerRepository implements CustomerRepository {

    private final Map<Integer, Credentials> rows = new TreeMap<>();
    private int nextId = 1;

    @Override
    public synchronized Optional<User> findById(Integer id) {
        return Optional.ofNullable(rows.get(id)).map(Credentials::user);
    }

    @Override
    public synchronized List<User> findAll() {
        List<User> users = new ArrayList<>();
        rows.values().forEach(c -> users.add(c.user()));
        return users;
    }

    @Override
    public synchronized Optional<Credentials> findCredentialsByEmail(String email) {
        return rows.values().stream().filter(c -> c.user().getEmail().equals(email)).findFirst();
    }

    @Override
    public synchronized boolean existsByEmail(String email) {
        return findCredentialsByEmail(email).isPresent();
    }

    @Override
    public synchronized User create(String fullName, String email, String passwordHash, String address, Role role) {
        if (existsByEmail(email)) {
            throw new ConflictException("That e-mail address is already registered");
        }
        User user = User.create(role, nextId++, fullName, email, address);
        rows.put(user.getId(), new Credentials(user, passwordHash));
        return user;
    }

    /** Test helper: change a stored account's role, like the SQL UPDATE an administrator would run. */
    public synchronized void changeRole(int id, Role role) {
        Credentials old = rows.get(id);
        User u = old.user();
        rows.put(id, new Credentials(User.create(role, id, u.getFullName(), u.getEmail(), u.getAddress()),
            old.passwordHash()));
    }
}
