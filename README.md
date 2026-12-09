# E-commerce Store & Order Management Backend

A backend e-commerce **REST API** built with **Spring Boot**,
**Hibernate/JPA**, and **MySQL** to manage the product catalog, shopping
carts, inventory, and order processing.

- Relational entity mappings with **`@OneToMany` / `@ManyToOne`** (and
  `@OneToOne` for customer ↔ cart).
- **`@Transactional` checkout** with custom exception handling via
  **`@RestControllerAdvice`** that prevents overselling out-of-stock items.
- **Pagination and sorting (`Pageable`)** for product listings.
- All CRUD and checkout workflows covered by a **Postman collection**.

This is a backend-only project: no frontend, no auth layer — exactly the
stack above.

## Tech stack

| Layer    | Technology                                  |
|----------|---------------------------------------------|
| Backend  | Java 17, Spring Boot 3.3, Spring Web (REST) |
| ORM      | Hibernate via Spring Data JPA               |
| Database | MySQL 8                                     |
| Build    | Maven                                       |
| API test | Postman collection in `postman/`            |

## Entity model

```
Category 1 ──── * Product
Customer 1 ──── 1 Cart 1 ──── * CartItem * ──── 1 Product
Customer 1 ──── * Order 1 ──── * OrderItem * ──── 1 Product
```

- `Category` `@OneToMany` → `Product`; `Product` `@ManyToOne` → `Category`
- `Customer` `@OneToOne` → `Cart`; `Cart` `@OneToMany` → `CartItem`;
  `CartItem` `@ManyToOne` → `Cart` and `Product` (unique per cart+product)
- `Customer` `@OneToMany` → `Order`; `Order` `@OneToMany` → `OrderItem`;
  `OrderItem` `@ManyToOne` → `Order` and `Product`, with a unit-price
  snapshot so later price changes never rewrite past orders
- `Product.stockQuantity` is the inventory level, guarded by `@Version`
  optimistic locking plus pessimistic row locks during checkout

## How checkout prevents overselling

`POST /api/checkout` runs in a single `@Transactional` method:

1. Loads the customer's cart (empty cart → `400`, nothing changes).
2. Locks every product row with `SELECT ... FOR UPDATE`
   (`@Lock(PESSIMISTIC_WRITE)`), in product-id order so concurrent
   checkouts can't deadlock.
3. Verifies stock for every line. If any line exceeds inventory,
   `InsufficientStockException` is thrown and the **whole transaction
   rolls back** — no partial order, no partial stock decrement.
4. Decrements inventory, snapshots prices into order items, saves the
   order, and clears the cart — atomically.

Two customers racing for the last unit therefore can't both succeed: the
second waits on the row lock, then sees the updated stock and gets `409`.

Cancelling a `PENDING`/`CONFIRMED` order restores its units to inventory
in one transaction. Order lifecycle:
`PENDING → CONFIRMED → SHIPPED → DELIVERED`, or `CANCELLED`.

## Prerequisites

- JDK 17+
- Maven 3.9+
- MySQL 8 running locally

## Setup

