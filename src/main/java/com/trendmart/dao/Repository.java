package com.trendmart.dao;

import java.util.List;
import java.util.Optional;

/**
 * Generic read contract shared by every repository.
 *
 * @param <T>  the entity type (Product, User, Order ...)
 * @param <ID> the type of its primary key
 */
public interface Repository<T, ID> {

    /** Looks up one row; empty when no row has that id. */
    Optional<T> findById(ID id);

    /** Returns every row, in primary-key order. */
    List<T> findAll();
}
