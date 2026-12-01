# Shramii – Delivery Management App (Track A: Full Stack)

A small delivery app. A **customer** creates an order and pays for it (Razorpay test mode), an **admin** assigns the order to an **agent**, the agent shares a live location over WebSocket, and the customer watches the agent move on a map.

```
CREATED ──(payment verified by backend)──► PAID ──(admin assigns agent)──► ASSIGNED ──(agent)──► DELIVERED
```

## 1. Features

| Role | Can do |
|---|---|
| CUSTOMER | Sign up / log in, create order, pay (Razorpay test), see own orders, track the agent live |
| ADMIN | See all orders (paginated), see agents (available / on delivery), assign a PAID order to an agent |
| AGENT | See only orders assigned to them, share live location, mark order delivered |

Security highlights: BCrypt passwords, JWT (1 hour), `@PreAuthorize` on every controller, ownership checks in services (a customer can never read another customer's order), JWT checked on WebSocket CONNECT, subscription check on `/topic/order/{id}`, payment verified with HMAC-SHA256 on the server, secrets only in `.env`.

## 2. Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.5, Spring Security, JJWT 0.12, Spring Data JPA (Hibernate), Validation, WebSocket + STOMP, Maven |
| Frontend | React 19, TypeScript, Vite, React Router, Axios, React Leaflet, STOMP.js |
| Databases | MySQL (users, orders, payments) · MongoDB (location pings, TTL 24 h) · H2 (tests) |
| Payment | Razorpay **test mode** |
| Tests | JUnit 5, Mockito, Spring Boot Test, MockMvc · Vitest, React Testing Library |

## 3. Architecture

```
React (Vite + TS) ──REST + "Authorization: Bearer <JWT>"──► Spring Boot
       │                                                    ├─ JwtAuthFilter → SecurityContext → @PreAuthorize
       │                                                    ├─ Controller → Service → Repository
       └──STOMP over ws://.../ws (JWT in CONNECT frame)────► ├─ StompAuthInterceptor → LocationController
                                                            ├─► MySQL    users, orders, payments
                                                            ├─► MongoDB  location_pings (TTL index)
                                                            └─► Razorpay API (create order) + HMAC verification
```

## 4. Folder structure

```
shramii/
├── backend/
│   ├── src/main/java/com/shramii/
│   │   ├── config/        SecurityConfig, WebSocketConfig, DataSeeder
│   │   ├── controller/    Auth, Order, Admin, Agent, Payment controllers
│   │   ├── service/       AuthService, OrderService, PaymentService, PaymentSignatureVerifier, LocationService
│   │   ├── repository/    JPA + Mongo repositories
│   │   ├── entity/        User, DeliveryOrder, Payment, LocationPing, enums
│   │   ├── dto/           request / response records
│   │   ├── security/      JwtService, JwtAuthFilter, AuthUser
│   │   ├── exception/     ApiException, GlobalExceptionHandler
│   │   ├── websocket/     StompAuthInterceptor, LocationController
│   │   └── ShramiiApplication.java
│   ├── src/main/resources/application.yml
│   ├── src/test/          unit, integration and measurement tests (+ H2 config)
│   ├── pom.xml
│   └── .env.example
├── frontend/
│   ├── src/
│   │   ├── api/           axios client, auth, orders, payments, socket, tokenStorage
│   │   ├── components/    Layout, OrderTable, LiveMap, StatusBadge, Pagination, Feedback
│   │   ├── context/       AuthContext, AuthProvider, useAuth
│   │   ├── hooks/         usePagedData
│   │   ├── pages/         auth / admin / agent / customer
│   │   ├── routes/        ProtectedRoute, homePath
│   │   ├── test/          test helper
│   │   ├── App.tsx, main.tsx
│   ├── package.json
│   └── .env.example
├── postman/Shramii.postman_collection.json
├── README.md · CONCEPTS.md · OPTIMIZATION.md · .gitignore
```

## 5. Database design

**MySQL**

| Table | Main columns | Keys / indexes |
|---|---|---|
| `users` | id, name, email, password_hash, role, created_at | PK id · UNIQUE email · index role |
| `orders` | id, customer_id, agent_id, description, pickup_address, delivery_address, amount_paise, status, version, created_at, updated_at | PK id · FK customer_id → users · FK agent_id → users · index customer_id, agent_id, status |
| `payments` | id, order_id, razorpay_order_id, razorpay_payment_id, amount_paise, status, version, created_at | PK id · FK order_id → orders · UNIQUE razorpay_order_id · UNIQUE razorpay_payment_id |

Relationships: one customer → many orders; one agent → many orders; one order → many payment attempts (only one can be SUCCESS). Money is stored in paise (`long`) to avoid floating-point errors. `version` columns give optimistic locking.

**MongoDB – `location_pings`**: `{ orderId, agentId, lat, lng, createdAt }` with a compound index `{orderId: 1, createdAt: -1}` (fast "latest ping") and a TTL index on `createdAt` (documents expire after 24 h).

## 6. Setup requirements

- JDK 17+ and Maven 3.9+
- Node.js 20+
- MySQL 8 running locally
- MongoDB 7 (local) or a free MongoDB Atlas cluster
- Razorpay account in **Test Mode** (Dashboard → switch to Test Mode → Account & Settings → API Keys)

## 7. Environment variables

`backend/.env` (copy from `backend/.env.example`):

| Variable | Meaning |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | MySQL connection |
| `MONGODB_URI` | MongoDB connection, e.g. `mongodb://localhost:27017/shramii` |
| `JWT_SECRET` | Base64 secret, at least 32 bytes (`openssl rand -base64 48`) |
| `JWT_EXPIRATION_MS` | Token lifetime (default 3600000 = 1 hour) |
| `FRONTEND_URL` | Allowed CORS / WebSocket origin (default `http://localhost:5173`) |
| `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` | Razorpay **test** keys (`rzp_test_...`) |
| `SEED_ADMIN_EMAIL`, `SEED_ADMIN_PASSWORD`, `SEED_DEMO_PASSWORD` | Accounts created at startup |

`frontend/.env` (copy from `frontend/.env.example`): `VITE_API_BASE_URL`, `VITE_WS_URL`.

The `.env` files are in `.gitignore`. Only `.env.example` files are committed.

## 8. How to run

**MySQL** (MySQL Workbench or CLI):
```sql
CREATE DATABASE shramii;
```
Tables are created automatically by Hibernate (`ddl-auto: update`).

**MongoDB**: start the service (`mongod`) or put your Atlas URI in `MONGODB_URI`. The collection and indexes are created automatically.

**Backend** (terminal in `backend/`):
```bash
cp .env.example .env        # then edit .env
mvn spring-boot:run
```
Expected: `Started ShramiiApplication` on port 8080.

**Frontend** (second terminal in `frontend/`):
```bash
cp .env.example .env
npm install
npm run dev
```
Open http://localhost:5173

## 9. Test logins

Created automatically by `DataSeeder` (values from `backend/.env.example`):

| Role | Email | Password |
|---|---|---|
| ADMIN | admin@shramii.com | `SEED_ADMIN_PASSWORD` (example: Admin@123) |
| AGENT | agent1@shramii.com, agent2@shramii.com | `SEED_DEMO_PASSWORD` (example: Demo@1234) |
| CUSTOMER | customer@shramii.com (or sign up) | `SEED_DEMO_PASSWORD` (example: Demo@1234) |

Public signup always creates a CUSTOMER. Nobody can register as ADMIN or AGENT.

**Razorpay test payment**: in the checkout, use UPI ID `success@razorpay` (or `failure@razorpay` to test failure), or one of the test cards listed in Razorpay's docs. No real money is used.

## 10. API reference

All endpoints except `/api/auth/**` need `Authorization: Bearer <token>`. Errors have one shape:
`{ "status": 403, "error": "Forbidden", "message": "Access denied", "timestamp": "..." }`

| Method | Endpoint | Role | Body | Response | Common errors |
|---|---|---|---|---|---|
| POST | `/api/auth/signup` | Public | `{name, email, password}` | 201 `{token, user}` | 400 validation, 409 email exists |
| POST | `/api/auth/login` | Public | `{email, password}` | 200 `{token, user}` | 400, 401 wrong credentials |
| POST | `/api/orders` | CUSTOMER | `{description, pickupAddress, deliveryAddress, amount}` | 201 order | 400, 401, 403 |
| GET | `/api/orders/my?page=0&size=10` | CUSTOMER | – | page of own orders | 401, 403 |
| GET | `/api/orders/{id}` | Owner customer / assigned agent / ADMIN | – | order | 403 not yours, 404 |
| GET | `/api/orders/{id}/location` | Owner customer / ADMIN | – | 200 `{orderId, lat, lng, timestamp}` or 204 | 403, 404 |
| GET | `/api/admin/orders?page=0&size=10` | ADMIN | – | page of all orders | 401, 403 |
| GET | `/api/admin/agents` | ADMIN | – | page of `{id, name, email, available}` | 401, 403 |
| PATCH | `/api/admin/orders/{id}/assign` | ADMIN | `{agentId}` | order (ASSIGNED) | 400 bad agent, 404, 409 not PAID |
| GET | `/api/agent/orders?page=0&size=10` | AGENT | – | page of assigned orders | 401, 403 |
| PATCH | `/api/agent/orders/{id}/deliver` | AGENT (assigned) | – | order (DELIVERED) | 403 not yours, 409 wrong status |
| POST | `/api/payments/create-order` | CUSTOMER (owner) | `{orderId}` | `{razorpayOrderId, amount, currency, keyId}` | 403, 409 already paid, 502 gateway |
| POST | `/api/payments/verify` | CUSTOMER (owner) | `{razorpayOrderId, razorpayPaymentId, razorpaySignature}` | order (PAID) | 400 bad signature, 403, 404 |

**WebSocket (STOMP)**

| Action | Destination | Who | Payload |
|---|---|---|---|
| CONNECT | `ws://localhost:8080/ws` | any logged-in user | header `Authorization: Bearer <token>` |
| SEND | `/app/location` | AGENT assigned to the order (status ASSIGNED) | `{orderId, lat, lng}` every 3 s |
| SUBSCRIBE | `/topic/order/{id}` | the order's CUSTOMER (or ADMIN) | receives `{orderId, lat, lng, timestamp}` |
| SUBSCRIBE | `/user/queue/errors` | sender | error messages for rejected location updates |

A Postman collection is in `postman/Shramii.postman_collection.json` (the login requests save the tokens automatically).

## 11. Testing

**Backend** (in `backend/`, no MySQL / MongoDB needed – uses H2 and mocks):
```bash
mvn test
```

| Test class | Type | What it checks |
|---|---|---|
| `AuthServiceTest` | Unit (Mockito) | login success, login failure (401), duplicate signup |
| `SecurityIntegrationTest` | Integration (MockMvc + H2) | real login returns JWT, **CUSTOMER → admin API = 403**, AGENT → customer API = 403, no / invalid token = 401, validation = 400 |
| `OrderServiceTest` | Unit (Mockito) | **status change** PAID → ASSIGNED → DELIVERED, invalid transition rejected, wrong agent rejected |
| `PaymentSignatureVerifierTest` | Unit | valid / forged Razorpay signature |
| `LocationServiceTest` | Unit | ping is skipped when agent has not moved |
| `OrderQueryCountTest` | JPA (H2) | SQL statement count before / after `@EntityGraph` (measurement) |

**Frontend** (in `frontend/`):
```bash
npm test
```

| Test file | What it checks |
|---|---|
| `LoginPage.test.tsx` | empty-field validation, invalid email, successful login redirects by role, server error shown |
| `ProtectedRoute.test.tsx` | logged-out → /login, wrong role → own dashboard, right role → page |
| `OrderTable.test.tsx` | renders orders, empty state |

## 12. Status

Fill in after verifying on your machine. Do not tick anything you have not seen working.

| Feature | Status |
|---|---|
| Signup / login with JWT + BCrypt | ☐ |
| Role-based access (backend `@PreAuthorize` + React route guard) | ☐ |
| Create order / admin assigns / agent delivers | ☐ |
| Razorpay test checkout + backend signature verification | ☐ |
| Live tracking over STOMP + Leaflet map | ☐ |
| MySQL + MongoDB (TTL index) | ☐ |
| Backend tests pass (`mvn test`) | ✅ 23/23 |
| Frontend tests pass (`npm test`) | ✅ 9/9 |

**Not done / out of scope (and why)**
- Razorpay **webhook** – not implemented. The assignment only requires backend verification before marking PAID; this is done with the signature check on `/api/payments/verify`, which is idempotent (a SUCCESS payment is never processed again, and `razorpay_payment_id` is UNIQUE). A webhook would be the next step for payments where the browser closes before calling verify.
- Real GPS – the agent page sends a simulated moving point (allowed by the assignment).
- Bonus items (Docker Compose, two services, Python AI add-on) – not attempted, to focus on the required features.

## 13. AI usage

Edit this section so it describes honestly what YOU did.

- **Claude (Anthropic)** was used to generate the initial project structure, backend and frontend code, tests and the first draft of the documentation.
- I reviewed every file, ran the application and the tests on my machine, and fixed the problems I found (list them here).
- Changes I made / reviewed on AI output: see CONCEPTS.md question 11 and OPTIMIZATION.md.
- I can explain every file in the review call.
