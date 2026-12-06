package com.ecolab.dto;

import jakarta.validation.constraints.NotBlank;

/** Corps de POST /api/auth/login. */
public record LoginRequest(@NotBlank String email, @NotBlank String password) {
}
