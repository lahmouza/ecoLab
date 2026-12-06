package com.ecolab.dto;

import java.time.Instant;

/** Réponse de login / register : le jeton, sa date d'expiration et l'utilisateur connecté. */
public record AuthResponse(String token, Instant expiresAt, UserResponse user) {
}
