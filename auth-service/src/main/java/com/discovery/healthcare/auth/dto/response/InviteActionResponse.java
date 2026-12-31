package com.discovery.healthcare.auth.dto.response;

import com.discovery.healthcare.auth.entity.PortalType;

import java.time.Instant;
import java.util.UUID;

/**
 * Response returned when sending or resending a user's set-password invitation email.
 */
public record InviteActionResponse(
	UUID userId,
	String username,
	String email,
	PortalType portalType,
	boolean emailSent,
	Instant inviteSentAt,
	String message
) {
}
