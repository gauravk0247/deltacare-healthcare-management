package com.discovery.healthcare.admin.service;

import com.discovery.healthcare.admin.dto.request.CreateFacilityRequest;
import com.discovery.healthcare.admin.dto.request.UpdateFacilityRequest;
import com.discovery.healthcare.admin.dto.response.FacilityResponse;
import com.discovery.healthcare.admin.dto.response.PageResponse;
import com.discovery.healthcare.admin.entity.FacilityType;
import org.springframework.security.core.Authentication;

import java.util.UUID;

public interface TenantFacilityService {

	FacilityResponse createFacility(UUID tenantId, CreateFacilityRequest request, Authentication authentication);

	PageResponse<FacilityResponse> listFacilities(
		UUID tenantId,
		Boolean active,
		FacilityType facilityType,
		String search,
		boolean includeDeleted,
		int page,
		int size,
		String sortBy,
		String sortDir,
		Authentication authentication
	);

	FacilityResponse getFacilityById(UUID tenantId, UUID facilityId, Authentication authentication);

	FacilityResponse updateFacility(
		UUID tenantId,
		UUID facilityId,
		UpdateFacilityRequest request,
		Authentication authentication
	);

	FacilityResponse updateFacilityStatus(
		UUID tenantId,
		UUID facilityId,
		boolean enabled,
		Authentication authentication
	);

	void deleteFacility(UUID tenantId, UUID facilityId, Authentication authentication);
}
