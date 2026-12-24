package com.discovery.healthcare.patient.tenant;

import com.discovery.healthcare.patient.exception.ForbiddenOperationException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class TenantAccessGuard {

	public boolean isSuperAdmin(Authentication authentication) {
		return hasRole(authentication, "ROLE_SUPER_ADMIN");
	}

	public boolean isAdminOrSuperAdmin(Authentication authentication) {
		return isSuperAdmin(authentication) || hasRole(authentication, "ROLE_ADMIN");
	}

	public boolean isStaffOrClinician(Authentication authentication) {
		return isAdminOrSuperAdmin(authentication)
			|| hasRole(authentication, "ROLE_PROVIDER")
			|| hasRole(authentication, "ROLE_NURSE")
			|| hasRole(authentication, "ROLE_STAFF")
			|| hasRole(authentication, "ROLE_RECEPTIONIST");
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
