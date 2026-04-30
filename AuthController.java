package com.wilderness.weatherstation.controller;

import com.wilderness.weatherstation.model.User;
import com.wilderness.weatherstation.repository.UserRepository;
import com.wilderness.weatherstation.security.JwtUtils;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired private AuthenticationManager authManager;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtUtils jwtUtils;

    /**
     * POST /api/auth/login
     * Body: { "username": "ranger01", "password": "forest2025", "role": "RANGER" }
     * Returns: JWT token + user info
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        // Validate role field
        User.Role requestedRole;
        try {
            requestedRole = User.Role.valueOf(request.getRole().toUpperCase());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Invalid role. Must be RANGER or VISITOR."));
        }

        // Attempt authentication via Spring Security
        Authentication auth;
        try {
            auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(401)
                .body(Map.of("error", "Invalid username or password."));
        } catch (DisabledException e) {
            return ResponseEntity.status(403)
                .body(Map.of("error", "Account is disabled. Contact a ranger."));
        }

        // Verify the user's actual role matches what they selected
        User user = userRepository.findByUsername(request.getUsername()).orElseThrow();
        if (user.getRole() != requestedRole) {
            return ResponseEntity.status(403)
                .body(Map.of("error", "Wrong role selected for this account."));
        }

        // Update last login timestamp
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        // Generate JWT
        SecurityContextHolder.getContext().setAuthentication(auth);
        String token = jwtUtils.generateToken(auth);

        return ResponseEntity.ok(Map.of(
            "token",       token,
            "username",    user.getUsername(),
            "fullName",    user.getFullName(),
            "role",        user.getRole().name(),
            "expiresInMs", jwtUtils.getExpirationMs()
        ));
    }

    /**
     * POST /api/auth/register
     * Body: { "username": "newranger", "password": "secure123", "fullName": "Ranger Lee", "role": "RANGER" }
     * Note: In production, restrict registration to admins only.
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Username already exists."));
        }

        // Password strength check (min 8 chars, at least one digit)
        if (request.getPassword().length() < 8 || !request.getPassword().matches(".*\\d.*")) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Password must be at least 8 characters and contain a number."));
        }

        User user = new User();
        user.setUsername(request.getUsername().toLowerCase().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName());
        user.setRole(request.getRole() != null ? request.getRole() : User.Role.VISITOR);
        userRepository.save(user);

        return ResponseEntity.ok(Map.of(
            "message",  "Account created successfully.",
            "username", user.getUsername(),
            "role",     user.getRole().name()
        ));
    }

    // Inner DTO classes (kept local to controller for simplicity)
    record LoginRequest(String username, String password, String role) {}
    record RegisterRequest(String username, String password, String fullName, User.Role role) {}
}
