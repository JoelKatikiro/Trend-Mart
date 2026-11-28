# Trend Mart — E-commerce Web Application

**Team:** Bite Force  
**Stack:** Java 17, Jakarta Servlets 6, JDBC, MySQL 8+, HikariCP, Gson, HTML, CSS, JavaScript, Maven and Apache Tomcat 10.1+

Trend Mart is a Java web-based e-commerce application with a responsive storefront and a layered backend. Customers can register, sign in, browse products, maintain a browser-side cart and place orders. Administrators can manage the product catalogue and inspect low-stock inventory through protected API endpoints.

## Live static demonstration

GitHub Pages can host only the HTML/CSS/JavaScript demonstration; it cannot run Java Servlets or connect to MySQL. The static demonstration uses sample products:

https://joelkatikiro.github.io/Trend-Mart/

The Java application must be deployed separately to Tomcat for authentication, database operations and checkout.

## Features implemented

- Product catalogue, search and category filtering.
- Product create, read, update and delete through protected REST endpoints.
- Customer registration, login, logout and session lookup.
- PBKDF2 password hashing with a random salt; no plain-text password storage.
- Session renewal at login and a 30-minute inactivity timeout.
- Role-based authorization: customer and administrator.
- Browser cart with checkout sent to the backend; the server re-reads prices and stock from MySQL.
- Transactional order placement with row locking, stock validation, stock reduction and rollback on failure.
- Order history and order detail visibility rules.
- Low-stock inventory report for administrators.
- HikariCP database connection pooling and Gson JSON serialization.
- Custom exception hierarchy and JUnit 5 automated tests.

**Not implemented:** payment gateway processing and a graphical administrator dashboard. Orders are created with `PENDING` status; admin catalogue and inventory functions are available through the REST API.

## Project structure

```text
trend-mart/
├── database/
│   ├── schema.sql                 # Fresh MySQL database and sample data
│   └── migrations/                # Upgrade an existing Review 1 database
├── docs/                          # GitHub Pages storefront and review documents
├── src/main/java/com/trendmart/
│   ├── controller/                # JSON servlets / HTTP endpoints
│   ├── dao/                       # Repository interfaces and JDBC implementations
│   ├── exception/                 # Application-specific exceptions
│   ├── listener/                  # Application startup and dependency wiring
│   ├── model/                     # Domain objects and enums
│   ├── security/                  # Session context, filter and access policy
│   ├── service/                   # Validation and business rules
│   └── util/                      # DB pool, password hashing and JSON helpers
├── src/main/webapp/                # Java application's browser interface
├── src/test/java/                  # Unit and service-flow tests
├── .github/workflows/java-ci.yml   # Maven CI workflow
└── pom.xml
```

## Requirements

- JDK 17 or newer
- Maven 3.9+
- MySQL 8.0+
- Apache Tomcat 10.1+ (Jakarta Servlet 6)

## Database setup

### Fresh installation

Run `database/schema.sql` in MySQL Workbench or with the MySQL command-line client. It creates the `trend_mart` database, five tables, constraints and sample catalogue records.

Create a dedicated application user. Replace the example password with a strong secret and do not commit it:

```sql
CREATE USER 'trendmart_app'@'localhost' IDENTIFIED BY 'replace-with-a-strong-password';
GRANT SELECT, INSERT, UPDATE, DELETE ON trend_mart.* TO 'trendmart_app'@'localhost';
FLUSH PRIVILEGES;
```

The application deliberately refuses to start its connection pool if the database username or password environment variable is missing. It never defaults to MySQL `root` or an empty password.

### Existing Review 1 database

If the database already has the original Review 1 tables, do **not** rerun the fresh schema as a migration. Run this once instead:

```bash
mysql -u root -p trend_mart < database/migrations/001_add_customer_role.sql
```

The migration adds the `customers.role` column and the order-status constraint required by the upgraded application. If the role column already exists, do not run the migration again.

## Configure and run

Set these environment variables in the same environment that starts Tomcat:

| Variable | Required | Example |
|---|---:|---|
| `TRENDMART_DB_URL` | No | `jdbc:mysql://localhost:3306/trend_mart?serverTimezone=UTC` |
| `TRENDMART_DB_USER` | Yes | `trendmart_app` |
| `TRENDMART_DB_PASSWORD` | Yes | Your database account password |
| `TRENDMART_DB_POOL_SIZE` | No | `10` |

