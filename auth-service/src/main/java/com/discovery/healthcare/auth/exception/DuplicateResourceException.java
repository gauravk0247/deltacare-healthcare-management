package com.discovery.healthcare.auth.exception;

/**
 * Thrown when attempting to create a duplicate user, email, or singleton role.
 */
public class DuplicateResourceException extends RuntimeException {

	public DuplicateResourceException(String message) {
		super(message);
	}
}
