package com.dianchi.lostfound.dto;

import java.time.LocalDateTime;

/** 我收藏的信息（列表项） */
public record FavoriteVO(
        Long id,
        Long itemId,
        String itemTitle,
        String itemImage,
        String itemType,
        String itemStatus,
        String location,
        LocalDateTime createdAt
) {
}
