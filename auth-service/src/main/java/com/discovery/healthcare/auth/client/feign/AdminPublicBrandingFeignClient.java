package com.discovery.healthcare.auth.client.feign;

import com.discovery.healthcare.auth.client.TenantBootstrapResult;
import com.discovery.healthcare.auth.dto.response.ApiResponse;
import com.discovery.healthcare.auth.entity.PortalType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * OpenFeign client calling {@code admin-service} public branding endpoint to verify
 * portal status and self-registration settings prior to login/signup.
 */
@FeignClient(
	name = "admin-service",
	contextId = "adminPublicBrandingFeignClient",
	url = "${app.services.admin-service-url:}",
	path = "/api/v1/public/branding"
)
public interface AdminPublicBrandingFeignClient {

	@GetMapping("/resolve-portal")
	ApiResponse<PortalBrandingSnapshot> resolvePortal(
		@RequestParam("portalType") PortalType portalType,
		@RequestParam(value = "domain", required = false) String domain,
		@RequestParam(value = "tenantCode", required = false) String tenantCode
	);

	@JsonIgnoreProperties(ignoreUnknown = true)
	record PortalBrandingSnapshot(
		String tenantCode,
		String portalType,
		boolean portalEnabled,
		String companyDisplayName,
		String portalTitle,
		String portalUrl,
		TenantBootstrapResult.PortalSummary portal
	) {
	}
}
