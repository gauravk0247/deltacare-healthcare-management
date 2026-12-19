package com.discovery.healthcare.partner.service;

import com.discovery.healthcare.partner.dto.response.PartnerProviderResponse;
import com.discovery.healthcare.partner.integration.PartnerClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/**
 * Registry that discovers all {@link PartnerClient} beans implemented in this service.
 */
@Service
@RequiredArgsConstructor
public class PartnerRegistryService {

	private final List<PartnerClient> partnerClients;

	public List<PartnerProviderResponse> listProviders() {
		return partnerClients.stream()
			.map(client -> new PartnerProviderResponse(
				client.providerKey(),
				client.displayName(),
				client.category(),
				client.isEnabled()
			))
			.sorted(Comparator.comparing(PartnerProviderResponse::providerKey))
			.toList();
	}
}
