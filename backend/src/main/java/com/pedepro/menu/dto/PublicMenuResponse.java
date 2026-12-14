package com.pedepro.menu.dto;

import java.util.List;

public record PublicMenuResponse(RestaurantSummary restaurant, List<PublicCategoryDto> categories) {}
