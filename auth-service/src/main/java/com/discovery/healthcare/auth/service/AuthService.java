package com.discovery.healthcare.auth.service;

import com.discovery.healthcare.auth.dto.request.ForgotPasswordRequest;
import com.discovery.healthcare.auth.dto.request.LoginRequest;
import com.discovery.healthcare.auth.dto.request.PatientRegistrationRequest;
import com.discovery.healthcare.auth.dto.request.RefreshTokenRequest;
import com.discovery.healthcare.auth.dto.request.SetPasswordRequest;
import com.discovery.healthcare.auth.dto.response.AuthTokenResponse;
import com.discovery.healthcare.auth.dto.response.PasswordTokenValidationResponse;
import com.discovery.healthcare.auth.dto.response.UserResponse;

/**
 * Authentication operations for issuing, refreshing, and revoking user sessions,
 * plus white-label patient portal self-registration and email token password flows.
 */
public interface AuthService {

	AuthTokenResponse login(LoginRequest request);

	UserResponse registerPatient(PatientRegistrationRequest request);

	AuthTokenResponse refresh(RefreshTokenRequest request);

	void logout(RefreshTokenRequest request);

	UserResponse getCurrentUser(String username);

	void forgotPassword(ForgotPasswordRequest request);

	PasswordTokenValidationResponse validatePasswordToken(String rawToken);

	void setPasswordWithToken(SetPasswordRequest request);
}
