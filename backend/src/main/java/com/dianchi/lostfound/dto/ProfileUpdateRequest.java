package com.dianchi.lostfound.dto;

import jakarta.validation.constraints.Size;

/** 个人资料修改：昵称与手机号 */
public record ProfileUpdateRequest(
        @Size(max = 32, message = "昵称不能超过 32 个字符")
        String nickname,
        @Size(max = 16, message = "手机号不能超过 16 位")
        String phone
) {
}
