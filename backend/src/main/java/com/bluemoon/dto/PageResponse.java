package com.bluemoon.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {
    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;

    /** Chia một danh sách đã lọc thành trang; size tối đa 100 theo contract phân trang. */
    public static <T> PageResponse<T> slice(List<T> all, int page, int size) {
        int safeSize = size <= 0 ? 20 : Math.min(size, 100);
        int safePage = Math.max(page, 0);
        int total = all.size();
        int from = Math.min(safePage * safeSize, total);
        int to = Math.min(from + safeSize, total);
        int totalPages = (int) Math.ceil(total / (double) safeSize);
        return new PageResponse<>(all.subList(from, to), safePage, safeSize, total, totalPages);
    }
}
