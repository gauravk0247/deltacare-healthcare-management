package com.discovery.healthcare.auth.exception;

/**
 * Thrown when authentication credentials or refresh tokens are invalid.
 */
public class UnauthorizedException extends RuntimeException {

	public UnauthorizedException(String message) {
		super(message);
	}
}
