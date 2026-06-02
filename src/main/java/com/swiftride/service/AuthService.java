package com.swiftride.service;

import com.swiftride.dto.AuthResponse;
import com.swiftride.dto.LoginRequest;
import com.swiftride.dto.RegisterRequest;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
}
