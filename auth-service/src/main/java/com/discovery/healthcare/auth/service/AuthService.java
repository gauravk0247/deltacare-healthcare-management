package com.discovery.healthcare.auth.service;

import com.discovery.healthcare.auth.dto.request.LoginRequest;
import com.discovery.healthcare.auth.dto.request.RefreshTokenRequest;
import com.discovery.healthcare.auth.dto.response.AuthTokenResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;

/**
 * Authentication operations for issuing, refreshing, and revoking user sessions.
 */
public interface AuthService {

	AuthTokenResponse login(LoginRequest request);

	AuthTokenResponse refresh(RefreshTokenRequest request);

	void logout(RefreshTokenRequest request);

	UserResponse getCurrentUser(String username);
}
