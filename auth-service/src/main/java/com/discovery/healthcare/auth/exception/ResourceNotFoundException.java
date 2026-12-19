package com.discovery.healthcare.auth.exception;

/**
 * Thrown when a requested user or resource does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {

	public ResourceNotFoundException(String message) {
		super(message);
	}
}
