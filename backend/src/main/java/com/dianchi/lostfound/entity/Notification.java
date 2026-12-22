package com.dianchi.lostfound.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * 站内通知：审核结果、留言审核、认领进展等事件推送给相关用户，
 * 顶部铃铛展示未读数，避免用户反复刷新页面等结果。
 */
@Entity
@Table(name = "notification")
public class Notification {

    /** 信息审核结果 */
    public static final String TYPE_AUDIT = "AUDIT";
    /** 新的待审核信息（发给管理员） */
    public static final String TYPE_AUDIT_TASK = "AUDIT_TASK";
    /** 新留言待审核 / 留言审核结果 */
    public static final String TYPE_MESSAGE = "MESSAGE";
    /** 新的认领申请 / 认领核验结果 */
    public static final String TYPE_CLAIM = "CLAIM";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(length = 32)
    private String type;

    @Column(length = 100)
    private String title;

    @Column(length = 500)
    private String content;

    /** 点击通知跳转的前端路由，例如 /item/2 */
    @Column(length = 120)
    private String link;

    @Column(name = "is_read", nullable = false)
    private Boolean read = false;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }

    public Boolean getRead() { return read; }
    public void setRead(Boolean read) { this.read = read; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
