package com.dianchi.lostfound.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 认领申请提交内容 */
public record ClaimRequest(
        @NotBlank(message = "请描述物品特征")
        @Size(max = 500, message = "物品特征不能超过 500 字")
        String features,
        String lostPlace,
        String lostTime,
        String contact,
        String evidenceUrl
) {
}
