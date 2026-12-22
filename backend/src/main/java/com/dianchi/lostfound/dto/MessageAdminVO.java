package com.dianchi.lostfound.dto;

import com.dianchi.lostfound.entity.Message;

/** 管理后台留言审核列表用：比 MessageVO 多带所属信息与审核留痕 */
public record MessageAdminVO(Long id, String content, String nickname, Long userId, String createdAt,
                             String status, Long itemId, String itemTitle, String itemType,
                             String auditBy, String auditAt, String rejectReason) {

    public static MessageAdminVO from(Message message) {
        return new MessageAdminVO(
                message.getId(),
                message.getContent(),
                message.getFromUser() == null ? "匿名" : message.getFromUser().getNickname(),
                message.getFromUser() == null ? null : message.getFromUser().getId(),
                message.getCreatedAt() == null ? null : message.getCreatedAt().toString(),
                message.getStatus(),
                message.getItem() == null ? null : message.getItem().getId(),
                message.getItem() == null ? null : message.getItem().getTitle(),
                message.getItem() == null ? null : message.getItem().getType(),
                message.getAuditBy(),
                message.getAuditAt() == null ? null : message.getAuditAt().toString(),
                message.getRejectReason()
        );
    }
}
