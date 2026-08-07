package com.ats.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class PageResponse<T> {
    private List<T> content;
    private int page;       // 0-based current page index
    private int size;       // page size requested
    private long totalElements;
    private int totalPages;

    public static <T> PageResponse<T> of(List<T> fullList, int page, int size) {
        int total = fullList.size();
        int totalPages = size <= 0 ? 1 : (int) Math.ceil((double) total / size);
        int fromIndex = Math.min(page * size, total);
        int toIndex = Math.min(fromIndex + size, total);
        List<T> pageContent = fullList.subList(fromIndex, toIndex);
        return new PageResponse<>(pageContent, page, size, total, Math.max(totalPages, 1));
    }
}
