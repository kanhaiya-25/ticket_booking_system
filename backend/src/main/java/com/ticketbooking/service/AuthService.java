package com.ticketbooking.service;

import com.ticketbooking.dto.*;
import com.ticketbooking.entity.*;
import com.ticketbooking.exception.ApiException;
import com.ticketbooking.repository.UserRepository;
import com.ticketbooking.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtTokenProvider tokenProvider) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ApiException("Email already registered", "EMAIL_EXISTS", 409);
        }

        Role role = Role.CUSTOMER;
        if (request.getRole() != null) {
            try {
                role = Role.valueOf(request.getRole().toUpperCase());
                if (role == Role.ADMIN) {
                    throw new ApiException("Cannot self-register as admin", "FORBIDDEN", 403);
                }
            } catch (IllegalArgumentException e) {
                throw new ApiException("Invalid role", "INVALID_ROLE", 400);
            }
        }

        User user = new User(
                request.getEmail(),
                passwordEncoder.encode(request.getPassword()),
                request.getFirstName(),
                request.getLastName(),
                role
        );
        user.setPhone(request.getPhone());
        user = userRepository.save(user);

        String token = tokenProvider.generateToken(user.getId(), user.getEmail(), user.getRole().name());

        return new AuthResponse(token, user.getEmail(), user.getFirstName(), user.getLastName(),
                user.getRole().name(), user.getId());
    }

    public AuthResponse login(AuthRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ApiException("Invalid email or password", "INVALID_CREDENTIALS", 401));

        if (!user.isActive()) {
            throw new ApiException("Account is deactivated", "ACCOUNT_INACTIVE", 403);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new ApiException("Invalid email or password", "INVALID_CREDENTIALS", 401);
        }

        String token = tokenProvider.generateToken(user.getId(), user.getEmail(), user.getRole().name());

        return new AuthResponse(token, user.getEmail(), user.getFirstName(), user.getLastName(),
                user.getRole().name(), user.getId());
    }
}
