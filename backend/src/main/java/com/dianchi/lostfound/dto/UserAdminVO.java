package com.dianchi.lostfound.dto;

import com.dianchi.lostfound.entity.User;

/** 管理后台用户列表用，带账号状态与注册时间 */
public record UserAdminVO(Long id, String username, String nickname, String phone, String role,
                          Boolean enabled, String createdAt) {

    public static UserAdminVO from(User user) {
        return new UserAdminVO(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getPhone(),
                user.getRole(),
                user.getEnabled(),
                user.getCreatedAt() == null ? null : user.getCreatedAt().toString()
        );
    }
}
