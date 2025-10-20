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

    // 新增字段：发送者手机号（必填）
    @Column(name = "sender_phone", nullable = false)
    private String senderPhone;

    // 新增字段：接收人手机号（可选，用于分享给特定用户）
    @Column(name = "recipient_phone")
    private String recipientPhone;

    // 新增字段：分享令牌（用于公开分享链接）
    @Column(name = "share_token")
    private String shareToken;

    // 新增字段：是否公开（默认不公开）
    @Column(name = "is_public")
    private Boolean isPublic = false;

    @Column(name = "notification_sent")
    private Boolean notificationSent = false; // 新增：通知是否已发送

    public Capsule(Long id, String title, String content, String imagePath, LocalDateTime unlockTime, LocalDateTime createdAt, Boolean isUnlocked, String senderPhone, String recipientPhone, String shareToken, Boolean isPublic, Boolean notificationSent) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.imagePath = imagePath;
        this.unlockTime = unlockTime;
        this.createdAt = createdAt;
        this.isUnlocked = isUnlocked;
        this.senderPhone = senderPhone;
        this.recipientPhone = recipientPhone;
        this.shareToken = shareToken;
        this.isPublic = isPublic;
        this.notificationSent = notificationSent;
    }

    public Capsule() {
    }

    // 生成分享令牌
    private String generateShareToken() {
        return java.util.UUID.randomUUID().toString().replace("-", "");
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

    public String getSenderPhone() {
        return senderPhone;
    }

    public void setSenderPhone(String senderPhone) {
        this.senderPhone = senderPhone;
    }

    public String getRecipientPhone() {
        return recipientPhone;
    }

    public void setRecipientPhone(String recipientPhone) {
        this.recipientPhone = recipientPhone;
    }

    public String getShareToken() {
        return shareToken;
    }

    public void setShareToken(String shareToken) {
        this.shareToken = shareToken;
    }

    public Boolean getIsPublic() {
        return isPublic;
    }

    public void setIsPublic(Boolean isPublic) {
        this.isPublic = isPublic;
    }

    // 检查是否已经解锁
    public boolean checkUnlocked() {
        if (LocalDateTime.now().isAfter(unlockTime)) {
            this.isUnlocked = true;
            return true;
        }
        return false;
    }

    // 检查用户是否有权限查看
    public boolean canView(String userPhone) {
        // 如果已经解锁，任何人都可以查看公开的胶囊
        if (isUnlocked && isPublic) {
            return true;
        }

        // 发送者可以查看自己创建的胶囊
        if (senderPhone.equals(userPhone)) {
            return true;
        }

        // 接收者可以查看发送给自己的胶囊
        if (recipientPhone != null && recipientPhone.equals(userPhone)) {
            return true;
        }

        return false;
    }

    // 检查是否是公开胶囊
    public boolean isPublicCapsule() {
        return isPublic && isUnlocked;
    }

    // 检查是否是私人胶囊
    public boolean isPrivateCapsule() {
        return !isPublic;
    }

    // 检查是否是指定接收人的胶囊
    public boolean isRecipientCapsule() {
        return recipientPhone != null && !recipientPhone.isEmpty();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (shareToken == null) {
            shareToken = generateShareToken();
        }
    }

    public Boolean getNotificationSent() {
        return notificationSent;
    }
    public void setNotificationSent(Boolean notificationSent) {
        this.notificationSent = notificationSent;
    }
    // 便捷方法
    public boolean isNotificationSent() {
        return Boolean.TRUE.equals(notificationSent);
    }
}