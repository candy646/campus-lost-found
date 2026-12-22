package com.dianchi.lostfound.dto;

/** 用户启用/禁用请求：enabled = true 解禁，false 禁用 */
public record EnabledRequest(Boolean enabled) {
}
