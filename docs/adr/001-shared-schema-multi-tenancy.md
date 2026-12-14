# ADR-001: Shared-Schema Multi-Tenancy with `restaurant_id`

- **Status:** Accepted
- **Date:** 2026-12-14

## Context

PedePro serves multiple independent restaurants (tenants) from a single application deployment. Every restaurant owns its own users, categories, menu items, and orders. Cross-tenant data leaks (one restaurant viewing or mutating another restaurant's menu or orders) are a critical security failure.

There are three common multi-tenancy models in PostgreSQL:
1. **Database per tenant:** Strongest physical isolation, but high operational overhead, connection-pool explosion, and complex migrations at scale.
2. **Schema per tenant:** Moderate isolation, but complicates Flyway migrations across hundreds of small restaurants and hurts connection/plan caching.
3. **Shared database, shared schema (discriminator column):** All tenants share the same tables, and every tenant-scoped row includes a non-null `restaurant_id` foreign key.

## Decision

We adopt **shared database, shared schema** with `restaurant_id` on every tenant-owned table (`users`, `categories`, `menu_items`, `orders`) and enforce isolation at three layers:

1. **Identity layer (JWT):** Authenticated owner tokens embed `restaurantId` as a signed claim. All `/api/v1/owner/**` endpoints read `restaurant_id` exclusively from the security principal — never from request parameters or JSON bodies.
2. **Query layer (Repository):** Owner-facing repository methods always filter by `restaurantId` (e.g., `findByIdAndRestaurantId(id, restaurantId)`).
3. **Database layer (Constraints & Indexes):** Composite unique constraints (such as `UNIQUE (restaurant_id, name)` on `categories`) and indexes starting with `restaurant_id` prevent cross-tenant collisions and keep per-tenant queries fast.
4. **Verification:** Integration tests explicitly attempt cross-tenant reads/updates/deletes between two seeded restaurants and assert rejection (`404`/`403`).

## Consequences

- **Positive:** Single Flyway migration pipeline, simple Docker/cloud deployment, low infrastructure cost for small-business SaaS pricing, and easy connection pooling.
- **Negative / Risk:** A missing `restaurant_id` predicate in a repository query could leak data. We mitigate this through strict repository naming conventions, deriving tenant ID solely from JWT, and mandatory cross-tenant integration tests.
