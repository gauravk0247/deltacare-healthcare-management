package com.discovery.healthcare.auth.dto.response;

import com.discovery.healthcare.auth.entity.Role;

import java.time.Instant;
import java.util.UUID;

/**
 * Public multi-tenant user account view exposed by auth and admin APIs.
 */
public record UserResponse(
	UUID id,
	String tenantId,
	String keycloakUserId,
	String username,
	String email,
	String fullName,
	Role role,
	boolean enabled,
	boolean passwordSet,
	boolean emailVerified,
	Instant inviteSentAt,
	Instant passwordChangedAt,
	boolean deleted,
	Instant deletedAt,
	UUID createdBy,
	Instant createdAt,
	Instant updatedAt
) {
}
