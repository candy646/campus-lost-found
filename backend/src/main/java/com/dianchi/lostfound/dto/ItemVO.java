package com.dianchi.lostfound.dto;

import com.dianchi.lostfound.entity.Item;

import java.time.LocalDateTime;

public record ItemVO(
        Long id,
        String type,
        String title,
        String description,
        String location,
        String happenTime,
        String imageUrl,
        String contact,
        String status,
        Integer viewCount,
        String createdAt,
        Long userId,
        String nickname,
        Long categoryId,
        String categoryName
) {
    public static ItemVO from(Item item) {
        return new ItemVO(
                item.getId(),
                item.getType(),
                item.getTitle(),
                item.getDescription(),
                item.getLocation(),
                item.getHappenTime() == null ? null : item.getHappenTime().toString(),
                item.getImageUrl(),
                item.getContact(),
                item.getStatus(),
                item.getViewCount(),
                item.getCreatedAt() == null ? null : item.getCreatedAt().toString(),
                item.getUser() == null ? null : item.getUser().getId(),
                item.getUser() == null ? null : item.getUser().getNickname(),
                item.getCategory() == null ? null : item.getCategory().getId(),
                item.getCategory() == null ? null : item.getCategory().getName()
        );
    }
}
