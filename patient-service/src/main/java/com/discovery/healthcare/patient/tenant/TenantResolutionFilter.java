package com.discovery.healthcare.patient.tenant;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class TenantResolutionFilter extends OncePerRequestFilter {

	@Override
	protected void doFilterInternal(
		HttpServletRequest request,
		HttpServletResponse response,
		FilterChain filterChain
	) throws ServletException, IOException {
		try {
			TenantContext.setTenantId(resolveTenantId(request));
			filterChain.doFilter(request, response);
		} finally {
			TenantContext.clear();
		}
	}

	private String resolveTenantId(HttpServletRequest request) {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
			String claimTenant = jwt.getClaimAsString("tenant_id");
			if (claimTenant != null && !claimTenant.isBlank()) {
				return claimTenant;
			}
		}

		String headerTenant = request.getHeader(TenantContext.TENANT_HEADER);
		if (headerTenant != null && !headerTenant.isBlank()) {
			return headerTenant;
		}
		return TenantContext.PLATFORM_TENANT_ID;
	}
}
