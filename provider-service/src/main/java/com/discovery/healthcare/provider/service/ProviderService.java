package com.discovery.healthcare.provider.service;

import com.discovery.healthcare.provider.dto.request.AvailabilitySlotRequest;
import com.discovery.healthcare.provider.dto.request.CreateProviderRequest;
import com.discovery.healthcare.provider.dto.request.UpdateProviderRequest;
import com.discovery.healthcare.provider.dto.response.AvailabilitySlotResponse;
import com.discovery.healthcare.provider.dto.response.InviteActionResponse;
import com.discovery.healthcare.provider.dto.response.PageResponse;
import com.discovery.healthcare.provider.dto.response.ProviderDashboardSummaryResponse;
import com.discovery.healthcare.provider.dto.response.ProviderPortalContextResponse;
import com.discovery.healthcare.provider.dto.response.ProviderResponse;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

public interface ProviderService {

	ProviderResponse createProvider(CreateProviderRequest request, Authentication authentication);

	PageResponse<ProviderResponse> listProviders(
		String tenantId,
		Boolean active,
		Boolean acceptingNewPatients,
		UUID facilityId,
		String specialty,
		String search,
		boolean includeDeleted,
		int page,
		int size,
		String sortBy,
		String sortDir,
		Authentication authentication
	);

	PageResponse<ProviderResponse> listPublicProviders(
		String tenantCode,
		String specialty,
		UUID facilityId,
		Boolean telehealthEnabled,
		String search,
		int page,
		int size
	);

	ProviderResponse getProviderById(UUID id, String tenantId, Authentication authentication);

	ProviderResponse getMyProfile(Authentication authentication);

	ProviderResponse updateMyProfile(UpdateProviderRequest request, Authentication authentication);

	ProviderResponse updateProvider(UUID id, UpdateProviderRequest request, String tenantId, Authentication authentication);

	ProviderResponse updateStatus(UUID id, boolean enabled, String tenantId, Authentication authentication);

	InviteActionResponse resendProviderInvite(UUID id, String tenantId, Authentication authentication);

	void deleteProvider(UUID id, String tenantId, Authentication authentication);

	List<AvailabilitySlotResponse> getAvailability(UUID providerId, String tenantId, Authentication authentication);

	List<AvailabilitySlotResponse> replaceAvailability(
		UUID providerId,
		List<AvailabilitySlotRequest> slots,
		String tenantId,
		Authentication authentication
	);

	void deleteAvailabilitySlot(UUID providerId, UUID slotId, String tenantId, Authentication authentication);

	ProviderDashboardSummaryResponse getDashboardSummary(String tenantId, Authentication authentication);

	ProviderPortalContextResponse getPortalContext(String tenantId, Authentication authentication);
}
