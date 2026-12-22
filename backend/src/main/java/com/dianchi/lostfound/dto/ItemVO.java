package com.dianchi.lostfound.dto;

import com.dianchi.lostfound.entity.Item;

/**
 * 信息视图对象。auditBy / auditAt / rejectReason 三个字段只在管理后台用于操作留痕，
 * 前台页面取不到也不展示。
 */
public record ItemVO(
        Long id,
        String type,
        String title,
        String description,
        String location,
        String happenTime,
        String imageUrl,
        String contact,
        String status,
        Integer viewCount,
        String createdAt,
        Long userId,
        String nickname,
        Long categoryId,
        String categoryName,
        String auditBy,
        String auditAt,
        String rejectReason,
        Long claimantId,
        String claimantNickname,
        String ledgerNo,
        String storagePlace,
        String outboundNote,
        String returnAt,
        String returnBy,
        String returnNote
) {
    public static ItemVO from(Item item) {
        return new ItemVO(
                item.getId(),
                item.getType(),
                item.getTitle(),
                item.getDescription(),
                item.getLocation(),
                item.getHappenTime() == null ? null : item.getHappenTime().toString(),
                item.getImageUrl(),
                item.getContact(),
                item.getStatus(),
                item.getViewCount(),
                item.getCreatedAt() == null ? null : item.getCreatedAt().toString(),
                item.getUser() == null ? null : item.getUser().getId(),
                item.getUser() == null ? null : item.getUser().getNickname(),
                item.getCategory() == null ? null : item.getCategory().getId(),
                item.getCategory() == null ? null : item.getCategory().getName(),
                item.getAuditBy(),
                item.getAuditAt() == null ? null : item.getAuditAt().toString(),
                item.getRejectReason(),
                item.getClaimant() == null ? null : item.getClaimant().getId(),
                item.getClaimant() == null ? null : item.getClaimant().getNickname(),
                item.getLedgerNo(),
                item.getStoragePlace(),
                item.getOutboundNote(),
                item.getReturnAt() == null ? null : item.getReturnAt().toString(),
                item.getReturnBy(),
                item.getReturnNote()
        );
    }
}
