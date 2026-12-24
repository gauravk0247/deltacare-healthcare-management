package com.discovery.healthcare.provider.tenant;

import com.discovery.healthcare.provider.exception.ForbiddenOperationException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Enforces tenant isolation rules: {@code SUPER_ADMIN} may explicitly specify any tenant;
 * all other roles are strictly bound to their JWT {@code tenant_id}.
 */
@Component
public class TenantAccessGuard {

	public boolean isSuperAdmin(Authentication authentication) {
		return hasRole(authentication, "ROLE_SUPER_ADMIN");
	}

	public boolean isAdminOrSuperAdmin(Authentication authentication) {
		return isSuperAdmin(authentication) || hasRole(authentication, "ROLE_ADMIN");
	}

	public boolean hasRole(Authentication authentication, String authority) {
		if (authentication == null) {
			return false;
		}
		return authentication.getAuthorities().stream()
			.anyMatch(a -> authority.equals(a.getAuthority()));
	}

	public String resolveTargetTenant(String requestedTenant, Authentication authentication) {
		String callerTenant = TenantContext.getTenantId();
		if (requestedTenant != null && !requestedTenant.isBlank()) {
			String normalized = TenantContext.normalize(requestedTenant);
			if (!isSuperAdmin(authentication) && !normalized.equalsIgnoreCase(callerTenant)) {
				throw new ForbiddenOperationException(
					"You are not authorized to access resources belonging to tenant '" + requestedTenant + "'"
				);
			}
			return normalized;
		}
		return callerTenant;
	}
}
