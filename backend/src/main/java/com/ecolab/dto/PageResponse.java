package com.ecolab.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Format de pagination stable et maîtrisé.
 * On ne sérialise pas directement Page de Spring : son format JSON n'est pas garanti stable.
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
