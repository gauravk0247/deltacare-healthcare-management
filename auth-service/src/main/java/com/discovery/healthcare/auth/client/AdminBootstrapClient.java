package com.discovery.healthcare.auth.client;

import com.discovery.healthcare.auth.client.feign.AdminPublicBrandingFeignClient;
import com.discovery.healthcare.auth.entity.PortalType;

import java.util.Optional;
import java.util.UUID;

/**
 * Coordinates white-label branding and portal configuration lookups/provisioning with {@code admin-service}.
 */
public interface AdminBootstrapClient {

	TenantBootstrapResult bootstrapTenant(UUID tenantId, String tenantCode);

	Optional<AdminPublicBrandingFeignClient.PortalBrandingSnapshot> resolvePortal(
		PortalType portalType,
		String tenantCode
	);
}
