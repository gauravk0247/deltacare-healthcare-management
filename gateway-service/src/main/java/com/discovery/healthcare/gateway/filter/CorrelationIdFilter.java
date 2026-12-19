package com.discovery.healthcare.gateway.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Ensures every request routed through the gateway carries an {@code X-Correlation-ID}
 * header so logs can be traced across all downstream microservices.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

	public static final String CORRELATION_ID_HEADER = "X-Correlation-ID";

	@Override
	protected void doFilterInternal(
		HttpServletRequest request,
		HttpServletResponse response,
		FilterChain filterChain
	) throws ServletException, IOException {
		String incoming = request.getHeader(CORRELATION_ID_HEADER);
		String correlationId = (incoming == null || incoming.isBlank())
			? UUID.randomUUID().toString()
			: incoming.trim();

		response.setHeader(CORRELATION_ID_HEADER, correlationId);

		HttpServletRequest wrapped = new HttpServletRequestWrapper(request) {
			@Override
			public String getHeader(String name) {
				if (CORRELATION_ID_HEADER.equalsIgnoreCase(name)) {
					return correlationId;
				}
				return super.getHeader(name);
			}

			@Override
			public Enumeration<String> getHeaders(String name) {
				if (CORRELATION_ID_HEADER.equalsIgnoreCase(name)) {
					return Collections.enumeration(Collections.singletonList(correlationId));
				}
				return super.getHeaders(name);
			}

			@Override
			public Enumeration<String> getHeaderNames() {
				Set<String> names = new LinkedHashSet<>();
				Enumeration<String> existing = super.getHeaderNames();
				while (existing.hasMoreElements()) {
					names.add(existing.nextElement());
				}
				names.add(CORRELATION_ID_HEADER);
				return Collections.enumeration(names);
			}
		};

		filterChain.doFilter(wrapped, response);
	}
}
