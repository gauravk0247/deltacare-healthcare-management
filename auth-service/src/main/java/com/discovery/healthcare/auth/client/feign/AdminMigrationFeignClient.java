package com.discovery.healthcare.auth.client.feign;

import com.discovery.healthcare.auth.client.TenantSchemaProvisionResult;
import com.discovery.healthcare.auth.dto.response.ApiResponse;
import com.discovery.healthcare.auth.tenant.TenantContext;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

/**
 * OpenFeign client for invoking {@code admin-service} Liquibase migrations via Eureka discovery.
 * Set {@code app.services.admin-service-url} only when bypassing Eureka with a direct base URL.
 */
@FeignClient(
	name = "admin-service",
	url = "${app.services.admin-service-url:}",
	path = "/api/v1/admin/migrations"
)
public interface AdminMigrationFeignClient {

	@PostMapping("/tenants/{tenantId}/apply")
	ApiResponse<TenantSchemaProvisionResult> applyForTenant(
		@PathVariable("tenantId") UUID tenantId,
		@RequestParam(value = "force", defaultValue = "false") boolean force,
		@RequestHeader(TenantContext.TENANT_HEADER) String tenantCode
	);
}
