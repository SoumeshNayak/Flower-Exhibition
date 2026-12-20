package com.flower.exhibition.dto;

import com.flower.exhibition.enums.Role;

public record AuthResponse(
        String token, Role role, String email
) {
}
