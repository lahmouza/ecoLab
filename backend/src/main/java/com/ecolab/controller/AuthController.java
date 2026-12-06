package com.ecolab.controller;

import com.ecolab.dto.AuthResponse;
import com.ecolab.dto.LoginRequest;
import com.ecolab.dto.RegisterRequest;
import com.ecolab.dto.UserResponse;
import com.ecolab.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** Public. 201 + jeton : l'utilisateur est connecté directement après l'inscription. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    /** Public. 200 + jeton, ou 401 si email / mot de passe incorrect. */
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Authentifié. Spring injecte le JWT déjà vérifié ; "sub" contient l'email. */
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return authService.findByEmail(jwt.getSubject());
    }
}
