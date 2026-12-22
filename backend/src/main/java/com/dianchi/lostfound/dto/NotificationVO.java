package com.dianchi.lostfound.dto;

import com.dianchi.lostfound.entity.Notification;

/** 站内通知视图对象 */
public record NotificationVO(
        Long id,
        String type,
        String title,
        String content,
        String link,
        Boolean read,
        String createdAt
) {
    public static NotificationVO from(Notification n) {
        return new NotificationVO(
                n.getId(),
                n.getType(),
                n.getTitle(),
                n.getContent(),
                n.getLink(),
                n.getRead() != null && n.getRead(),
                n.getCreatedAt() == null ? null : n.getCreatedAt().toString()
        );
    }
}
