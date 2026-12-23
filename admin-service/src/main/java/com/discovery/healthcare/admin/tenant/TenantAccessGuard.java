package com.discovery.healthcare.admin.tenant;

import com.discovery.healthcare.admin.exception.ForbiddenOperationException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Enforces tenant isolation rules across {@code admin-service} operations:
 * {@code SUPER_ADMIN} may access all tenants, while {@code ADMIN} is strictly limited to their own tenant.
 */
@Component
public class TenantAccessGuard {

	public boolean isSuperAdmin(Authentication authentication) {
		if (authentication == null) {
			return false;
		}
		return authentication.getAuthorities().stream()
			.anyMatch(authority -> "ROLE_SUPER_ADMIN".equals(authority.getAuthority()));
	}

	public void assertCanAccessTenant(String targetTenantCode, Authentication authentication) {
		if (isSuperAdmin(authentication)) {
			return;
		}
		String callerTenant = TenantContext.normalize(TenantContext.getTenantId());
		String normalizedTarget = TenantContext.normalize(targetTenantCode);
		if (!callerTenant.equalsIgnoreCase(normalizedTarget)) {
			throw new ForbiddenOperationException(
				"You are not authorized to access resources belonging to tenant '" + targetTenantCode + "'"
			);
		}
	}

	public String resolveFilterTenantCode(String requestedTenantCode, Authentication authentication) {
		if (isSuperAdmin(authentication)) {
			return (requestedTenantCode == null || requestedTenantCode.isBlank())
				? null
				: TenantContext.normalize(requestedTenantCode);
		}
		String callerTenant = TenantContext.normalize(TenantContext.getTenantId());
		if (requestedTenantCode != null && !requestedTenantCode.isBlank()
			&& !callerTenant.equalsIgnoreCase(TenantContext.normalize(requestedTenantCode))) {
			throw new ForbiddenOperationException(
				"You are not authorized to filter resources for tenant '" + requestedTenantCode + "'"
			);
		}
		return callerTenant;
	}
}
