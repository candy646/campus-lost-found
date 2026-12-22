package com.dianchi.lostfound.dto;

import java.time.LocalDateTime;

/** 后台举报处理列表项 */
public record ReportVO(
        Long id,
        Long itemId,
        String itemTitle,
        String itemImage,
        String itemStatus,
        String itemOwner,
        Long reporterId,
        String reporterNickname,
        String reason,
        String status,
        LocalDateTime createdAt,
        String handledBy,
        LocalDateTime handledAt,
        String handleNote
) {
}
