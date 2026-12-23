package com.discovery.healthcare.admin.dto.response;

import com.discovery.healthcare.admin.entity.PortalType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Configuration for one tenant portal ({@code ADMIN}, {@code PROVIDER}, or {@code PATIENT}).
 */
public record TenantPortalConfigResponse(
	UUID id,
	UUID tenantId,
	String tenantCode,
	PortalType portalType,
	boolean enabled,
	String portalTitle,
	String subdomain,
	String portalUrl,
	boolean allowSelfRegistration,
	boolean mfaRequired,
	boolean ssoEnabled,
	int sessionTimeoutMinutes,
	List<String> enabledModules,
	String customCssUrl,
	String welcomeMessage,
	Instant createdAt,
	Instant updatedAt
) {
}
