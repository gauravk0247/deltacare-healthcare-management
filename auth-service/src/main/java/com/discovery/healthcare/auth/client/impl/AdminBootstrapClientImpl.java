package com.discovery.healthcare.auth.client.impl;

import com.discovery.healthcare.auth.client.AdminBootstrapClient;
import com.discovery.healthcare.auth.client.TenantBootstrapResult;
import com.discovery.healthcare.auth.client.feign.AdminBootstrapFeignClient;
import com.discovery.healthcare.auth.client.feign.AdminPublicBrandingFeignClient;
import com.discovery.healthcare.auth.dto.response.ApiResponse;
import com.discovery.healthcare.auth.entity.PortalType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * OpenFeign-backed client for bootstrapping and querying tenant white-label portal settings
 * and color panels from {@code admin-service}. Gracefully degrades if {@code admin-service}
 * is temporarily unreachable.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrapClientImpl implements AdminBootstrapClient {

	private final AdminBootstrapFeignClient bootstrapFeignClient;
	private final AdminPublicBrandingFeignClient publicBrandingFeignClient;

	@Override
	public TenantBootstrapResult bootstrapTenant(
		UUID tenantId,
		String tenantCode,
		BootstrapBrandingPayload branding
	) {
		try {
			BootstrapBrandingPayload body = (branding != null && !branding.isEmpty()) ? branding : null;
			ApiResponse<TenantBootstrapResult> response = bootstrapFeignClient.bootstrapTenant(tenantId, tenantCode, body);
			if (response == null || response.data() == null) {
				String message = "Empty response from admin-service while bootstrapping white-label portals for tenant: " + tenantCode;
				log.warn(message);
				return new TenantBootstrapResult(tenantId, tenantCode, false, null, List.of(), message);
			}
			TenantBootstrapResult result = response.data();
			log.info(
				"Bootstrapped white-label branding/portals for tenant '{}' (brandingCreated={}, portalCount={})",
				tenantCode, result.brandingCreated(), result.portals() != null ? result.portals().size() : 0
			);
			return result;
		} catch (RuntimeException ex) {
			log.error("Failed to bootstrap white-label portals for tenant '{}': {}", tenantCode, ex.getMessage());
			return new TenantBootstrapResult(tenantId, tenantCode, false, null, List.of(), ex.getMessage());
		}
	}

	@Override
	public Optional<AdminPublicBrandingFeignClient.PortalBrandingSnapshot> resolvePortal(
		PortalType portalType,
		String tenantCode
	) {
		try {
			ApiResponse<AdminPublicBrandingFeignClient.PortalBrandingSnapshot> response =
				publicBrandingFeignClient.resolvePortal(portalType, null, tenantCode);
			if (response == null || response.data() == null) {
				return Optional.empty();
			}
			return Optional.of(response.data());
		} catch (RuntimeException ex) {
			log.warn("Could not fetch portal branding for tenant '{}' portal {}: {}", tenantCode, portalType, ex.getMessage());
			return Optional.empty();
		}
	}
}
