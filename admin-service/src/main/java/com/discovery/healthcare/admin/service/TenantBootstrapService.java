package com.discovery.healthcare.admin.service;

import com.discovery.healthcare.admin.dto.request.TenantBootstrapRequest;
import com.discovery.healthcare.admin.dto.response.TenantBootstrapResponse;
import org.springframework.security.core.Authentication;

import java.util.UUID;

/**
 * Idempotently provisions default white-label branding, generated color panel, and
 * {@code ADMIN}, {@code PROVIDER}, and {@code PATIENT} portal configurations for a newly
 * onboarded hospital tenant.
 */
public interface TenantBootstrapService {

	TenantBootstrapResponse bootstrapTenant(
		UUID tenantId,
		TenantBootstrapRequest request,
		Authentication authentication
	);
}
