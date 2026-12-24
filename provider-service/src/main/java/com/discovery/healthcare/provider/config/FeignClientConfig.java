package com.discovery.healthcare.provider.config;

import com.discovery.healthcare.provider.tenant.TenantContext;
import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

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
				HttpServletRequest req = attributes.getRequest();
				if (!template.headers().containsKey(HttpHeaders.AUTHORIZATION)) {
					String auth = req.getHeader(HttpHeaders.AUTHORIZATION);
					if (auth != null && !auth.isBlank()) {
						template.header(HttpHeaders.AUTHORIZATION, auth);
					}
				}
				if (!template.headers().containsKey(CORRELATION_ID_HEADER)) {
					String cid = req.getHeader(CORRELATION_ID_HEADER);
					if (cid != null && !cid.isBlank()) {
						template.header(CORRELATION_ID_HEADER, cid);
					}
				}
			}
			if (!template.headers().containsKey(CORRELATION_ID_HEADER)) {
				template.header(CORRELATION_ID_HEADER, UUID.randomUUID().toString());
			}
		};
	}
}
