package com.discovery.healthcare.provider.dto.response;

import java.time.Instant;
import java.util.UUID;

public record InviteActionResponse(
	UUID userId,
	String username,
	String email,
	String portalType,
	boolean emailSent,
	Instant inviteSentAt,
	String message
) {
}
