package com.discovery.healthcare.auth.exception;

/**
 * Thrown when an operation violates role hierarchy or singleton SUPER_ADMIN rules.
 */
public class ForbiddenOperationException extends RuntimeException {

	public ForbiddenOperationException(String message) {
		super(message);
	}
}
