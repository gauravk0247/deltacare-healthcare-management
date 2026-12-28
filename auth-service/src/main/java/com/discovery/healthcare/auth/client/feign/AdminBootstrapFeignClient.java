package com.discovery.healthcare.auth.client.feign;

import com.discovery.healthcare.auth.client.AdminBootstrapClient;
import com.discovery.healthcare.auth.client.TenantBootstrapResult;
import com.discovery.healthcare.auth.dto.response.ApiResponse;
import com.discovery.healthcare.auth.tenant.TenantContext;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.UUID;

/**
 * OpenFeign client invoking {@code admin-service} to bootstrap white-label branding,
 * auto-generated color panel, and default {@code ADMIN}, {@code PROVIDER}, and {@code PATIENT}
 * portals on tenant onboarding.
 */
@FeignClient(
	name = "admin-service",
	contextId = "adminBootstrapFeignClient",
	url = "${app.services.admin-service-url:}",
	path = "/api/v1/admin/company"
)
public interface AdminBootstrapFeignClient {

	@PostMapping("/{tenantId}/bootstrap")
	ApiResponse<TenantBootstrapResult> bootstrapTenant(
		@PathVariable("tenantId") UUID tenantId,
		@RequestHeader(TenantContext.TENANT_HEADER) String tenantCode,
		@RequestBody(required = false) AdminBootstrapClient.BootstrapBrandingPayload payload
	);
}
