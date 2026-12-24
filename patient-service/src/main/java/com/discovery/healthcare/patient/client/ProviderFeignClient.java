package com.discovery.healthcare.patient.client;

import com.discovery.healthcare.patient.dto.response.ApiResponse;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@FeignClient(
	name = "provider-service",
	contextId = "patientProviderLookupClient",
	url = "${app.services.provider-service-url:}",
	path = "/api/v1/providers"
)
public interface ProviderFeignClient {

	@GetMapping("/{id}")
	ApiResponse<ProviderSummary> getProviderById(
		@PathVariable("id") UUID id,
		@RequestParam(value = "tenantId", required = false) String tenantId
	);

	@JsonIgnoreProperties(ignoreUnknown = true)
	record ProviderSummary(
		UUID id,
		String tenantId,
		String fullName,
		String specialty,
		boolean active
	) {
	}
}
