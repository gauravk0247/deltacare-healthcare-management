package com.discovery.healthcare.partner.dto.response;

import com.discovery.healthcare.partner.integration.PartnerCategory;

/**
 * Metadata describing a registered 3rd-party partner integration adapter.
 */
public record PartnerProviderResponse(
	String providerKey,
	String displayName,
	PartnerCategory category,
	boolean enabled
) {
}
