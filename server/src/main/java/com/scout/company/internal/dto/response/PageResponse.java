package com.scout.company.internal.dto.response;

import java.util.List;

import org.springframework.data.domain.Page;

/** One page of a longer list. Pages are counted from 0. */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

	public static <T> PageResponse<T> of(Page<T> page) {
		return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(),
				page.getTotalPages());
	}

}
