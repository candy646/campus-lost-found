package com.dianchi.lostfound.dto;

import java.time.LocalDateTime;

/** 个人中心展示的用户资料（含手机号与注册时间，不含密码） */
public record ProfileVO(
        Long id,
        String username,
        String nickname,
        String phone,
        String role,
        LocalDateTime createdAt,
        long itemCount,
        long claimCount
) {
}
