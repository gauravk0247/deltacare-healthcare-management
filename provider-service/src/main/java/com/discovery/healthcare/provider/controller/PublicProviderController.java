package com.discovery.healthcare.provider.controller;

import com.discovery.healthcare.provider.dto.response.ApiResponse;
import com.discovery.healthcare.provider.dto.response.PageResponse;
import com.discovery.healthcare.provider.dto.response.ProviderResponse;
import com.discovery.healthcare.provider.service.ProviderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Unauthenticated white-label provider directory for patient portals prior to login.
 */
@RestController
@RequestMapping("/api/v1/public/providers")
@RequiredArgsConstructor
public class PublicProviderController {

	private final ProviderService providerService;

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<ProviderResponse>>> listPublicProviders(
		@RequestParam String tenantCode,
		@RequestParam(required = false) String specialty,
		@RequestParam(required = false) UUID facilityId,
		@RequestParam(required = false) Boolean telehealthEnabled,
		@RequestParam(required = false) String search,
		@RequestParam(defaultValue = "0") int page,
		@RequestParam(defaultValue = "20") int size
	) {
		PageResponse<ProviderResponse> result = providerService.listPublicProviders(
			tenantCode, specialty, facilityId, telehealthEnabled, search, page, size
		);
		return ResponseEntity.ok(ApiResponse.ok("Public providers fetched", result));
	}
}
