package com.example.backendLearning.common.api;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CursorResponse<T> {

    private List<T> content;
    private String nextCursor;
    private boolean hasNext;
    private int limit;

    public static <T> CursorResponse<T> of(List<T> content, String nextCursor, boolean hasNext, int limit) {
        return CursorResponse.<T>builder()
                .content(content)
                .nextCursor(nextCursor)
                .hasNext(hasNext)
                .limit(limit)
                .build();
    }
}
