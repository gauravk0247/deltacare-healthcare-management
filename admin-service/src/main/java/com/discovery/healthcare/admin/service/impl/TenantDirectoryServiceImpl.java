package com.discovery.healthcare.admin.service.impl;

import com.discovery.healthcare.admin.config.CacheConfig;
import com.discovery.healthcare.admin.dto.response.DashboardSummaryResponse;
import com.discovery.healthcare.admin.dto.response.MigrationHistoryResponse;
import com.discovery.healthcare.admin.dto.response.PageResponse;
import com.discovery.healthcare.admin.dto.response.TenantBrandingResponse;
import com.discovery.healthcare.admin.dto.response.TenantOverviewResponse;
import com.discovery.healthcare.admin.dto.response.TenantPortalConfigResponse;
import com.discovery.healthcare.admin.dto.response.TenantSummaryResponse;
import com.discovery.healthcare.admin.entity.MigrationStatus;
import com.discovery.healthcare.admin.entity.PortalType;
import com.discovery.healthcare.admin.entity.TenantBranding;
import com.discovery.healthcare.admin.entity.TenantMigrationHistory;
import com.discovery.healthcare.admin.entity.TenantRecord;
import com.discovery.healthcare.admin.exception.ResourceNotFoundException;
import com.discovery.healthcare.admin.mapper.MigrationHistoryMapper;
import com.discovery.healthcare.admin.mapper.TenantBrandingMapper;
import com.discovery.healthcare.admin.mapper.TenantOverviewMapper;
import com.discovery.healthcare.admin.mapper.TenantPortalConfigMapper;
import com.discovery.healthcare.admin.repository.TenantBrandingRepository;
import com.discovery.healthcare.admin.repository.TenantFacilityRepository;
import com.discovery.healthcare.admin.repository.TenantMigrationHistoryRepository;
import com.discovery.healthcare.admin.repository.TenantPortalConfigRepository;
import com.discovery.healthcare.admin.repository.TenantRecordRepository;
import com.discovery.healthcare.admin.service.TenantDirectoryService;
import com.discovery.healthcare.admin.tenant.TenantAccessGuard;
import com.discovery.healthcare.admin.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TenantDirectoryServiceImpl implements TenantDirectoryService {

	private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
		"createdAt", "updatedAt", "organizationName", "tenantCode", "domain"
	);

	private final TenantRecordRepository tenantRecordRepository;
	private final TenantBrandingRepository brandingRepository;
	private final TenantPortalConfigRepository portalConfigRepository;
	private final TenantFacilityRepository facilityRepository;
	private final TenantMigrationHistoryRepository migrationHistoryRepository;
	private final TenantBrandingMapper brandingMapper;
	private final TenantPortalConfigMapper portalConfigMapper;
	private final MigrationHistoryMapper migrationHistoryMapper;
	private final TenantOverviewMapper overviewMapper;
	private final TenantAccessGuard tenantAccessGuard;

	@Override
	@Transactional(readOnly = true)
	public PageResponse<TenantSummaryResponse> listTenants(
		Boolean active,
		String search,
		boolean includePlatform,
		int page,
		int size,
		String sortBy,
		String sortDir,
		Authentication authentication
	) {
		String scopedTenantCode = tenantAccessGuard.resolveFilterTenantCode(null, authentication);
		boolean allowPlatform = includePlatform && tenantAccessGuard.isSuperAdmin(authentication);
		Pageable pageable = buildPageable(page, size, sortBy, sortDir);
		String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();

		Page<TenantRecord> tenantPage = tenantRecordRepository.searchTenants(
			allowPlatform, active, scopedTenantCode, normalizedSearch, pageable
		);

		List<UUID> tenantIds = tenantPage.getContent().stream().map(TenantRecord::getId).toList();
		if (tenantIds.isEmpty()) {
			return PageResponse.from(tenantPage.map(t -> overviewMapper.toSummaryDto(t, null, 0L, 0L, null)));
		}

		// Batch-load related metadata in single queries per table (no N+1).
		Map<UUID, TenantBranding> brandingByTenant = brandingRepository.findAllByTenantIdIn(tenantIds)
			.stream()
			.collect(Collectors.toMap(TenantBranding::getTenantId, Function.identity()));

		Map<UUID, Long> portalCounts = toCountMap(portalConfigRepository.countEnabledByTenantIds(tenantIds));
		Map<UUID, Long> facilityCounts = toCountMap(facilityRepository.countActiveOrInactiveByTenantIds(tenantIds));

		Map<UUID, TenantMigrationHistory> latestMigrations = new HashMap<>();
		for (TenantMigrationHistory history : migrationHistoryRepository.findLatestByTenantIds(tenantIds)) {
			latestMigrations.putIfAbsent(history.getTenantId(), history);
		}

		Page<TenantSummaryResponse> dtoPage = tenantPage.map(tenant -> overviewMapper.toSummaryDto(
			tenant,
			brandingByTenant.get(tenant.getId()),
			portalCounts.getOrDefault(tenant.getId(), 0L),
			facilityCounts.getOrDefault(tenant.getId(), 0L),
			latestMigrations.get(tenant.getId())
		));

		return PageResponse.from(dtoPage);
	}

	@Override
	@Transactional(readOnly = true)
	public TenantOverviewResponse getTenantOverview(UUID tenantId, Authentication authentication) {
		TenantRecord tenant = tenantRecordRepository.findById(tenantId)
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found for id: " + tenantId));
		return buildOverview(tenant, authentication);
	}

	@Override
	@Transactional(readOnly = true)
	public TenantOverviewResponse getTenantOverviewByCode(String tenantCode, Authentication authentication) {
		TenantRecord tenant = tenantRecordRepository.findByTenantCodeIgnoreCase(tenantCode.trim())
			.orElseThrow(() -> new ResourceNotFoundException("Tenant not found for code: " + tenantCode));
		return buildOverview(tenant, authentication);
	}

	@Override
	@Transactional(readOnly = true)
	@Cacheable(cacheNames = CacheConfig.CACHE_DASHBOARD_SUMMARY, key = "'platform'")
	public DashboardSummaryResponse getDashboardSummary() {
		String platform = TenantContext.PLATFORM_TENANT_ID;
		long totalTenants = tenantRecordRepository.countByTenantCodeNotIgnoreCase(platform);
		long activeTenants = tenantRecordRepository.countByActiveTrueAndTenantCodeNotIgnoreCase(platform);
		long inactiveTenants = tenantRecordRepository.countByActiveFalseAndTenantCodeNotIgnoreCase(platform);
		long brandedTenants = brandingRepository.countByActiveTrue();
		long totalFacilities = facilityRepository.countByDeletedFalse();
		long activeFacilities = facilityRepository.countByActiveTrueAndDeletedFalse();

		Map<PortalType, Long> portalCounts = new EnumMap<>(PortalType.class);
		for (PortalType type : PortalType.values()) {
			portalCounts.put(type, 0L);
		}
		for (Object[] row : portalConfigRepository.countEnabledGroupedByPortalType()) {
			portalCounts.put((PortalType) row[0], ((Number) row[1]).longValue());
		}
		Map<String, Long> enabledPortalsByType = new LinkedHashMap<>();
		portalCounts.forEach((k, v) -> enabledPortalsByType.put(k.name(), v));

		long successfulMigrations = migrationHistoryRepository.countByStatus(MigrationStatus.SUCCESS);
		long upToDateMigrations = migrationHistoryRepository.countByStatus(MigrationStatus.UP_TO_DATE);
		long failedMigrations = migrationHistoryRepository.countByStatus(MigrationStatus.FAILED);

		return new DashboardSummaryResponse(
			totalTenants,
			activeTenants,
			inactiveTenants,
			brandedTenants,
			totalFacilities,
			activeFacilities,
			enabledPortalsByType,
			successfulMigrations,
			upToDateMigrations,
			failedMigrations
		);
	}

	private TenantOverviewResponse buildOverview(TenantRecord tenant, Authentication authentication) {
		tenantAccessGuard.assertCanAccessTenant(tenant.getTenantCode(), authentication);
		UUID tenantId = tenant.getId();

		TenantBrandingResponse branding = brandingRepository.findByTenantId(tenantId)
			.map(brandingMapper::toDto)
			.orElse(null);

		List<TenantPortalConfigResponse> portals = portalConfigRepository
			.findAllByTenantIdOrderByPortalTypeAsc(tenantId)
			.stream()
			.map(portalConfigMapper::toDto)
			.toList();

		long facilityCount = facilityRepository.countByTenantIdAndDeletedFalse(tenantId);
		long activeFacilityCount = facilityRepository.countByTenantIdAndActiveTrueAndDeletedFalse(tenantId);

		MigrationHistoryResponse latestMigration = migrationHistoryRepository
			.findFirstByTenantIdOrderByExecutedAtDesc(tenantId)
			.map(migrationHistoryMapper::toDto)
			.orElse(null);

		return overviewMapper.toOverviewDto(
			tenant, facilityCount, activeFacilityCount, branding, portals, latestMigration
		);
	}

	private Map<UUID, Long> toCountMap(List<Object[]> rows) {
		Map<UUID, Long> map = new HashMap<>();
		for (Object[] row : rows) {
			map.put((UUID) row[0], ((Number) row[1]).longValue());
		}
		return map;
	}

	private Pageable buildPageable(int page, int size, String sortBy, String sortDir) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 100);
		String safeSortBy = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
		Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
		return PageRequest.of(safePage, safeSize, Sort.by(direction, safeSortBy));
	}
}
