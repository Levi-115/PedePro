package com.pedepro.auth.dto;

import com.pedepro.auth.UserRole;
import java.util.UUID;

public record OwnerProfileDto(UUID id, String name, String email, UserRole role) {}
