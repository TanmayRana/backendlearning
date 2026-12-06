package com.example.backendLearning.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Standard envelope for Infinite Scroll Pagination.
 * Supports bi-directional scrolling (next & previous),
 * total count loaded so far, and encoded cursor tokens.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ScrollResponse<T> {

    private List<T> items;
    private String nextCursor;
    private String prevCursor;
    private boolean hasMore;
    private int count;
    private int limit;

    public static <T> ScrollResponse<T> of(
            List<T> items,
            String nextCursor,
            String prevCursor,
            boolean hasMore,
            int limit) {
        return ScrollResponse.<T>builder()
                .items(items)
                .nextCursor(nextCursor)
                .prevCursor(prevCursor)
                .hasMore(hasMore)
                .count(items != null ? items.size() : 0)
                .limit(limit)
                .build();
    }
}
