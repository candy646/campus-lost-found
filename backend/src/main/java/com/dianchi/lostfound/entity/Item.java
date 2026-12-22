package com.dianchi.lostfound.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "item")
public class Item {

    public static final String TYPE_LOST = "LOST";
    public static final String TYPE_FOUND = "FOUND";

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_PUBLISHED = "PUBLISHED";
    public static final String STATUS_RETURNED = "RETURNED";
    public static final String STATUS_REJECTED = "REJECTED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false, length = 16)
    private String type;

    @Column(nullable = false, length = 80)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 120)
    private String location;

    @Column(name = "happen_time")
    private LocalDateTime happenTime;

    @Column(name = "image_url", length = 255)
    private String imageUrl;

    @Column(length = 20)
    private String contact;

    @Column(nullable = false, length = 16)
    private String status = STATUS_PENDING;

    /** 最近一次审核的管理员用户名，用于操作留痕 */
    @Column(name = "audit_by", length = 32)
    private String auditBy;

    /** 最近一次审核时间 */
    @Column(name = "audit_at")
    private LocalDateTime auditAt;

    /** 驳回或下架理由，通过时清空 */
    @Column(name = "reject_reason", length = 200)
    private String rejectReason;

    /** 认领通过后记录的认领人，用于详情页展示“已归还给谁” */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "claimant_id")
    private User claimant;

    /** 失物入库编号（台账编号），由管理员登记 */
    @Column(name = "ledger_no", length = 32)
    private String ledgerNo;

    /** 物品当前存放位置，如“图书馆一楼服务台” */
    @Column(name = "storage_place", length = 120)
    private String storagePlace;

    /** 出库去向，如“已交还失主 / 移交保卫处” */
    @Column(name = "outbound_note", length = 200)
    private String outboundNote;

    /** 归还时间，由归还登记写入 */
    @Column(name = "return_at")
    private LocalDateTime returnAt;

    /** 归还经办人（管理员用户名） */
    @Column(name = "return_by", length = 32)
    private String returnBy;

    /** 归还备注，如凭证核验情况 */
    @Column(name = "return_note", length = 200)
    private String returnNote;

    @Column(name = "view_count")
    private Integer viewCount = 0;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public LocalDateTime getHappenTime() { return happenTime; }
    public void setHappenTime(LocalDateTime happenTime) { this.happenTime = happenTime; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getAuditBy() { return auditBy; }
    public void setAuditBy(String auditBy) { this.auditBy = auditBy; }

    public LocalDateTime getAuditAt() { return auditAt; }
    public void setAuditAt(LocalDateTime auditAt) { this.auditAt = auditAt; }

    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }

    public User getClaimant() { return claimant; }
    public void setClaimant(User claimant) { this.claimant = claimant; }

    public String getLedgerNo() { return ledgerNo; }
    public void setLedgerNo(String ledgerNo) { this.ledgerNo = ledgerNo; }

    public String getStoragePlace() { return storagePlace; }
    public void setStoragePlace(String storagePlace) { this.storagePlace = storagePlace; }

    public String getOutboundNote() { return outboundNote; }
    public void setOutboundNote(String outboundNote) { this.outboundNote = outboundNote; }

    public LocalDateTime getReturnAt() { return returnAt; }
    public void setReturnAt(LocalDateTime returnAt) { this.returnAt = returnAt; }

    public String getReturnBy() { return returnBy; }
    public void setReturnBy(String returnBy) { this.returnBy = returnBy; }

    public String getReturnNote() { return returnNote; }
    public void setReturnNote(String returnNote) { this.returnNote = returnNote; }

    public Integer getViewCount() { return viewCount; }    public void setViewCount(Integer viewCount) { this.viewCount = viewCount; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
