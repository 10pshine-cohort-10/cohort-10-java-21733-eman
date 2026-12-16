package com.example.cms.service;

import com.example.cms.dto.request.LoginRequest;
import com.example.cms.dto.request.RegisterRequest;
import com.example.cms.dto.response.AuthResponse;
import com.example.cms.dto.response.UserProfileResponse;
import com.example.cms.entity.User;
import com.example.cms.exception.BadRequestException;
import com.example.cms.repository.UserRepository;
import com.example.cms.security.JwtUtil;
import org.slf4j.Logger;
import java.util.Locale;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil,
            AuthenticationManager authenticationManager
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        String phone = normalizePhone(request.getPhoneNumber());

        if (email != null && email.length() > 150) {
            throw new BadRequestException("Email must not exceed 150 characters");
        }

        if (email == null && phone == null) {
            throw new BadRequestException("Either email or phone number is required for registration");
        }

        if (email != null && userRepository.existsByEmail(email)) {
            throw new BadRequestException("An account with this email already exists");
        }

        if (phone != null && userRepository.existsByPhoneNumber(phone)) {
            throw new BadRequestException("An account with this phone number already exists");
        }

        User user = new User();
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(email);
        user.setPhoneNumber(phone);
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        User savedUser;
        try {
            savedUser = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new BadRequestException("An account with this email or phone number already exists");
        }
        log.info("New user registered successfully with ID: {}", savedUser.getId());

        String token = jwtUtil.generateToken(savedUser.getLoginIdentifier());
        return new AuthResponse(token, toUserProfile(savedUser));
    }

    public AuthResponse login(LoginRequest request) {
        String rawIdentifier = request.getIdentifier().trim();
        String lookup = rawIdentifier.contains("@") ? normalizeEmail(rawIdentifier) : rawIdentifier;

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(lookup, request.getPassword())
        );

        User user = userRepository.findByIdentifier(lookup)
                .orElseThrow(() -> new BadRequestException("Invalid email/phone number or password"));

        log.info("User logged in successfully with ID: {}", user.getId());

        String token = jwtUtil.generateToken(user.getLoginIdentifier());
        return new AuthResponse(token, toUserProfile(user));
    }

    private String normalizeEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizePhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return null;
        }
        return phone.trim();
    }

    private UserProfileResponse toUserProfile(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhoneNumber()
        );
    }
}