package com.discovery.healthcare.provider.dto.response;

import java.util.Map;

public record ProviderDashboardSummaryResponse(
	String tenantId,
	long totalProviders,
	long activeProviders,
	long acceptingNewPatients,
	long telehealthEnabledProviders,
	Map<String, Long> providersBySpecialty
) {
}
