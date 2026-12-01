# Optimizations

Three main optimizations, each with a before/after comparison. All numbers below are **measured** from real runs (`npm run build`, `mvn test`).

---

## 1. Lazy-loading dashboard routes (frontend)

| | |
|---|---|
| **Problem** | All pages (Leaflet map, STOMP client, all dashboards) were bundled into one JS file, so a user opening the login page downloaded code for every role. |
| **Before** | `App.tsx` imported all six pages directly. |
| **After** | Each page uses `React.lazy(() => import(...))` inside one `<Suspense>`. Leaflet and its CSS now load only on the tracking page, and STOMP only on the agent / tracking pages. |
| **Why it helps** | A smaller initial download means a faster first page load, especially on mobile data. |

**Measured** with `npm run build` (Vite 8 production build, same code, only `App.tsx` changed):

| Asset loaded on first visit | Before | After | Change |
|---|---|---|---|
| Main JS bundle | 510.39 kB (gzip 159.40 kB) | 323.28 kB (gzip 105.62 kB) | **−36.7 % (gzip −33.7 %)** |
| Main CSS | 18.55 kB (gzip 7.50 kB) | 3.46 kB (gzip 1.28 kB) | −81 % |
| Leaflet page chunk | (inside main) | 155.12 kB, loaded only on `/customer/track/:id` | – |

How to reproduce: replace the `lazy()` imports in `App.tsx` with normal imports, run `npm run build`, and compare the `dist/assets/index-*.js` size.

---

## 2. Avoiding the N+1 query problem with `@EntityGraph` (backend)

| | |
|---|---|
| **Problem** | Order lists map each order to a DTO that reads `customer.name` and `agent.name`. With lazy relations, Hibernate ran one extra SELECT per order. |
| **Before** | A plain query `select o from DeliveryOrder o` followed by lazy loading of each customer. |
| **After** | `OrderRepository` methods have `@EntityGraph(attributePaths = {"customer", "agent"})`, so orders and users come back in a single SQL query with a LEFT JOIN. |
| **Why it helps** | The query count stays constant (1 + count query) instead of growing with the page size, so there are fewer round-trips to MySQL. |

**Measured** (`OrderQueryCountTest`, H2, Hibernate statistics, 10 orders from 10 different customers):

```bash
cd backend
mvn test -Dtest=OrderQueryCountTest
# look for the lines starting with [MEASUREMENT]
```

| | SQL statements |
|---|---|
| Before (no fetch plan) | **11** (1 for orders + 10 lazy customer loads) |
| After (`@EntityGraph`) | **2** (1 joined select + 1 count query) → **−82 %** |

---

## 3. Skip location writes when the agent has not moved, plus a TTL index (backend)

| | |
|---|---|
| **Problem** | The agent sends a location every 3 seconds. Writing every message to MongoDB means about 1,200 writes per hour per agent, even while the agent is standing still. |
| **Before** | One `save()` per STOMP message. |
| **After** | `LocationService.saveIfMoved()` uses the Haversine formula and skips the DB write if the agent moved less than 10 m since the last saved ping. The live update is still broadcast to the customer. A TTL index (`expireAfter = "24h"`) deletes old pings automatically. |
| **Why it helps** | Fewer database writes and a collection that does not grow forever. |

**Measured** (`LocationServiceTest.stationaryAgentIsWrittenOnlyOnce`):

```bash
mvn test -Dtest=LocationServiceTest
```

| 10 pings from a stationary agent | DB writes |
|---|---|
| Before (write every ping) | 10 (one per message, by design) |
| After | **1** → **−90 %** |

---

## Other smaller optimizations in the code

- **Pagination on every list API** (`Pageable` with `max-page-size: 50`), so an API never returns all rows.
- **Indexes**: `orders.customer_id`, `orders.agent_id`, `orders.status`, `users.role`, unique `payments.razorpay_payment_id`, Mongo `{orderId, createdAt}`.
- **No unnecessary re-renders**: `OrderTable` and `LiveMap` are wrapped in `React.memo`; action renderers use `useCallback`. On a new location only the `CircleMarker` position changes; the map is not recreated.
- **Cleanup on unmount**: STOMP clients are deactivated and `setInterval` timers are cleared in `useEffect` cleanups (`useLocationSharing`, `TrackOrderPage`), so there are no memory leaks or duplicate timers after a reconnect.
- **Razorpay script loaded on demand**: only when the customer clicks "Pay now".
