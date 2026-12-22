package com.dianchi.lostfound.dto;

import com.dianchi.lostfound.entity.Message;

public record MessageVO(Long id, String content, String nickname, Long userId, String createdAt, String status) {

    public static MessageVO from(Message message) {
        return new MessageVO(
                message.getId(),
                message.getContent(),
                message.getFromUser() == null ? "匿名" : message.getFromUser().getNickname(),
                message.getFromUser() == null ? null : message.getFromUser().getId(),
                message.getCreatedAt() == null ? null : message.getCreatedAt().toString(),
                message.getStatus()
        );
    }
}
