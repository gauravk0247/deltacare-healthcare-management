package com.discovery.healthcare.admin.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Request payload to create or update a portal configuration ({@code ADMIN}, {@code PROVIDER}, or {@code PATIENT}).
 */
public record UpsertPortalConfigRequest(
	Boolean enabled,

	@Size(max = 150)
	String portalTitle,

	@Size(max = 100)
	String subdomain,

	@Size(max = 300)
	String portalUrl,

	Boolean allowSelfRegistration,

	Boolean mfaRequired,

	Boolean ssoEnabled,

	@Min(value = 5, message = "Session timeout must be at least 5 minutes")
	@Max(value = 1440, message = "Session timeout cannot exceed 1440 minutes")
	Integer sessionTimeoutMinutes,

	List<@Size(max = 50) String> enabledModules,

	@Size(max = 500)
	String customCssUrl,

	@Size(max = 500)
	String welcomeMessage
) {
}
