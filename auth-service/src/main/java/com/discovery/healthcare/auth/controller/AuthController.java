package com.discovery.healthcare.auth.controller;

import com.discovery.healthcare.auth.dto.request.LoginRequest;
import com.discovery.healthcare.auth.dto.request.PatientRegistrationRequest;
import com.discovery.healthcare.auth.dto.request.RefreshTokenRequest;
import com.discovery.healthcare.auth.dto.response.ApiResponse;
import com.discovery.healthcare.auth.dto.response.AuthTokenResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;
import com.discovery.healthcare.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public and authenticated endpoints for login, token refresh, logout, and current-user lookup.
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;

	@PostMapping("/login")
	public ResponseEntity<ApiResponse<AuthTokenResponse>> login(@Valid @RequestBody LoginRequest request) {
		AuthTokenResponse tokens = authService.login(request);
		return ResponseEntity.ok(ApiResponse.ok("Login successful", tokens));
	}

	@PostMapping("/register/patient")
	public ResponseEntity<ApiResponse<UserResponse>> registerPatient(
		@Valid @RequestBody PatientRegistrationRequest request
	) {
		UserResponse created = authService.registerPatient(request);
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(ApiResponse.ok("Patient account registered successfully", created));
	}

	@PostMapping("/refresh")
	public ResponseEntity<ApiResponse<AuthTokenResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
		AuthTokenResponse tokens = authService.refresh(request);
		return ResponseEntity.ok(ApiResponse.ok("Token refreshed successfully", tokens));
	}

	@PostMapping("/logout")
	public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody RefreshTokenRequest request) {
		authService.logout(request);
		return ResponseEntity.ok(ApiResponse.ok("Logout successful", null));
	}

	@GetMapping("/me")
	public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser(Authentication authentication) {
		UserResponse user = authService.getCurrentUser(authentication.getName());
		return ResponseEntity.ok(ApiResponse.ok("Current user fetched", user));
	}
}