1. Configure the database connection (defaults shown; the database is
   created automatically if it doesn't exist):

   ```bash
   export DB_URL="jdbc:mysql://localhost:3306/ecommerce_store?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Kolkata"
   export DB_USERNAME=root
   export DB_PASSWORD=root
   ```

   Tables are created automatically on first run (`ddl-auto=update`).

2. (Optional) Seed demo data — 2 categories, 3 products, 1 customer — so
   the Postman collection works immediately:

   ```bash
   export SEED_DEMO_DATA=true
   ```

3. Run:

   ```bash
   mvn spring-boot:run
   ```

   API base URL: `http://localhost:8080`

## API reference

### Categories

| Method | Endpoint               | Description              |
|--------|------------------------|--------------------------|
| GET    | `/api/categories`      | List (paginated)         |
| GET    | `/api/categories/{id}` | Get one                  |
| POST   | `/api/categories`      | Create                   |
| PUT    | `/api/categories/{id}` | Update                   |
| DELETE | `/api/categories/{id}` | Delete (blocked while it has products) |

### Products & inventory

| Method | Endpoint                              | Description |
|--------|---------------------------------------|-------------|
| GET    | `/api/products`                       | Catalog listing with **pagination + sorting** and filters |
| GET    | `/api/products/{id}`                  | Get one     |
| POST   | `/api/products`                       | Create      |
| PUT    | `/api/products/{id}`                  | Update      |
| DELETE | `/api/products/{id}`                  | Soft delete (keeps order history) |
| GET    | `/api/inventory/low-stock?threshold=5`| Low-stock products |
| PATCH  | `/api/inventory/products/{id}/stock`  | Set stock level |

Product listing example:

```
GET /api/products?keyword=phone&categoryId=1&minPrice=1000&maxPrice=50000
                 &inStockOnly=true&page=0&size=10&sort=price,asc
```

Response: `{ content, page, size, totalElements, totalPages, first, last }`

### Customers

| Method | Endpoint               | Description |
|--------|------------------------|-------------|
| GET    | `/api/customers`       | List (paginated) |
| GET    | `/api/customers/{id}`  | Get one |
| POST   | `/api/customers`       | Create (with an empty cart) |
| PUT    | `/api/customers/{id}`  | Update |
| DELETE | `/api/customers/{id}`  | Delete |

### Cart

| Method | Endpoint                                    | Description |
|--------|---------------------------------------------|-------------|
| GET    | `/api/carts/{customerId}`                   | Get cart with totals |
| POST   | `/api/carts/{customerId}/items`             | Add item (same product again → quantity increases) |
| PUT    | `/api/carts/{customerId}/items/{itemId}`    | Set item quantity |
| DELETE | `/api/carts/{customerId}/items/{itemId}`    | Remove item |
| DELETE | `/api/carts/{customerId}`                   | Clear cart |

### Checkout & orders

| Method | Endpoint                              | Description |
|--------|---------------------------------------|-------------|
| POST   | `/api/checkout`                       | Transactional checkout: cart → order |
| GET    | `/api/orders`                         | List (paginated, optional `status` filter) |
| GET    | `/api/orders/{id}`                    | Get one |
| GET    | `/api/orders/customer/{customerId}`   | A customer's orders |
| PATCH  | `/api/orders/{id}/status`             | Advance status |
| POST   | `/api/orders/{id}/cancel`             | Cancel + restore stock |

Checkout example:

```json
POST /api/checkout
{ "customerId": 1, "shippingAddress": "Thane, Maharashtra" }
```

## Error handling

All errors return the same JSON shape from the `@RestControllerAdvice`
handler:

```json
{
  "timestamp": "2026-12-09T10:15:30",
  "status": 409,
  "error": "Conflict",
  "message": "Insufficient stock for 'Smartphone X1': requested 5, available 2",
  "fieldErrors": {}
}
```

| Status | When |
|--------|------|
| 400 | Validation failure, empty-cart checkout, deleting a non-empty category |
| 404 | Category / product / customer / cart item / order not found |
| 409 | Insufficient stock, duplicate SKU/email/category name, invalid order transition |

## Testing with Postman

Import `postman/Ecommerce-Store-Backend.postman_collection.json`. Suggested
flow: create category → create products → create customer → add to cart →
checkout → confirm/ship/deliver the order. With `SEED_DEMO_DATA=true` you
can start directly from the cart/checkout requests.

## Tests

```bash
mvn test
```

Unit tests cover transactional checkout (stock decrement, order total,
cart clearing), the overselling guard (insufficient stock is rejected and
nothing is saved), empty-cart rejection, and Pageable product listing.

## Project structure

```
src/main/java/com/harshsalunke/ecommerce/
├── EcommerceApplication.java
├── config/        DemoDataSeeder (optional seed data)
├── controller/    Category, Product, Inventory, Customer, Cart, Checkout, Order
├── dto/           Request/response records, PageResponse
├── exception/     Custom exceptions + @RestControllerAdvice handler
├── model/         Category, Product, Customer, Cart, CartItem, Order, OrderItem
├── repository/    Spring Data JPA repositories (incl. locked product lookup)
└── service/       Catalog, cart, transactional checkout, order lifecycle
postman/           Postman collection for all CRUD + checkout workflows
```
