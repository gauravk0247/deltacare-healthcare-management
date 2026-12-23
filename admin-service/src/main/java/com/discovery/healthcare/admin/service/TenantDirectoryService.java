package com.discovery.healthcare.admin.service;

import com.discovery.healthcare.admin.dto.response.DashboardSummaryResponse;
import com.discovery.healthcare.admin.dto.response.PageResponse;
import com.discovery.healthcare.admin.dto.response.TenantOverviewResponse;
import com.discovery.healthcare.admin.dto.response.TenantSummaryResponse;
import org.springframework.security.core.Authentication;

import java.util.UUID;

public interface TenantDirectoryService {

	PageResponse<TenantSummaryResponse> listTenants(
		Boolean active,
		String search,
		boolean includePlatform,
		int page,
		int size,
		String sortBy,
		String sortDir,
		Authentication authentication
	);

	TenantOverviewResponse getTenantOverview(UUID tenantId, Authentication authentication);

	TenantOverviewResponse getTenantOverviewByCode(String tenantCode, Authentication authentication);

	DashboardSummaryResponse getDashboardSummary();
}
