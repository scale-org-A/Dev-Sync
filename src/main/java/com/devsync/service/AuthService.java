package com.devsync.service;

import com.devsync.dto.request.LoginRequest;
import com.devsync.dto.request.RegisterRequest;
import com.devsync.dto.response.AuthResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refreshToken(String refreshToken);
}
