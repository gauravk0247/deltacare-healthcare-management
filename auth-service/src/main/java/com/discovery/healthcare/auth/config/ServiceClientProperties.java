package com.discovery.healthcare.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Service-to-service HTTP client settings resolved via Eureka discovery ({@code http://<service-name>}).
 */
@ConfigurationProperties(prefix = "app.services")
public record ServiceClientProperties(
	String adminServiceUrl,
	String partnerServiceUrl,
	boolean autoProvisionTenantSchema,
	boolean failOnSchemaProvisionError,
	int connectTimeoutMs,
	int readTimeoutMs
) {

	public ServiceClientProperties {
		if (adminServiceUrl == null || adminServiceUrl.isBlank()) {
			adminServiceUrl = "http://admin-service";
		}
		if (partnerServiceUrl == null || partnerServiceUrl.isBlank()) {
			partnerServiceUrl = "http://partner-integration-service";
		}
		if (connectTimeoutMs <= 0) {
			connectTimeoutMs = 5000;
		}
		if (readTimeoutMs <= 0) {
			readTimeoutMs = 30000;
		}
	}
}
