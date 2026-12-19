package com.discovery.healthcare.auth.config;

import com.discovery.healthcare.auth.tenant.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.loadbalancer.LoadBalancerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.util.UUID;

/**
 * Configures Eureka load-balanced {@link RestClient} instances for synchronous inter-service calls
 * without overriding Spring Boot's default {@link RestClient.Builder} bean used by Eureka itself.
 * Propagates {@code Authorization}, {@code X-Tenant-ID}, and {@code X-Correlation-ID} headers.
 */
@Configuration
public class InterServiceClientConfig {

	public static final String CORRELATION_ID_HEADER = "X-Correlation-ID";

	@Bean("adminServiceRestClient")
	public RestClient adminServiceRestClient(
		ServiceClientProperties properties,
		ObjectProvider<LoadBalancerInterceptor> loadBalancerInterceptorProvider
	) {
		return createServiceClient(properties.adminServiceUrl(), properties, loadBalancerInterceptorProvider);
	}

	@Bean("partnerServiceRestClient")
	public RestClient partnerServiceRestClient(
		ServiceClientProperties properties,
		ObjectProvider<LoadBalancerInterceptor> loadBalancerInterceptorProvider
	) {
		return createServiceClient(properties.partnerServiceUrl(), properties, loadBalancerInterceptorProvider);
	}

	private RestClient createServiceClient(
		String baseUrl,
		ServiceClientProperties properties,
		ObjectProvider<LoadBalancerInterceptor> loadBalancerInterceptorProvider
	) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(Duration.ofMillis(properties.connectTimeoutMs()));
		requestFactory.setReadTimeout(Duration.ofMillis(properties.readTimeoutMs()));

		RestClient.Builder builder = RestClient.builder()
			.baseUrl(baseUrl)
			.requestFactory(requestFactory)
			.requestInterceptor(contextPropagationInterceptor());

		LoadBalancerInterceptor loadBalancerInterceptor = loadBalancerInterceptorProvider.getIfAvailable();
		if (loadBalancerInterceptor != null) {
			builder.requestInterceptor(loadBalancerInterceptor);
		}

		return builder.build();
	}

	private ClientHttpRequestInterceptor contextPropagationInterceptor() {
		return (request, body, execution) -> {
			HttpHeaders headers = request.getHeaders();

			if (!headers.containsHeader(TenantContext.TENANT_HEADER)) {
				headers.set(TenantContext.TENANT_HEADER, TenantContext.getTenantId());
			}

			ServletRequestAttributes attributes =
				(ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
			if (attributes != null) {
				HttpServletRequest currentRequest = attributes.getRequest();

				if (!headers.containsHeader(HttpHeaders.AUTHORIZATION)) {
					String authHeader = currentRequest.getHeader(HttpHeaders.AUTHORIZATION);
					if (authHeader != null && !authHeader.isBlank()) {
						headers.set(HttpHeaders.AUTHORIZATION, authHeader);
					}
				}

				if (!headers.containsHeader(CORRELATION_ID_HEADER)) {
					String correlationId = currentRequest.getHeader(CORRELATION_ID_HEADER);
					if (correlationId != null && !correlationId.isBlank()) {
						headers.set(CORRELATION_ID_HEADER, correlationId);
					}
				}
			}

			if (!headers.containsHeader(CORRELATION_ID_HEADER)) {
				headers.set(CORRELATION_ID_HEADER, UUID.randomUUID().toString());
			}

			return execution.execute(request, body);
		};
	}
}
