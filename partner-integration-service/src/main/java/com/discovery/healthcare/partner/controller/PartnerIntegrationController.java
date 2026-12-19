package com.discovery.healthcare.partner.controller;

import com.discovery.healthcare.partner.dto.response.ApiResponse;
import com.discovery.healthcare.partner.dto.response.PartnerProviderResponse;
import com.discovery.healthcare.partner.service.PartnerRegistryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes discovery metadata for all registered 3rd-party partner integrations.
 */
@RestController
@RequestMapping("/api/v1/integrations")
@RequiredArgsConstructor
public class PartnerIntegrationController {

	private final PartnerRegistryService partnerRegistryService;

	@GetMapping("/providers")
	public ResponseEntity<ApiResponse<List<PartnerProviderResponse>>> listProviders() {
		return ResponseEntity.ok(ApiResponse.ok("Registered partner integrations", partnerRegistryService.listProviders()));
	}
}
