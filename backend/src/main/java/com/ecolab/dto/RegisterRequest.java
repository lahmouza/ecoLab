package com.ecolab.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de POST /api/auth/register.
 * Volontairement SANS champ "role" : un "role":"ADMIN" envoyé par le client est ignoré.
 */
public record RegisterRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 72) String password,   // 72 : BCrypt ignore au-delà de 72 octets
        @NotBlank @Size(max = 100) String fullName) {

    /**
     * Constructeur compact : s'exécute à la création du record, AVANT la validation @Valid.
     * Retire les espaces autour de l'email (copié-collé) pour que @Email ne le rejette pas.
     * Le mot de passe n'est volontairement pas modifié.
     */
    public RegisterRequest {
        email = email == null ? null : email.trim();
        fullName = fullName == null ? null : fullName.trim();
    }
}
