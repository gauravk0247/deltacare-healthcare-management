package com.discovery.healthcare.provider.dto.response;

public record ProviderPortalContextResponse(
	String tenantId,
	String username,
	PortalBrandingInfo branding,
	ProviderResponse profile,
	ProviderDashboardSummaryResponse summary
) {
}
