package com.ecolab.service;

import com.ecolab.domain.User;
import com.ecolab.dto.AuthResponse;
import com.ecolab.dto.LoginRequest;
import com.ecolab.dto.RegisterRequest;
import com.ecolab.dto.UserResponse;
import com.ecolab.exception.ConflictException;
import com.ecolab.exception.ResourceNotFoundException;
import com.ecolab.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    /** Inscription : crée toujours un USER, puis connecte directement l'utilisateur. */
    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = User.normalizeEmail(req.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Un compte existe déjà avec cet email");
        }
        User user = users.save(new User(email, passwordEncoder.encode(req.password()), req.fullName()));
        return toAuthResponse(user);
    }

    /**
     * Connexion. L'AuthenticationManager charge l'utilisateur (DbUserDetailsService)
     * et compare le mot de passe au hash ; en cas d'échec il lève BadCredentialsException (→ 401).
     */
    public AuthResponse login(LoginRequest req) {
        String email = User.normalizeEmail(req.email());
        authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, req.password()));
        User user = users.findByEmailIgnoreCase(email).orElseThrow(); // existe forcément : authentifié juste avant
        return toAuthResponse(user);
    }

    public UserResponse findByEmail(String email) {
        return users.findByEmailIgnoreCase(email)
                .map(UserResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", email));
    }

    private AuthResponse toAuthResponse(User user) {
        TokenService.IssuedToken token = tokenService.issue(user);
        return new AuthResponse(token.value(), token.expiresAt(), UserResponse.from(user));
    }
}
