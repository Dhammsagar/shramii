# Concept Questions

> Before you submit, rewrite these answers in your own words. The assignment asks for "your own words".

### 1. Authentication vs authorization
Authentication answers "who are you?" and authorization answers "what are you allowed to do?".
In Shramii, authentication happens in `AuthService.login()` (BCrypt password check) and then on every request in `JwtAuthFilter`, which validates the JWT.
Authorization happens in `@PreAuthorize("hasRole('ADMIN')")` on controllers and in `OrderService`, which checks ownership (a customer only sees their own orders; an agent only sees orders assigned to them).
On WebSocket, `StompAuthInterceptor` authenticates on CONNECT and authorizes on SUBSCRIBE.

### 2. How JWT works and where to store it
A JWT has three parts: header, payload (user id, email, role, expiry) and a signature made with the server's secret key. The server does not store sessions; it only re-checks the signature and expiry on each request, so a changed role or user id is rejected.
Storage options: **localStorage** survives restarts but any XSS script can read it; **sessionStorage** (used here) has the same XSS risk but is cleared when the tab closes; **memory only** is safest against persistence but is lost on refresh; an **httpOnly cookie** cannot be read by JavaScript but needs CSRF protection.
We reduce the risk with a 1-hour expiry, auto-logout on expiry or 401, and no `dangerouslySetInnerHTML` (React escapes output).

### 3. WebSocket vs REST polling for live tracking
With polling, each customer would call a REST API every few seconds even when nothing changed: many HTTP requests, headers and DB reads, plus a delay up to the polling interval.
A WebSocket stays open, so the server pushes the new location the moment the agent sends it. STOMP adds topics, so every customer subscribed to `/topic/order/{id}` gets the update without extra requests.

### 4. SQL for users/orders/payments, MongoDB for pings, SQLite
Users, orders and payments are related (foreign keys) and need ACID transactions, e.g. "mark payment SUCCESS and order PAID" must both succeed or both fail. That fits SQL.
Location pings are many small, independent, write-heavy documents that are only useful for a short time. MongoDB handles high write volume, and its TTL index deletes old pings automatically.
SQLite is a single-file embedded database. It is useful for tests, prototypes, small local tools or mobile apps; we used H2 for the same purpose in backend tests.

### 5. How the backend makes sure a payment is real
The amount is never taken from the browser: the backend creates the Razorpay order using the amount stored in our database.
After checkout, Razorpay returns `order_id`, `payment_id` and a `signature`. The backend computes `HMAC_SHA256(order_id + "|" + payment_id, key_secret)` in `PaymentSignatureVerifier` and compares it with a constant-time comparison.
Only Razorpay and our backend know the secret, so a fake signature from the browser fails. The order becomes PAID only after this check, and a SUCCESS payment is never processed twice.

### 6. Three security risks and how they are prevented
1. **Broken access control**: `@PreAuthorize` on every controller, ownership checks in `OrderService`, and a subscription check for `/topic/order/{id}`. A CUSTOMER calling `/api/admin/**` gets 403 (tested).
2. **SQL injection**: all queries go through Spring Data JPA (parameterised queries); there is no string-concatenated SQL.
3. **XSS / token theft**: React escapes all rendered text, we never inject raw HTML, and tokens expire in 1 hour.
Also: BCrypt password hashing, `@Valid` input validation, secrets in `.env`, and the same error for "wrong email" and "wrong password".

### 7. Microservice vs monolith
A microservice is a small, independently deployable service that owns one business area and its own data, e.g. an Auth service and an Order/Tracking service talking over REST.
Advantage: each service can be scaled and deployed separately (tracking could scale without touching auth).
Disadvantage: more complexity (network calls, separate deployments, distributed transactions, harder debugging). Shramii is a monolith because it is small, which keeps it simple to run and explain.

### 8. Three AWS services to host Shramii
- **EC2 (or ECS)** runs the Spring Boot application (and can serve the React build).
- **RDS (MySQL)** is a managed SQL database with backups and patching.
- **Secrets Manager** stores the JWT secret, DB password and Razorpay keys instead of `.env` files.
(Also: **S3 + CloudFront** for the static React build, and MongoDB Atlas or Amazon DocumentDB for pings.)

### 9. Unit test vs integration test
A unit test checks one class alone with its dependencies mocked. It is fast and needs no database. Example: `OrderServiceTest` mocks the repositories and checks that a PAID order moves to ASSIGNED and that an unpaid order is rejected.
An integration test runs several real parts together. Example: `SecurityIntegrationTest` starts Spring with the real security filter chain, MockMvc and an H2 database, logs in with a seeded user, and checks that a CUSTOMER calling `/api/admin/orders` gets 403.

### 10. N+1 query problem and how it was avoided
`DeliveryOrder` has lazy `customer` and `agent` relations. Loading 10 orders and then reading `order.getCustomer().getName()` runs 1 query for the orders plus 1 query per order for the customer = N+1 queries.
In `OrderRepository` we added `@EntityGraph(attributePaths = {"customer", "agent"})`, so Hibernate loads orders, customers and agents in one query with a LEFT JOIN.
`OrderQueryCountTest` counts the SQL statements before and after; the numbers are in OPTIMIZATION.md.

### 11. AI-generated code that was changed and why
*(Replace this with your own example. Here is a real one from this project.)*
The first version of the Razorpay checkout helper rejected the Promise inside `payment.failed`. Razorpay keeps the popup open after a failure so the user can retry, so a successful retry would call `handler` on a Promise that was already rejected, and the payment would never be verified.
I changed it to only remember the failure reason in `payment.failed` and reject when the popup is closed (`ondismiss`). Now a retry after a failure still reaches `/api/payments/verify`.
