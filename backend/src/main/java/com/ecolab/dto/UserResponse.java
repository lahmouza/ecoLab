package com.ecolab.dto;

import com.ecolab.domain.Role;
import com.ecolab.domain.User;

/** Utilisateur renvoyé par l'API. Ne contient JAMAIS le hash du mot de passe. */
public record UserResponse(Long id, String email, String fullName, Role role) {

    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), u.getRole());
    }
}
