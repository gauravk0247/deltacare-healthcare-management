package com.discovery.healthcare.auth.exception;

/**
 * Thrown when communicating with the external identity provider (Keycloak) fails.
 */
public class ExternalAuthProviderException extends RuntimeException {

	public ExternalAuthProviderException(String message, Throwable cause) {
		super(message, cause);
	}

	public ExternalAuthProviderException(String message) {
		super(message);
	}
}
