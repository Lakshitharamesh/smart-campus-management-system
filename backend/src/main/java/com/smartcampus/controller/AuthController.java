package com.smartcampus.controller;

import com.smartcampus.entity.Role;
import com.smartcampus.entity.User;
import com.smartcampus.repository.UserRepository;
import com.smartcampus.security.JwtUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody Map<String, String> req) {
        String email = req.get("email");
        String password = req.get("password");
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, password));
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name());
        return Map.of("token", token, "user", user);
    }

    @PostMapping("/auth/register")
    public Map<String, Object> register(@RequestBody Map<String, String> req) {
        String email = req.get("email");
        if (userRepository.existsByEmail(email)) {
            throw new IllegalStateException("Email already registered");
        }
        Role role = Role.STUDENT;
        if (req.containsKey("role") && req.get("role") != null) {
            Role requested = Role.valueOf(req.get("role").toUpperCase());
            if (requested == Role.ADMIN || requested == Role.FACILITY_STAFF) {
                throw new IllegalArgumentException("Self-registration is only permitted for STUDENT or FACULTY roles");
            }
            role = requested;
        }
        User user = new User(
                req.getOrDefault("name", "Campus User"),
                email,
                passwordEncoder.encode(req.get("password")),
                role,
                req.getOrDefault("department", "General"),
                "CMP-" + (1000 + (int) (Math.random() * 9000))
        );
        user = userRepository.save(user);
        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name());
        return Map.of("token", token, "user", user);
    }

    @GetMapping("/auth/me")
    public User me(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}
