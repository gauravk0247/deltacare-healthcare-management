package com.discovery.healthcare.auth.dto.response;

import java.util.List;

/**
 * Standard paginated list wrapper returned by collection REST endpoints.
 */
public record PageResponse<T>(
	List<T> content,
	int page,
	int size,
	long totalElements,
	int totalPages,
	boolean first,
	boolean last
) {
	public static <T> PageResponse<T> of(List<T> content, int page, int size, long totalElements) {
		int totalPages = size <= 0 ? 0 : (int) Math.ceil((double) totalElements / size);
		boolean first = page <= 0;
		boolean last = totalPages == 0 || page >= totalPages - 1;
		return new PageResponse<>(content, page, size, totalElements, totalPages, first, last);
	}
}
