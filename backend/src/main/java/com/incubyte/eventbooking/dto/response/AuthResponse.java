package com.incubyte.eventbooking.dto.response;

import com.incubyte.eventbooking.enums.Role;

public record AuthResponse(String email, Role role) {
}
