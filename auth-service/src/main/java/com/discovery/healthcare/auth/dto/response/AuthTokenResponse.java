package com.discovery.healthcare.auth.dto.response;

/**
 * Token bundle returned upon successful login or token refresh.
 */
public record AuthTokenResponse(
	String accessToken,
	String refreshToken,
	String tokenType,
	long expiresIn,
	long refreshExpiresIn,
	UserResponse user
) {
}
