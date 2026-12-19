package com.discovery.healthcare.partner.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Provides a preconfigured {@link RestClient.Builder} for 3rd-party partner adapters.
 */
@Configuration
@EnableConfigurationProperties(PartnerClientProperties.class)
public class PartnerHttpClientConfig {

	@Bean
	public RestClient.Builder partnerRestClientBuilder(PartnerClientProperties properties) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(Duration.ofMillis(properties.connectTimeoutMs()));
		requestFactory.setReadTimeout(Duration.ofMillis(properties.readTimeoutMs()));
		return RestClient.builder().requestFactory(requestFactory);
	}
}
