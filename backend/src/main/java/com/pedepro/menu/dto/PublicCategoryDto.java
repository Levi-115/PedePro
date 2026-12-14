package com.pedepro.menu.dto;

import java.util.List;
import java.util.UUID;

public record PublicCategoryDto(UUID id, String name, List<PublicMenuItemDto> items) {}
