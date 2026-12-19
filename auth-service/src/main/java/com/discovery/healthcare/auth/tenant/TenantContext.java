package com.discovery.healthcare.auth.tenant;

import java.util.function.Supplier;

/**
 * Thread-local holder for the active tenant identifier.
 * Defaults to {@link #PLATFORM_TENANT_ID} for platform-level operations (e.g., SUPER_ADMIN).
 */
public final class TenantContext {

	public static final String PLATFORM_TENANT_ID = "PLATFORM";
	public static final String TENANT_HEADER = "X-Tenant-ID";

	private static final ThreadLocal<String> CURRENT_TENANT = new ThreadLocal<>();

	private TenantContext() {
	}

	public static void setTenantId(String tenantId) {
		if (tenantId == null || tenantId.isBlank()) {
			CURRENT_TENANT.remove();
			return;
		}
		CURRENT_TENANT.set(normalize(tenantId));
	}

	public static String getTenantId() {
		String tenant = CURRENT_TENANT.get();
		return (tenant == null || tenant.isBlank()) ? PLATFORM_TENANT_ID : tenant;
	}

	public static boolean hasExplicitTenant() {
		String tenant = CURRENT_TENANT.get();
		return tenant != null && !tenant.isBlank() && !PLATFORM_TENANT_ID.equals(tenant);
	}

	public static void clear() {
		CURRENT_TENANT.remove();
	}

	public static <T> T executeInTenant(String tenantId, Supplier<T> action) {
		String previous = CURRENT_TENANT.get();
		try {
			setTenantId(tenantId);
			return action.get();
		} finally {
			if (previous == null) {
				CURRENT_TENANT.remove();
			} else {
				CURRENT_TENANT.set(previous);
			}
		}
	}

	public static void runInTenant(String tenantId, Runnable action) {
		executeInTenant(tenantId, () -> {
			action.run();
			return null;
		});
	}

	public static String normalize(String tenantId) {
		String trimmed = tenantId.trim();
		return PLATFORM_TENANT_ID.equalsIgnoreCase(trimmed) ? PLATFORM_TENANT_ID : trimmed.toLowerCase();
	}
}
