package com.dianchi.lostfound.security;

import com.dianchi.lostfound.common.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {

    private CurrentUser() {
    }

    public static LoginUser get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser loginUser)) {
            throw new BusinessException(401, "请先登录");
        }
        return loginUser;
    }

    public static Long id() {
        return get().id();
    }

    /** 当前登录用户，未登录时返回 null（用于公开接口做可选身份判断） */
    public static LoginUser getOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser loginUser)) {
            return null;
        }
        return loginUser;
    }

    public static boolean isAdminOrNull() {
        LoginUser user = getOrNull();
        return user != null && "ADMIN".equals(user.role());
    }

    public static boolean isAdmin() {
        return "ADMIN".equals(get().role());
    }
}
