package com.pedepro.restaurant;

public enum PlanType {
    FREE,
    PRO;

    public static final int FREE_MAX_ACTIVE_ITEMS = 30;

    public boolean isItemLimitReached(long activeItemCount) {
        return this == FREE && activeItemCount >= FREE_MAX_ACTIVE_ITEMS;
    }
}
