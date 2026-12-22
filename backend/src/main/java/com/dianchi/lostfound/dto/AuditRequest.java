package com.dianchi.lostfound.dto;

/** 管理后台审核/下架请求：status 为目标状态，reason 为驳回或下架理由 */
public record AuditRequest(String status, String reason) {
}
