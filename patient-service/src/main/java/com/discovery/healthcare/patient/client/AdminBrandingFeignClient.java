package com.discovery.healthcare.patient.client;

import com.discovery.healthcare.patient.dto.response.ApiResponse;
import com.discovery.healthcare.patient.dto.response.PortalBrandingInfo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(
	name = "admin-service",
	contextId = "patientAdminBrandingClient",
	url = "${app.services.admin-service-url:}",
	path = "/api/v1/public/branding"
)
public interface AdminBrandingFeignClient {

	@GetMapping("/resolve-portal")
	ApiResponse<PortalBrandingInfo> resolvePortal(
		@RequestParam("portalType") String portalType,
		@RequestParam(value = "tenantCode", required = false) String tenantCode
	);
}
