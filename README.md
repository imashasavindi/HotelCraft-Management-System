# HotelCraft Management System

A B2B hotel garment supply management system developed as a university group project at SLIIT. HotelCraft brings together product ordering, inventory, supplier management, user administration, payments and financial reporting in one web application.

## My individual contribution — Payment Management

My area of responsibility was the Payment Management Module, covering the checkout and payment workflow, payment records and statuses, and invoice-related interfaces. The project demonstrates how business transactions connect to an information system and a relational database.

### System features

- User authentication and role-based administration
- Product storefront, shopping cart and order review
- Simulated payment workflow with card, cash on delivery and bank transfer options
- Order management, payment status tracking and invoice viewing
- Supplier and inventory management
- Financial performance reporting

## Screenshots

### Main dashboard
![Main dashboard](screenshots/01_Main_Dashboard.png)

### Storefront
![Storefront](screenshots/02_Storefront.png)

### Shopping cart
![Shopping cart](screenshots/03_Shopping_Cart.png)

### Order review
![Order review](screenshots/04_Order_Review.png)

### Payment information
![Payment information](screenshots/05_Payment_Information.png)

### Financial performance
![Financial performance](screenshots/06_Financial_Performance.jpeg)

Screenshots illustrate the academic project with demonstration data. Other team modules are shown for system context.

## Technology stack

| Layer | Technology |
| --- | --- |
| Backend | Java 17, Spring Boot 3.2.5 |
| Frontend | Thymeleaf, HTML, CSS, JavaScript |
| Database | MySQL, Spring Data JPA / Hibernate |
| Security framework | Spring Security |
| Build | Maven |

## Local setup

1. Install JDK 17, Maven and MySQL. IntelliJ IDEA can also import the Maven project using `pom.xml`.
2. Run `setup.sql` in a local MySQL instance to create the `hotelcraft` database. Hibernate creates or updates the tables at application startup.
3. Set the following environment variables locally (or in an unshared IntelliJ run configuration). Use your own values, never commit credentials.

| Variable | Purpose |
| --- | --- |
| `HOTELCRAFT_DB_PASSWORD` | MySQL account password |
| `HOTELCRAFT_ADMIN_PASSWORD` | Initial demo admin password (required when creating the admin account) |
| `HOTELCRAFT_DEFAULT_USER_PASSWORD` | Initial password for users created by an admin |
| `HOTELCRAFT_DB_USERNAME` | MySQL username (defaults to `root`) |
| `HOTELCRAFT_DB_PORT` | MySQL port (defaults to `3307`; set `3306` if needed) |

4. Run `mvn spring-boot:run` or run `com.hotelcraft.HotelcraftApplication` in IntelliJ.
5. Open `http://localhost:8080`. The seeded demo admin email is `admin@hotelcraft.com`; use the admin password you configured. Changing the environment variable does not reset an existing database account's password.

## Academic demonstration only

This is a collaborative academic prototype, not a production payment system. Payment processing is simulated, not integrated with a live payment gateway. The original payment flow includes card-data fields and the application has not undergone a production security review. Use only synthetic data and do not deploy it publicly or enter actual card, banking or customer information. The repository preparation replaces three hardcoded credentials with environment-variable configuration and omits local IDE metadata, build output and user-uploaded files. Other application logic is retained.

## Project credit

SLIIT university group project. The complete system reflects the combined work of the project team; my individual contribution is the Payment Management Module.
