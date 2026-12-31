package com.discovery.healthcare.provider.client;

import com.discovery.healthcare.provider.dto.response.ApiResponse;
import com.discovery.healthcare.provider.dto.response.InviteActionResponse;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@FeignClient(
	name = "auth-service",
	contextId = "providerAuthUserClient",
	url = "${app.services.auth-service-url:}",
	path = "/api/v1/admin/users"
)
public interface AuthUserFeignClient {

	@PostMapping
	ApiResponse<AuthUserSummary> createUser(@RequestBody CreateAuthUserPayload request);

	@PostMapping("/{id}/resend-invite")
	ApiResponse<InviteActionResponse> resendInvite(
		@PathVariable("id") UUID id,
		@RequestParam(value = "tenantId", required = false) String tenantId
	);

	record CreateAuthUserPayload(
		String username,
		String email,
		String password,
		String fullName,
		String role,
		String tenantId,
		Boolean sendInviteEmail
	) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record AuthUserSummary(
		UUID id,
		String tenantId,
		String username,
		String email,
		String role,
		Boolean passwordSet,
		Boolean emailVerified
	) {
		public AuthUserSummary(UUID id, String tenantId, String username, String email, String role) {
			this(id, tenantId, username, email, role, true, true);
		}
	}
}
