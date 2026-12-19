package com.discovery.healthcare.auth.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Refresh token payload for obtaining a new access token.
 */
public record RefreshTokenRequest(
	@NotBlank(message = "Refresh token is required")
	String refreshToken
) {
}
