package com.discovery.healthcare.admin.controller;

import com.discovery.healthcare.admin.dto.response.ApiResponse;
import com.discovery.healthcare.admin.dto.response.DashboardSummaryResponse;
import com.discovery.healthcare.admin.service.TenantDirectoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * SuperAdmin platform dashboard endpoint returning cached aggregate KPIs.
 */
@RestController
@RequestMapping("/api/v1/admin/dashboard")
@PreAuthorize("hasRole('SUPER_ADMIN')")
@RequiredArgsConstructor
public class DashboardController {

	private final TenantDirectoryService tenantDirectoryService;

	@GetMapping("/summary")
	public ResponseEntity<ApiResponse<DashboardSummaryResponse>> getSummary() {
		DashboardSummaryResponse summary = tenantDirectoryService.getDashboardSummary();
		return ResponseEntity.ok(ApiResponse.ok("Platform dashboard summary fetched", summary));
	}
}
