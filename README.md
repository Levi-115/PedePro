# PedePro

**PedePro** is a multi-tenant digital menu and direct ordering platform for snack bars, burger joints, pizzerias, açaí shops, and small restaurants.

Each restaurant gets its own public menu URL (e.g. `pedepro.app/burger-do-ze`), customers place orders **without creating an account**, and every order lands organized in the owner's panel **plus** a ready-to-send WhatsApp message — with **zero marketplace commission**.

---

## The Problem & Solution

- **Problem:** Delivery marketplaces charge high commissions on every order. Many small restaurants try to sell directly on WhatsApp, but end up dealing with messy chats, lost orders, and hand-typed totals.
- **Solution:** A lightweight SaaS where each restaurant manages its own menu, toggles open/closed status, tracks orders through a structured workflow, and receives clean WhatsApp order summaries for a flat monthly plan.
- **Simulated SaaS Plans:**
  - **Free:** 1 restaurant, up to **30 active menu items** (31st item is blocked server-side).
  - **Pro:** Unlimited menu items, sales reports by period, custom domain support. *(Real billing is intentionally out of scope for the MVP; plans are enforced as domain rules.)*

---

## Architecture

```text
[Landing Page + Public Menu + Owner Panel]
       React + TypeScript (Vite, Tailwind, TanStack Query)
                         │  REST / JSON (/api/v1)
                         ▼
          [Spring Boot 3 REST API (Java 21)]
   Stateless JWT auth · Multi-tenant by restaurant_id
   Flyway migrations · RFC 7807 ProblemDetail · OpenAPI
                         │
                         ▼
                 [PostgreSQL 16]
```

### Core Engineering Rules
- **Multi-tenant from day 1:** Every tenant-owned record carries `restaurant_id`. Owner endpoints extract `restaurant_id` exclusively from the authenticated JWT — never from client input.
- **Server-side pricing:** `subtotal`, `delivery_fee`, and `total` are always calculated on the backend using `BigDecimal` (`NUMERIC(10, 2)`). `PICKUP` orders always have `delivery_fee = 0`; `DELIVERY` orders require an address.
- **Historical integrity:** `order_items` snapshot `item_name` and `unit_price` at checkout time, and `menu_items` use soft deletes (`deleted_at`) so editing or removing a dish never corrupts past orders.
- **Order state machine:** Valid transitions enforced on the backend (`NEW` → `CONFIRMED` → `PREPARING` → `OUT_FOR_DELIVERY` → `DELIVERED`, or `CANCELLED` from non-terminal states).
- **Order protection:** Unavailable/deleted items cannot be ordered; closed restaurants refuse new orders with a clear RFC 7807 `ProblemDetail` response.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot 3, Spring Security (stateless JWT), Spring Data JPA, Flyway, Bean Validation, SpringDoc OpenAPI |
| **Database** | PostgreSQL 16 (UUID primary keys, `NUMERIC(10, 2)` money) |
| **Testing & Quality** | JUnit 5, Mockito, Testcontainers (real Postgres integration tests), Surefire + Failsafe split, JaCoCo, Spotless |
| **Frontend (Delivery 2)** | React, TypeScript, Vite, Tailwind CSS, React Router, TanStack Query |
| **Infrastructure** | Docker & Docker Compose |

---

## Architecture Decision Records (ADRs)

Key product and engineering trade-offs are documented in [`docs/adr/`](./docs/adr/):
- [ADR-001: Shared-Schema Multi-Tenancy](./docs/adr/001-shared-schema-multi-tenancy.md)
- [ADR-002: Money Representation, Order Snapshots, and Soft Deletes](./docs/adr/002-money-and-order-snapshots.md)
- [ADR-003: Stateless JWT Authentication and MVP Scope Boundaries](./docs/adr/003-stateless-jwt-and-scope.md)

---

## Running Locally

### Prerequisites
- Docker & Docker Compose
- *(Optional, for running Maven directly)* Java 21 and Maven 3.9+

### Quick Start (PostgreSQL + API)
```bash
# Copy environment defaults (optional — docker-compose provides local defaults)
cp .env.example .env

# Start PostgreSQL only (recommended while developing the backend locally)
docker compose up -d postgres

# Or start both PostgreSQL and the Spring Boot API
docker compose up --build
```

Once running (after Delivery 1 setup):
- API base URL: `http://localhost:8080/api/v1`
- Interactive API docs (Swagger UI): `http://localhost:8080/swagger-ui.html`
- Example seeded menus (in `dev` profile):
  - `GET /api/v1/restaurants/burger-do-ze/menu`
  - `GET /api/v1/restaurants/acai-da-praca/menu`

---

## Roadmap (3 Deliveries)

- [ ] **Delivery 1 — Platform Core**
  - Multi-tenant PostgreSQL schema via Flyway + Docker Compose
  - Owner/restaurant registration and stateless JWT login
  - Owner menu CRUD (with Free-plan 30-item limit) + public `GET /api/v1/restaurants/{slug}/menu`
  - `POST /api/v1/restaurants/{slug}/orders` + public status lookup + pt-BR WhatsApp summary
  - Dev seed with 2 restaurants (*Burger do Zé* & *Açaí da Praça*)
  - Unit tests (`*Test`) + Postgres Testcontainers integration tests (`*IT`)
- [ ] **Delivery 2 — Product Face**
  - PedePro landing page (pitch, Free vs. Pro pricing, sign-up CTA)
  - Public restaurant menu (categories, cart, no-account checkout, WhatsApp handoff)
  - Responsive dark-theme Owner Panel (menu management, order status board, open/close toggle, sales summary)
- [ ] **Delivery 3 — Ready to Sell**
  - Guided owner onboarding (create restaurant → add first items → share menu link)
  - Plans page with simulated Free → Pro upgrade and live limit enforcement
  - Sales report by date period in the panel

---

## Intentionally Out of Scope

Real online payments (Pix/credit card gateways), live delivery map tracking, promo coupons, native mobile apps, and microservices. The MVP proves end-to-end commercial value first; payment gateways can be integrated cleanly later if commercialized.

---

## License

All Rights Reserved — see [LICENSE](./LICENSE) for details.
