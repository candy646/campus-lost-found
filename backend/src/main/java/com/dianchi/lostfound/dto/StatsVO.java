package com.dianchi.lostfound.dto;

import java.util.List;

public record StatsVO(
        long total,
        long lostCount,
        long foundCount,
        long returnedCount,
        long pendingCount,
        long userCount,
        List<NameValue> categoryStats,
        List<NameValue> trend,
        List<NameValue> statusStats
) {
    public record NameValue(String name, long value) {
    }
}
