# ADR-003: Stateless JWT Authentication and MVP Scope Boundaries

- **Status:** Accepted
- **Date:** 2026-12-14

## Context

Restaurant owners need secure access to manage their menu and orders, while customers must be able to browse menus and place orders with zero account friction. We also want to keep Delivery 1 focused on core domain rules and Spring Security fundamentals without over-engineering infrastructure.

## Decision

1. **Stateless JWT Access Tokens (MVP):**
   - Passwords are hashed using `BCrypt`.
   - `POST /api/v1/auth/login` and `POST /api/v1/auth/register` issue a signed HS256 JWT containing `sub` (user ID), `restaurantId`, `email`, and `role` (`OWNER`), valid for 24 hours.
   - Public endpoints (`/api/v1/restaurants/{slug}/menu`, `POST /api/v1/restaurants/{slug}/orders`, `GET /api/v1/restaurants/{slug}/orders/{publicCode}`, `/swagger-ui/**`, `/v3/api-docs/**`) require no authentication.
   - Owner endpoints (`/api/v1/owner/**`) require a valid Bearer JWT.
   - Refresh tokens and token revocation lists are deferred until post-MVP commercialization.
2. **UUID Primary Keys + Human-Readable Order Code:**
   - All tables use `UUID` primary keys to prevent ID enumeration across tenants.
   - Orders also carry a short per-restaurant/human-friendly `public_code` (e.g., `PP-4F2A`) for WhatsApp messages and public status lookup.
3. **Intentional Out-of-Scope:**
   - Payment gateways (Pix/card), live delivery maps, coupons, mobile apps, and microservices are explicitly excluded from the MVP.

## Consequences

- **Positive:** Clean, easy-to-reason-about Spring Security 6 filter chain with zero session storage and fast horizontal scalability; fast path to a working commercializable MVP.
- **Negative / Risk:** Without a refresh-token store, issued tokens remain valid until expiration (mitigated by HTTPS in production and a short upgrade path to refresh tokens + revocation if needed later).
