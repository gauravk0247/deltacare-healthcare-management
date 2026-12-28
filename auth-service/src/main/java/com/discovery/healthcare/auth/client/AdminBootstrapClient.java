package com.discovery.healthcare.auth.client;

import com.discovery.healthcare.auth.client.feign.AdminPublicBrandingFeignClient;
import com.discovery.healthcare.auth.entity.PortalType;

import java.util.Optional;
import java.util.UUID;

/**
 * Coordinates white-label branding, color panel, and portal configuration lookups/provisioning
 * with {@code admin-service}.
 */
public interface AdminBootstrapClient {

	TenantBootstrapResult bootstrapTenant(UUID tenantId, String tenantCode, BootstrapBrandingPayload branding);

	Optional<AdminPublicBrandingFeignClient.PortalBrandingSnapshot> resolvePortal(
		PortalType portalType,
		String tenantCode
	);

	record BootstrapBrandingPayload(
		String themePreset,
		String primaryColor,
		String secondaryColor,
		String accentColor,
		String logoUrl,
		String tagline
	) {
		public boolean isEmpty() {
			return isBlank(themePreset)
				&& isBlank(primaryColor)
				&& isBlank(secondaryColor)
				&& isBlank(accentColor)
				&& isBlank(logoUrl)
				&& isBlank(tagline);
		}

		private static boolean isBlank(String s) {
			return s == null || s.isBlank();
		}
	}
}
