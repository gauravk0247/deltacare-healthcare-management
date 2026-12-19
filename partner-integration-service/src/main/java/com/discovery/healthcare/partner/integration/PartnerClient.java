package com.discovery.healthcare.partner.integration;

/**
 * Contract implemented by every 3rd-party integration adapter registered in partner-integration-service.
 */
public interface PartnerClient {

	String providerKey();

	String displayName();

	PartnerCategory category();

	boolean isEnabled();
}
