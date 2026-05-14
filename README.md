# 🛒 E-Commerce Mini System

A console-based e-commerce backend system built with **Java 17**, **Hibernate ORM 6**, and **MySQL** — demonstrating layered architecture, transaction management, and concurrency handling.

---

## 📋 Table of Contents

- [Features](#features)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Database Schema](#database-schema)
- [Getting Started](#getting-started)
- [Usage Examples](#usage-examples)
- [Design Highlights](#design-highlights)

---

## ✨ Features

- **Product Management** — Create products with input validation, paginated listing
- **Order Lifecycle** — Full state machine: `PENDING → SHIPPED → COMPLETED / CANCELLED`
- **Stock Management** — Validate stock before purchase, auto-restore stock on cancellation
- **Concurrency Control** — Optimistic locking with `@Version` to prevent overselling
- **Transaction Safety** — Auto-rollback on failure, consistent data across all operations
- **Structured Logging** — SLF4J + Logback with INFO / WARN / ERROR levels
- **Secure Config** — DB credentials loaded from `.env`, never hardcoded

---

## 🛠 Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| ORM | Hibernate 6.4 |
| Database | MySQL 8 |
| Build Tool | Maven |
| Logging | SLF4J 2.0 + Logback 1.4 |
| Boilerplate | Lombok 1.18 |
| Config | dotenv-java 3.0 |
| Testing | JUnit 5.10 + Mockito 5.11 |

---

## 🏗 Architecture

```
src/main/java/org/example/
├── Entity/                  # JPA entities
│   ├── BaseEntity.java      # @Id, @Version (optimistic locking)
│   ├── User.java
│   ├── Product.java
│   ├── Order.java
│   ├── OrderItem.java
│   └── OrderStatus.java     # Enum: PENDING, SHIPPED, COMPLETED, CANCELLED
├── DTO/                     # Data Transfer Objects
│   ├── OrderRequestDTO.java
│   ├── OrderSummaryDTO.java
│   └── ProductRequestDTO.java
├── Repository/              # Generic Repository pattern
│   ├── GenericRepository.java
│   ├── ProductRepository.java
│   └── OrderRepository.java
├── Service/                 # Business logic
│   ├── ProductService.java
│   └── OrderService.java
├── Exception/               # Custom exceptions
│   ├── BusinessException.java
│   └── NotFoundException.java
└── Utils/
    └── HibernateUtils.java  # SessionFactory singleton
```

---

## 🗄 Database Schema

```sql
CREATE TABLE users (
    id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    name     VARCHAR(100) NOT NULL,
    email    VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    version  BIGINT DEFAULT 0 NOT NULL
);

CREATE TABLE products (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    name    VARCHAR(100) NOT NULL,
    price   DOUBLE       NOT NULL,
    stock   INT          NOT NULL,
    version BIGINT DEFAULT 0 NOT NULL
);

CREATE TABLE orders (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_date DATETIME     NOT NULL,
    status     VARCHAR(20)  NOT NULL,
    user_id    BIGINT       NOT NULL,
    version    BIGINT DEFAULT 0 NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE order_items (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id   BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity   INT    NOT NULL,
    price      DOUBLE NOT NULL,
    version    BIGINT DEFAULT 0 NOT NULL,
    FOREIGN KEY (order_id)   REFERENCES orders(id),
    FOREIGN KEY (product_id) REFERENCES products(id)
);

-- Sample data
INSERT INTO users (name, email, password) VALUES
    ('Alice', 'alice@example.com', 'password123'),
    ('Bob',   'bob@example.com',   'password456');

INSERT INTO products (name, price, stock) VALUES
    ('iPhone 15',      999.99, 10),
    ('Samsung Galaxy', 849.99, 5),
    ('AirPods Pro',    249.99, 20);
```

---

## 🚀 Getting Started

### Prerequisites

- Java 17+
- MySQL 8+
- Maven 3.8+

### 1. Clone the repository

```bash
git clone https://github.com/your-username/e-commerce-mini-system.git
cd e-commerce-mini-system
```

### 2. Create the database

```bash
mysql -u root -p
```

```sql
CREATE DATABASE e_commerce_mini_system;
USE e_commerce_mini_system;
-- Paste the schema SQL above and run it
```

### 3. Configure environment

Copy `.env.example` to `.env` and fill in your credentials:

```bash
cp .env.example .env
```

```env
DB_URL=jdbc:mysql://localhost:3306/e_commerce_mini_system
DB_USERNAME=your_username
DB_PASSWORD=your_password
```

### 4. Build and run

```bash
mvn clean compile
mvn exec:java -Dexec.mainClass="org.example.App"
```

---

## 💡 Usage Examples

```java
// Create a product
ProductService productService = new ProductService();
ProductRequestDTO dto = new ProductRequestDTO();
dto.setName("iPhone 15");
dto.setPrice(999.99);
dto.setStock(10);
productService.createProduct(dto);

// Create an order
OrderService orderService = new OrderService();
OrderRequestDTO orderDto = new OrderRequestDTO();
orderDto.setUserId(1L);
orderDto.setItems(Map.of(1L, 2));  // productId=1, quantity=2
orderService.createOrder(orderDto);

// Update order status: PENDING → SHIPPED → COMPLETED
orderService.updateStatus(1L, OrderStatus.SHIPPED);
orderService.updateStatus(1L, OrderStatus.COMPLETED);

// Get order summary with total amount (Criteria API)
List<OrderSummaryDTO> summary = orderService.getOrderWithTotal(1L);
```

---

## 🔍 Design Highlights

### Generic Repository Pattern
Reusable CRUD operations via `GenericRepository<T>` — eliminates boilerplate across all entities.

### Order State Machine
Strict transition validation prevents illegal status changes:
```
PENDING ──→ SHIPPED ──→ COMPLETED
   └──────────────────→ CANCELLED (only if not COMPLETED)
```

### Optimistic Locking
`@Version` on `BaseEntity` detects concurrent modifications — if two users try to buy the last item simultaneously, one gets `OptimisticLockException` and is prompted to retry instead of causing overselling.

### Transaction Management
Every write operation wraps in a try-catch-rollback block — partial failures never leave the database in an inconsistent state.

### Criteria API
`getOrderWithTotal()` uses Hibernate Criteria API to compute order totals server-side with `SUM(price * quantity)` grouped by order — avoiding N+1 query problems.

---

## 🧪 Running Tests

```bash
mvn test
```

11 unit tests covering:
- Product validation (name, price, stock)
- Order creation (success, user not found, product not found, insufficient stock)
- Order cancellation with stock restoration
- Illegal state transitions

---

## 📁 Project Structure

```
e-commerce-mini-system/
├── src/
│   ├── main/
│   │   ├── java/org/example/    # Application source
│   │   └── resources/
│   │       ├── hibernate.cfg.xml
│   │       └── logback.xml
│   └── test/
│       └── java/org/example/Service/
│           ├── ProductServiceTest.java
│           └── OrderServiceTest.java
├── .env                         # Local credentials (git-ignored)
├── .env.example                 # Template for environment variables
├── .gitignore
└── pom.xml
```
