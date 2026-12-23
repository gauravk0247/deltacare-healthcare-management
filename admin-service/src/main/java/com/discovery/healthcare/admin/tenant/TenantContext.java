package com.discovery.healthcare.admin.tenant;

import java.util.Locale;

/**
 * Thread-local holder for the current request's tenant code.
 */
public final class TenantContext {

	public static final String TENANT_HEADER = "X-Tenant-ID";
	public static final String PLATFORM_TENANT_ID = "PLATFORM";

	private static final ThreadLocal<String> CURRENT_TENANT = new ThreadLocal<>();

	private TenantContext() {
	}

	public static void setTenantId(String tenantId) {
		CURRENT_TENANT.set(normalize(tenantId));
	}

	public static String getTenantId() {
		String value = CURRENT_TENANT.get();
		return (value == null || value.isBlank()) ? PLATFORM_TENANT_ID : value;
	}

	public static void clear() {
		CURRENT_TENANT.remove();
	}

	public static String normalize(String tenantId) {
		if (tenantId == null || tenantId.isBlank()) {
			return PLATFORM_TENANT_ID;
		}
		String trimmed = tenantId.trim();
		if (PLATFORM_TENANT_ID.equalsIgnoreCase(trimmed)) {
			return PLATFORM_TENANT_ID;
		}
		return trimmed.toLowerCase(Locale.ROOT);
	}
}
