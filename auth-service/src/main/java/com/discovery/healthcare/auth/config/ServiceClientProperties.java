package com.discovery.healthcare.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings for inter-service OpenFeign calls resolved via Eureka discovery.
 * {@code adminServiceUrl} and {@code partnerServiceUrl} remain empty by default so Feign uses
 * Eureka + Spring Cloud LoadBalancer; set them only to override with direct URLs.
 */
@ConfigurationProperties(prefix = "app.services")
public record ServiceClientProperties(
	String adminServiceUrl,
	String partnerServiceUrl,
	boolean autoProvisionTenantSchema,
	boolean failOnSchemaProvisionError
) {

	public ServiceClientProperties {
		adminServiceUrl = adminServiceUrl == null ? "" : adminServiceUrl.trim();
		partnerServiceUrl = partnerServiceUrl == null ? "" : partnerServiceUrl.trim();
	}
}
