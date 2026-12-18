package com.joshsoftware.templateDrivenDocumentService.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

// One page of a list endpoint. page is 0-based.
public record PageResponseDTO<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <E, T> PageResponseDTO<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponseDTO<>(page.getContent().stream().map(mapper).toList(), page.getNumber(),
                page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    public static <T> PageResponseDTO<T> of(Page<?> page, List<T> content) {
        return new PageResponseDTO<>(List.copyOf(content), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
