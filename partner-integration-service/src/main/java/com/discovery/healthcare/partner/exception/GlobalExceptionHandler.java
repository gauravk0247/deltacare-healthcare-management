package com.discovery.healthcare.partner.exception;

import com.discovery.healthcare.partner.dto.response.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(PartnerIntegrationException.class)
	public ResponseEntity<ApiResponse<Void>> handlePartnerIntegration(PartnerIntegrationException ex) {
		return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
			.body(ApiResponse.error(ex.getMessage()));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex) {
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
			.body(ApiResponse.error("Unexpected internal error: " + ex.getMessage()));
	}
}
