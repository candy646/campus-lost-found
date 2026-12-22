package com.dianchi.lostfound.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * 认领申请：失主在信息详情页提交物品特征、丢失地点与凭证照片，
 * 由发布者或管理员核验通过后，信息状态变为已归还并记录认领人。
 */
@Entity
@Table(name = "claim")
public class Claim {

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_REJECTED = "REJECTED";
    public static final String STATUS_CANCELED = "CANCELED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id")
    private Item item;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "applicant_id")
    private User applicant;

    /** 认领人描述的物品特征，用于发布者核对 */
    @Column(nullable = false, length = 500)
    private String features;

    @Column(name = "lost_place", length = 120)
    private String lostPlace;

    @Column(name = "lost_time")
    private LocalDateTime lostTime;

    @Column(length = 30)
    private String contact;

    /** 凭证照片（购买记录、合影、编号照片等） */
    @Column(name = "evidence_url", length = 255)
    private String evidenceUrl;

    @Column(nullable = false, length = 20)
    private String status = STATUS_PENDING;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    /** 核验人用户名 */
    @Column(name = "handled_by", length = 32)
    private String handledBy;

    @Column(name = "handled_at")
    private LocalDateTime handledAt;

    @Column(name = "reject_reason", length = 200)
    private String rejectReason;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Item getItem() { return item; }
    public void setItem(Item item) { this.item = item; }

    public User getApplicant() { return applicant; }
    public void setApplicant(User applicant) { this.applicant = applicant; }

    public String getFeatures() { return features; }
    public void setFeatures(String features) { this.features = features; }

    public String getLostPlace() { return lostPlace; }
    public void setLostPlace(String lostPlace) { this.lostPlace = lostPlace; }

    public LocalDateTime getLostTime() { return lostTime; }
    public void setLostTime(LocalDateTime lostTime) { this.lostTime = lostTime; }

    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }

    public String getEvidenceUrl() { return evidenceUrl; }
    public void setEvidenceUrl(String evidenceUrl) { this.evidenceUrl = evidenceUrl; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getHandledBy() { return handledBy; }
    public void setHandledBy(String handledBy) { this.handledBy = handledBy; }

    public LocalDateTime getHandledAt() { return handledAt; }
    public void setHandledAt(LocalDateTime handledAt) { this.handledAt = handledAt; }

    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }
}
