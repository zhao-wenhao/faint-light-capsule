package com.example.capsule.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * 时光胶囊实体类
 */
@Entity
@Table(name = "capsules")
public class Capsule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "标题不能为空")
    @Column(nullable = false)
    private String title;

    @NotBlank(message = "内容不能为空")
    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(name = "image_path")
    private String imagePath;

    @NotNull(message = "解锁时间不能为空")
    @Column(name = "unlock_time", nullable = false)
    private LocalDateTime unlockTime;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "is_unlocked")
    private Boolean isUnlocked = false;

    // 新增字段：接收人ID（微信OpenID或联系方式）
    @Column(name = "recipient_id")
    private String recipientId;

    // 构造方法
    public Capsule() {
        this.createdAt = LocalDateTime.now();
    }

    public Capsule(String title, String content, LocalDateTime unlockTime) {
        this.title = title;
        this.content = content;
        this.unlockTime = unlockTime;
        this.createdAt = LocalDateTime.now();
        this.isUnlocked = false;
    }

    // Getter 和 Setter 方法
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public LocalDateTime getUnlockTime() {
        return unlockTime;
    }

    public void setUnlockTime(LocalDateTime unlockTime) {
        this.unlockTime = unlockTime;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Boolean getIsUnlocked() {
        return isUnlocked;
    }

    public void setIsUnlocked(Boolean isUnlocked) {
        this.isUnlocked = isUnlocked;
    }

    // 新增 Getter 和 Setter
    public String getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(String recipientId) {
        this.recipientId = recipientId;
    }

    // 检查是否已经解锁
    public boolean checkUnlocked() {
        if (LocalDateTime.now().isAfter(unlockTime)) {
            this.isUnlocked = true;
            return true;
        }
        return false;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}