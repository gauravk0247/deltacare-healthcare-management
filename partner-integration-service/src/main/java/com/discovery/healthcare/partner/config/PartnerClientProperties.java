package com.discovery.healthcare.partner.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Shared HTTP client timeout settings for outbound 3rd-party partner calls.
 */
@ConfigurationProperties(prefix = "app.partners")
public record PartnerClientProperties(
	int connectTimeoutMs,
	int readTimeoutMs
) {

	public PartnerClientProperties {
		if (connectTimeoutMs <= 0) {
			connectTimeoutMs = 5000;
		}
		if (readTimeoutMs <= 0) {
			readTimeoutMs = 15000;
		}
	}
}
