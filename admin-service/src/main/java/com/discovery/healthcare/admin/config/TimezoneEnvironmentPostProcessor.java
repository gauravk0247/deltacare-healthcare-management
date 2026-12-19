package com.discovery.healthcare.admin.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;

import java.util.TimeZone;

/**
 * Normalizes the legacy Windows/Java {@code Asia/Calcutta} timezone ID to {@code Asia/Kolkata}
 * before the PostgreSQL JDBC driver opens any connection, preventing startup FATAL TimeZone errors.
 */
public class TimezoneEnvironmentPostProcessor implements EnvironmentPostProcessor {

	@Override
	public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
		if ("Asia/Calcutta".equals(TimeZone.getDefault().getID())) {
			TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
		}
	}
}
