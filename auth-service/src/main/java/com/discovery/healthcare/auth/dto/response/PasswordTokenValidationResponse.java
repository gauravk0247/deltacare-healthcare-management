package com.discovery.healthcare.auth.dto.response;

import com.discovery.healthcare.auth.entity.PasswordActionType;
import com.discovery.healthcare.auth.entity.PortalType;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/**
 * Public response returned by {@code GET /api/v1/auth/password-token/validate}
 * so the frontend can safely render the Set Password / Reset Password screen.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PasswordTokenValidationResponse(
	boolean valid,
	String reason,
	PasswordActionType actionType,
	PortalType portalType,
	String tenantCode,
	String username,
	String maskedEmail,
	Instant expiresAt
) {
	public static PasswordTokenValidationResponse invalid(String reason) {
		return new PasswordTokenValidationResponse(false, reason, null, null, null, null, null, null);
	}
}
