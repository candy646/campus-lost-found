package com.dianchi.lostfound.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ItemRequest(
        @NotBlank(message = "请选择信息类型") String type,
        @NotNull(message = "请选择物品分类") Long categoryId,
        @NotBlank(message = "物品名称不能为空")
        @Size(max = 80, message = "物品名称不能超过 80 个字")
        String title,
        @Size(max = 1000, message = "描述不能超过 1000 个字")
        String description,
        @NotBlank(message = "地点不能为空") String location,
        String happenTime,
        String imageUrl
) {
}
