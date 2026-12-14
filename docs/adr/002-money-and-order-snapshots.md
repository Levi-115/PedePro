# ADR-002: Money Representation, Order Snapshots, and Soft Deletes

- **Status:** Accepted
- **Date:** 2026-12-14

## Context

PedePro calculates order subtotals, delivery fees, and totals on the backend and stores historical orders for the owner panel and sales reports. Meanwhile, restaurant owners frequently rename dishes, change prices, or remove items from their menus.

Common pitfalls in ordering systems:
- Storing money as `double`/`float` introduces binary floating-point rounding bugs (e.g. `0.1 + 0.2 = 0.30000000000000004`).
- Linking `order_items` purely to `menu_items` without snapshotting causes historical orders to silently change totals or names whenever a menu item is edited.
- Hard-deleting a `menu_item` either fails with foreign-key violations or cascades and destroys historical sales data.

## Decision

1. **Exact decimal money:** Store all monetary columns (`price`, `delivery_fee`, `subtotal`, `total`, `unit_price`) as PostgreSQL `NUMERIC(10, 2)` and map them to Java `BigDecimal` (with explicit scale 2 and `RoundingMode.HALF_UP`).
2. **Server-side calculation only:** Clients submit only `menuItemId` and `quantity`. The server fetches current item prices and the restaurant's `delivery_fee` (forcing `0.00` when `fulfillment = PICKUP`) to compute totals.
3. **Order item snapshots:** Every `order_items` row stores both `item_name` and `unit_price` copied at checkout time.
4. **Soft deletes on `menu_items`:** Deleting a menu item sets `deleted_at = NOW()` instead of physically removing the row. Public menus, checkout validation, and the Free-plan 30-item count consider only rows where `deleted_at IS NULL`.

## Consequences

- **Positive:** Exact currency math, immutable financial/order history, safe menu edits/deletions without FK breakage, and accurate period sales reports.
- **Negative / Risk:** Queries on `menu_items` must consistently filter `deleted_at IS NULL` (we will enforce this explicitly in repository queries and cover it with tests).
