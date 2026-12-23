package com.discovery.healthcare.admin.service.impl;

import com.discovery.healthcare.admin.config.CacheConfig;
import com.discovery.healthcare.admin.dto.request.CreateFacilityRequest;
import com.discovery.healthcare.admin.dto.request.UpdateFacilityRequest;
import com.discovery.healthcare.admin.dto.response.FacilityResponse;
import com.discovery.healthcare.admin.dto.response.PageResponse;
import com.discovery.healthcare.admin.entity.FacilityType;
import com.discovery.healthcare.admin.entity.TenantFacility;
import com.discovery.healthcare.admin.entity.TenantRecord;
import com.discovery.healthcare.admin.exception.DuplicateResourceException;
import com.discovery.healthcare.admin.exception.ResourceNotFoundException;
import com.discovery.healthcare.admin.mapper.TenantFacilityMapper;
import com.discovery.healthcare.admin.repository.TenantFacilityRepository;
import com.discovery.healthcare.admin.repository.TenantRecordRepository;
import com.discovery.healthcare.admin.service.TenantFacilityService;
import com.discovery.healthcare.admin.tenant.TenantAccessGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantFacilityServiceImpl implements TenantFacilityService {

	private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
		"createdAt", "updatedAt", "facilityName", "facilityCode", "facilityType", "city", "stateCode"
	);

	private final TenantFacilityRepository facilityRepository;
	private final TenantRecordRepository tenantRecordRepository;
	private final TenantFacilityMapper facilityMapper;
	private final TenantAccessGuard tenantAccessGuard;
	private final CacheManager cacheManager;

	@Override
	@Transactional
	public FacilityResponse createFacility(
		UUID tenantId,
		CreateFacilityRequest request,
		Authentication authentication
	) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		String facilityCode = request.facilityCode().trim();
		if (facilityRepository.existsByTenantIdAndFacilityCodeIgnoreCase(tenantId, facilityCode)) {
			throw new DuplicateResourceException(
				"Facility code '" + facilityCode + "' already exists for tenant " + tenant.getTenantCode()
			);
		}

		TenantFacility saved = facilityRepository.save(facilityMapper.toEntity(request, tenant));
		evictDashboardCache();
		return facilityMapper.toDto(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<FacilityResponse> listFacilities(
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
	) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		Pageable pageable = buildPageable(page, size, sortBy, sortDir);
		String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();

		Page<TenantFacility> facilities = facilityRepository.searchFacilities(
			tenantId, includeDeleted, active, facilityType, normalizedSearch, pageable
		);
		return PageResponse.from(facilities.map(facilityMapper::toDto));
	}

	@Override
	@Transactional(readOnly = true)
	public FacilityResponse getFacilityById(UUID tenantId, UUID facilityId, Authentication authentication) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		TenantFacility facility = facilityRepository.findByIdAndTenantIdAndDeletedFalse(facilityId, tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Facility not found for id: " + facilityId));
		return facilityMapper.toDto(facility);
	}

	@Override
	@Transactional
	public FacilityResponse updateFacility(
		UUID tenantId,
		UUID facilityId,
		UpdateFacilityRequest request,
		Authentication authentication
	) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		TenantFacility facility = facilityRepository.findByIdAndTenantIdAndDeletedFalse(facilityId, tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Facility not found for id: " + facilityId));

		facilityMapper.updateEntity(facility, request);
		TenantFacility saved = facilityRepository.save(facility);
		evictDashboardCache();
		return facilityMapper.toDto(saved);
	}

	@Override
	@Transactional
	public FacilityResponse updateFacilityStatus(
		UUID tenantId,
		UUID facilityId,
		boolean enabled,
		Authentication authentication
	) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		TenantFacility facility = facilityRepository.findByIdAndTenantIdAndDeletedFalse(facilityId, tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Facility not found for id: " + facilityId));

		facility.setActive(enabled);
		TenantFacility saved = facilityRepository.save(facility);
		evictDashboardCache();
		return facilityMapper.toDto(saved);
	}

	@Override
	@Transactional
	public void deleteFacility(UUID tenantId, UUID facilityId, Authentication authentication) {
		TenantRecord tenant = findTenant(tenantId);
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);

		TenantFacility facility = facilityRepository.findByIdAndTenantIdAndDeletedFalse(facilityId, tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Facility not found for id: " + facilityId));

		facility.setDeleted(true);
		facility.setActive(false);
		facility.setDeletedAt(Instant.now());
		facilityRepository.save(facility);
		evictDashboardCache();
	}

	private TenantRecord findTenant(UUID tenantId) {
		return tenantRecordRepository.findById(tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found for id: " + tenantId));
	}

	private void evictDashboardCache() {
		Cache cache = cacheManager.getCache(CacheConfig.CACHE_DASHBOARD_SUMMARY);
		if (cache != null) {
			cache.clear();
		}
	}

	private Pageable buildPageable(int page, int size, String sortBy, String sortDir) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 100);
		String safeSortBy = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
		Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
		return PageRequest.of(safePage, safeSize, Sort.by(direction, safeSortBy));
	}
}
