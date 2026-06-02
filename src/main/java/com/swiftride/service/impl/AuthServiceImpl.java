package com.swiftride.service.impl;

import com.swiftride.dto.AuthResponse;
import com.swiftride.dto.LoginRequest;
import com.swiftride.dto.RegisterRequest;
import com.swiftride.entity.User;
import com.swiftride.exception.BadRequestException;
import com.swiftride.exception.DuplicateResourceException;
import com.swiftride.mapper.EntityDtoMapper;
import com.swiftride.repository.UserRepository;
import com.swiftride.security.CustomUserDetailsService;
import com.swiftride.security.JwtService;
import com.swiftride.service.AuthService;
import com.swiftride.util.AuditLogger;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final AuthenticationManager authenticationManager;
    private final AuditLogger auditLogger;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("Passwords do not match.");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phoneNumber(request.getPhoneNumber())
                .password(passwordEncoder.encode(request.getPassword()))
                .role("USER")
                .build();

        User savedUser = userRepository.save(user);
        auditLogger.log("REGISTER", savedUser.getEmail(), "Successfully registered new account");

        UserDetails userDetails = userDetailsService.loadUserByUsername(savedUser.getEmail());
        String jwtToken = jwtService.generateToken(userDetails, savedUser.getRole());

        return AuthResponse.builder()
                .token(jwtToken)
                .user(EntityDtoMapper.toUserDTO(savedUser))
                .build();
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadRequestException("Invalid email or password."));

        auditLogger.log("LOGIN", user.getEmail(), "Successfully logged in");

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String jwtToken = jwtService.generateToken(userDetails, user.getRole());

        return AuthResponse.builder()
                .token(jwtToken)
                .user(EntityDtoMapper.toUserDTO(user))
                .build();
    }
}
