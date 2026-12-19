package com.discovery.healthcare.admin.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(LiquibaseMigrationProperties.class)
public class AdminPropertiesConfig {
}
