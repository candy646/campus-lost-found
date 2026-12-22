package com.dianchi.lostfound.dto;

import com.dianchi.lostfound.entity.Claim;

/** 认领申请视图对象 */
public record ClaimVO(
        Long id,
        Long itemId,
        String itemTitle,
        String itemType,
        String itemImage,
        Long applicantId,
        String applicantNickname,
        String features,
        String lostPlace,
        String lostTime,
        String contact,
        String evidenceUrl,
        String status,
        String createdAt,
        String handledBy,
        String handledAt,
        String rejectReason
) {
    public static ClaimVO from(Claim claim) {
        return new ClaimVO(
                claim.getId(),
                claim.getItem() == null ? null : claim.getItem().getId(),
                claim.getItem() == null ? null : claim.getItem().getTitle(),
                claim.getItem() == null ? null : claim.getItem().getType(),
                claim.getItem() == null ? null : claim.getItem().getImageUrl(),
                claim.getApplicant() == null ? null : claim.getApplicant().getId(),
                claim.getApplicant() == null ? null : claim.getApplicant().getNickname(),
                claim.getFeatures(),
                claim.getLostPlace(),
                claim.getLostTime() == null ? null : claim.getLostTime().toString(),
                claim.getContact(),
                claim.getEvidenceUrl(),
                claim.getStatus(),
                claim.getCreatedAt() == null ? null : claim.getCreatedAt().toString(),
                claim.getHandledBy(),
                claim.getHandledAt() == null ? null : claim.getHandledAt().toString(),
                claim.getRejectReason()
        );
    }
}
