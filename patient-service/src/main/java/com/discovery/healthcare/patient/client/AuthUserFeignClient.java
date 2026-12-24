package com.discovery.healthcare.patient.client;

import com.discovery.healthcare.patient.dto.response.ApiResponse;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.UUID;

@FeignClient(
	name = "auth-service",
	contextId = "patientAuthUserClient",
	url = "${app.services.auth-service-url:}",
	path = "/api/v1/admin/users"
)
public interface AuthUserFeignClient {

	@PostMapping
	ApiResponse<AuthUserSummary> createUser(@RequestBody CreateAuthUserPayload request);

	record CreateAuthUserPayload(
		String username,
		String email,
		String password,
		String fullName,
		String role,
		String tenantId
	) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record AuthUserSummary(
		UUID id,
		String tenantId,
		String username,
		String email,
		String role
	) {
	}
}
