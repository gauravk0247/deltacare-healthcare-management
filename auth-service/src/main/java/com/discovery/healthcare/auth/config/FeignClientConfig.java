package com.discovery.healthcare.auth.config;

import com.discovery.healthcare.auth.tenant.TenantContext;
import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

/**
 * Configures Spring Cloud OpenFeign request context propagation for synchronous inter-service calls.
 * Propagates {@code Authorization}, {@code X-Tenant-ID}, and {@code X-Correlation-ID} headers.
 */
@Configuration
public class FeignClientConfig {

	public static final String CORRELATION_ID_HEADER = "X-Correlation-ID";

	@Bean
	public RequestInterceptor contextPropagationInterceptor() {
		return template -> {
			if (!template.headers().containsKey(TenantContext.TENANT_HEADER)) {
				template.header(TenantContext.TENANT_HEADER, TenantContext.getTenantId());
			}

			ServletRequestAttributes attributes =
				(ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
			if (attributes != null) {
				HttpServletRequest currentRequest = attributes.getRequest();

				if (!template.headers().containsKey(HttpHeaders.AUTHORIZATION)) {
					String authHeader = currentRequest.getHeader(HttpHeaders.AUTHORIZATION);
					if (authHeader != null && !authHeader.isBlank()) {
						template.header(HttpHeaders.AUTHORIZATION, authHeader);
					}
				}

				if (!template.headers().containsKey(CORRELATION_ID_HEADER)) {
					String correlationId = currentRequest.getHeader(CORRELATION_ID_HEADER);
					if (correlationId != null && !correlationId.isBlank()) {
						template.header(CORRELATION_ID_HEADER, correlationId);
					}
				}
			}

			if (!template.headers().containsKey(CORRELATION_ID_HEADER)) {
				template.header(CORRELATION_ID_HEADER, UUID.randomUUID().toString());
			}
		};
	}
}