Example in PowerShell (replace the password):

```powershell
$env:TRENDMART_DB_URL = "jdbc:mysql://localhost:3306/trend_mart?serverTimezone=UTC"
$env:TRENDMART_DB_USER = "trendmart_app"
$env:TRENDMART_DB_PASSWORD = "replace-with-a-strong-password"
mvn clean verify
```

Example in macOS/Linux:

```bash
export TRENDMART_DB_URL='jdbc:mysql://localhost:3306/trend_mart?serverTimezone=UTC'
export TRENDMART_DB_USER='trendmart_app'
export TRENDMART_DB_PASSWORD='replace-with-a-strong-password'
mvn clean verify
```

Maven creates `target/trend-mart.war`. Copy the WAR to Tomcat's `webapps/` directory, start Tomcat, and open:

- Storefront: `http://localhost:8080/trend-mart/`
- Product API: `http://localhost:8080/trend-mart/api/products`

The database variables must also be configured for the Tomcat process; setting them only in a terminal used to run Maven does not automatically configure a separately running Tomcat service.

## Build and automated tests

```bash
mvn clean verify
```

The JUnit 5 suite uses in-memory repository fakes, so unit and service-flow tests do not require a running MySQL server. `CheckoutFlowIntegrationTest` exercises the register → login → checkout → order-history flow across application services; it is not a live MySQL/Tomcat integration test. JaCoCo writes a coverage report to `target/site/jacoco/index.html`.

GitHub Actions runs the same Maven verification and WAR packaging command on pushes to `main` and pull requests targeting `main`.

| Test area | Coverage focus |
|---|---|
| Product service | Search, validation, CRUD and low-stock rules |
| Authentication service | Registration, password hashing, login and public-admin restriction |
| Order service | Totals, stock handling, order visibility and failure rollback |
| Checkout flow | Register, authenticate, purchase, history and admin stock workflow |
| Security policy | Customer/admin authorization and unsafe-request header requirement |
| Models and utilities | OOP polymorphism, exception hierarchy, JSON escaping and password hashing |

## REST API

All endpoints are under `/api`. Mutating requests must include `X-Requested-With: fetch`; the supplied browser client sends this header.

| Method | Path | Access | Purpose |
|---|---|---|---|
| GET | `/api/products` | Public | List/search products |
| GET | `/api/products/{id}` | Public | Product details |
| POST | `/api/products` | Admin | Create product |
| PUT | `/api/products/{id}` | Admin | Update product |
| DELETE | `/api/products/{id}` | Admin | Delete product |
| GET | `/api/products/low-stock` | Admin | Inventory report |
| POST | `/api/auth/register` | Public | Register customer |
| POST | `/api/auth/login` | Public | Start session |
| POST | `/api/auth/logout` | Public | End session |
| GET | `/api/auth/me` | Public | Current session user |
| POST | `/api/orders` | Signed-in | Place order / checkout |
| GET | `/api/orders` | Signed-in | Own order history |
| GET | `/api/orders/{id}` | Owner or admin | Order details |

### Administrator account

There is intentionally no default administrator account and public registration always creates a customer. Register normally, then promote the account using a privileged MySQL session:

```sql
UPDATE customers SET role = 'ADMIN' WHERE email = 'your-email@example.com';
```

Sign out and sign in again so the new role is loaded into the session.

## Review demonstration checklist

See [`docs/DEMO_STEPS.txt`](docs/DEMO_STEPS.txt) for a step-by-step demonstration, test requests and honest scope notes. See [`docs/DATABASE_ERD.md`](docs/DATABASE_ERD.md) for the relational model.

## Security notes

- Never commit database credentials, real customer data or production secrets.
- Use a dedicated MySQL account with only the required database permissions.
- Use HTTPS for any deployment exposed beyond localhost.
- The custom request header is a CSRF mitigation for same-origin browser requests; production deployment should additionally configure restrictive CORS, secure/HttpOnly/SameSite session cookies and rate limiting.
- Payment processing is outside the current implementation.
