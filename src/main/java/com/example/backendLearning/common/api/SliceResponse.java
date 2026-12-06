package com.example.backendLearning.common.api;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Slice;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SliceResponse<T> {

    private List<T> content;
    private int pageNumber;
    private int pageSize;
    private boolean hasNext;
    private boolean isFirst;
    private boolean isLast;

    public static <T> SliceResponse<T> from(Slice<T> slice) {
        return SliceResponse.<T>builder()
                .content(slice.getContent())
                .pageNumber(slice.getNumber())
                .pageSize(slice.getSize())
                .hasNext(slice.hasNext())
                .isFirst(slice.isFirst())
                .isLast(slice.isLast())
                .build();
    }
}
