# Trend Mart — Project Review

## Overview

**Project:** Trend Mart — E-commerce Web Application  
**Team:** Bite Force  
**Stack:** HTML, CSS, JavaScript, Java 17, Jakarta Servlets 6, JDBC, MySQL 8+, HikariCP, Gson, Maven and Apache Tomcat 10.1+.

Trend Mart provides a responsive storefront backed by a Java REST API and a relational MySQL database. Customers can register, sign in, browse products and place orders. Administrators can manage products and view low-stock inventory through protected API endpoints.

## Objectives and implemented features

1. Create a responsive storefront with product browsing, search and category filters.
2. Connect the Java Servlet application to MySQL through JDBC and a HikariCP connection pool.
3. Implement customer registration, login, logout and session lookup.
4. Demonstrate role-based access for customers and administrators.
5. Implement product CRUD, low-stock reporting, order placement and order history.
6. Validate checkout on the server and protect stock updates with a database transaction.
7. Demonstrate OOP design, custom exceptions and automated testing.

## Architecture

Browser (HTML/CSS/JavaScript) -> `SecurityFilter` -> JSON Servlet -> Service -> Repository interface -> JDBC DAO -> HikariCP -> MySQL. `AppContextListener` creates and shares the database pool, repositories and services during application startup.

## OOP concepts demonstrated

- **Inheritance and polymorphism:** abstract `User` is extended by `Customer` and `Admin`; user-specific methods provide role-dependent behaviour. `JsonServlet` is the shared servlet base class.
- **Interfaces and abstraction:** generic `Repository<T, ID>` is extended by product, customer and order repository interfaces. Services depend on repository abstractions rather than JDBC implementation classes.
- **Custom exceptions:** `TrendMartException` is the base for validation, authentication, authorization, not-found, conflict, out-of-stock and data-access errors. The common servlet layer maps application exceptions to JSON HTTP responses.
- **Generics and collections:** repository generics, `Optional`, records, immutable lists, streams and maps are used across the application.

## Key technical decisions

- **Transactional checkout:** the order DAO creates the order, locks product rows using `SELECT ... FOR UPDATE`, validates and reduces stock, inserts order items and commits. An error rolls back the transaction.
- **Trusted pricing:** the browser sends product identifiers and quantities; product prices and available stock are read again from MySQL.
- **Password security:** PBKDF2-HMAC-SHA256 with a random salt; passwords are not stored in plain text.
- **Session handling:** login replaces any existing session to reduce session-fixation risk; sessions expire after 30 minutes of inactivity.
- **Authorization:** the security filter and servlet-level checks protect customer and admin operations.
- **Connection pooling:** HikariCP reuses database connections instead of opening a new connection for every request.
- **JSON:** Gson serializes API responses and request bodies.

## Database design

The schema contains five relational tables:

- `customers`: customer identity, unique email, password hash and role.
- `categories`: unique product category names.
- `products`: catalogue details, price, stock quantity and category foreign key.
- `orders`: customer, date, total and order status.
- `order_items`: products and quantities associated with an order, including a purchase-time unit-price snapshot.

One customer can have many orders; one order can have many order items; each order item references a product. `order_items` resolves the many-to-many relationship between orders and products.

## Code quality and testing

The application separates controllers, services, repository interfaces, JDBC DAOs, models, security and utilities. SQL uses prepared statements and JDBC resources are closed with try-with-resources. JUnit 5 tests cover model rules, polymorphism, exception behaviour, password hashing, authorization, product service rules, authentication and order/checkout flows.

The checkout-flow test uses in-memory repository fakes. It validates service orchestration but is **not** a live MySQL/Tomcat integration test. A deployed database-backed smoke test is still required before claiming production readiness.

## UI/UX principles

- Visual hierarchy through a prominent hero heading and clear section headings.
- Consistent spacing, colours, buttons and product-card layout.
- Responsive product grid and navigation for mobile and desktop widths.
- User feedback through cart count, add-to-cart messages, subtotal and empty-search state.
- Semantic HTML, form labels, accessible button names and image alternative text.

## Implemented scope and limitations

Implemented: responsive storefront, product search/filtering, browser-side cart, customer registration/login/logout, sessions, role-based authorization, product CRUD, low-stock inventory report, transactional checkout, order history, HikariCP pooling, Gson JSON serialization, custom exceptions and automated unit/service-flow tests.

Not implemented: payment gateway processing and a graphical administrator dashboard. Orders are saved with `PENDING` status. The cart remains in browser `localStorage` until checkout; it is not a persistent server-side cart. Admin catalogue and inventory functions are exposed through protected API endpoints.

## Presentation script

“Good morning. Our project is Trend Mart, a Java web-based e-commerce application built by Team Bite Force. The frontend uses HTML, CSS and JavaScript, while the backend uses Java Servlets, service classes, repository interfaces, JDBC and MySQL. Customers can create accounts, sign in, browse products and place orders. Administrators can manage products and review low-stock inventory through protected API endpoints. During checkout, the server validates product prices and stock and places the order in a database transaction. We demonstrate object-oriented design through an abstract User class, Customer and Admin subclasses, repository interfaces, service layers and a custom exception hierarchy. Payment gateway integration and a graphical admin dashboard are future work.”

## GitHub Pages note

The static demo is under `docs/`. GitHub Pages can publish HTML/CSS/JavaScript but does not execute Java Servlets or MySQL. The static site therefore uses sample products; deploy the Java WAR to Tomcat and configure MySQL to demonstrate backend functionality.

## Suggested group split

1. UI design and responsive CSS.
2. JavaScript search, filters and cart integration.
3. Java Servlets, services, repository/DAO layer and API integration.
4. Database schema, testing, documentation and integration checks.

Each member should describe only the tasks they actually completed and be prepared to explain their code.
