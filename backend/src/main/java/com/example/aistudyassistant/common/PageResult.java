package com.example.aistudyassistant.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {
    private long total;    // 总条数
    private long pages;    // 总页数
    private long current;  // 当前页（从 1 开始）
    private long size;     // 每页大小
    private List<T> list;

    public static <T> PageResult<T> of(long total, long size, long current, List<T> list) {
        long pages = size > 0 ? (long) Math.ceil((double) total / size) : 0;
        return new PageResult<>(total, pages, current, size, list);
    }
}
