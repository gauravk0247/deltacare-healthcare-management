package com.discovery.healthcare.provider.tenant;

/**
 * Thread-local holder for the active tenant identifier ({@code tenant_code}) during a request.
 */
public final class TenantContext {

	public static final String PLATFORM_TENANT_ID = "PLATFORM";
	public static final String TENANT_HEADER = "X-Tenant-ID";

	private static final ThreadLocal<String> CURRENT_TENANT = new ThreadLocal<>();

	private TenantContext() {
	}

	public static String getTenantId() {
		String tenantId = CURRENT_TENANT.get();
		return (tenantId == null || tenantId.isBlank()) ? PLATFORM_TENANT_ID : tenantId;
	}

	public static void setTenantId(String tenantId) {
		CURRENT_TENANT.set(normalize(tenantId));
	}

	public static void clear() {
		CURRENT_TENANT.remove();
	}

	public static String normalize(String raw) {
		if (raw == null || raw.isBlank()) {
			return PLATFORM_TENANT_ID;
		}
		String trimmed = raw.trim();
		if (PLATFORM_TENANT_ID.equalsIgnoreCase(trimmed)) {
			return PLATFORM_TENANT_ID;
		}
		return trimmed.toLowerCase();
	}

	public static <T> T executeInTenant(String tenantId, java.util.function.Supplier<T> supplier) {
		String previous = CURRENT_TENANT.get();
		try {
			setTenantId(tenantId);
			return supplier.get();
		} finally {
			if (previous == null) {
				clear();
			} else {
				CURRENT_TENANT.set(previous);
			}
		}
	}
}
