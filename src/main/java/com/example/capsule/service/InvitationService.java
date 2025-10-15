package com.example.capsule.service;

import com.example.capsule.entity.Capsule;
import com.example.capsule.entity.Invitation;
import com.example.capsule.entity.UserBinding;
import com.example.capsule.repository.CapsuleRepository;
import com.example.capsule.repository.InvitationRepository;
import com.example.capsule.repository.UserBindingRepository;
import org.hibernate.validator.internal.util.stereotypes.Lazy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class InvitationService {
    @Autowired
    private InvitationRepository invitationRepository;

    @Autowired
    private UserBindingRepository userBindingRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    @Lazy
    private CapsuleRepository capsuleRepository; // 改为依赖 repository

    /**
     * 创建邀请
     */
    public Invitation createInvitation(Long capsuleId, String recipientContact) {
        Invitation invitation = new Invitation();
        invitation.setCapsuleId(capsuleId);
        invitation.setRecipientContact(recipientContact);
        invitation.setInviteToken(UUID.randomUUID().toString().replace("-", ""));
        invitation = invitationRepository.save(invitation);
        // 发送邀请通知
        sendInvitationNotification(recipientContact, invitation);
        return invitation;
    }

    /**
     * 发送邀请通知
     */
    private void sendInvitationNotification(String contact, Invitation invitation) {
        String inviteUrl = "http://localhost:8080/accept-invitation?token=" + invitation.getInviteToken();

        if (isValidEmail(contact)) {
            notificationService.sendEmailInvitation(contact, invitation, inviteUrl);
        } else if (isValidPhone(contact)) {
            notificationService.sendSmsInvitation(contact, invitation, inviteUrl);
        }
    }

    /**
     * 接受邀请
     */
    public boolean acceptInvitation(String token, String openid) {
        Optional<Invitation> invitationOpt = invitationRepository.findByInviteToken(token);
        if (invitationOpt.isPresent()) {
            Invitation invitation = invitationOpt.get();
            // 检查是否过期
            if (invitation.isExpired()) {
                invitation.setStatus("EXPIRED");
                invitationRepository.save(invitation);
                return false;
            }
            // 检查状态
            if (!"PENDING".equals(invitation.getStatus())) {
                return false;
            }
            // 绑定用户OpenID
            bindUser(invitation.getRecipientContact(), openid);
            // 更新胶囊的接收人 - 直接使用 repository
            Optional<Capsule> capsuleOpt = capsuleRepository.findById(invitation.getCapsuleId());
            if (capsuleOpt.isPresent()) {
                Capsule capsule = capsuleOpt.get();
                capsule.setRecipientId(openid);
                capsuleRepository.save(capsule);
            }
            // 更新邀请状态
            invitation.setStatus("ACCEPTED");
            invitationRepository.save(invitation);
            return true;
        }
        return false;
    }

    /**
     * 绑定用户联系方式和OpenID
     */
    private UserBinding bindUser(String contact, String openid) {
        Optional<UserBinding> existingBinding = userBindingRepository.findByContact(contact);
        UserBinding userBinding;
        if (existingBinding.isPresent()) {
            userBinding = existingBinding.get();
            userBinding.setOpenid(openid);
            userBinding.setUpdatedAt(LocalDateTime.now());
        } else {
            userBinding = new UserBinding();
            userBinding.setContact(contact);
            userBinding.setOpenid(openid);
        }
        return userBindingRepository.save(userBinding);
    }

    /**
     * 定时清理过期邀请
     */
    @Scheduled(cron = "0 0 2 * * ?") // 每天凌晨2点执行
    public void cleanupExpiredInvitations() {
        List<Invitation> expiredInvitations = invitationRepository.findByStatusAndExpiresAtBefore(
                "PENDING", LocalDateTime.now());

        for (Invitation invitation : expiredInvitations) {
            invitation.setStatus("EXPIRED");
        }

        if (!expiredInvitations.isEmpty()) {
            invitationRepository.saveAll(expiredInvitations);
            System.out.println("清理了 " + expiredInvitations.size() + " 个过期邀请");
        }
    }

    /**
     * 根据联系方式获取邀请列表
     */
    public List<Invitation> getInvitationsByContact(String contact) {
        return invitationRepository.findByRecipientContact(contact);
    }

    // 工具方法
    private boolean isValidEmail(String email) {
        return email != null && email.contains("@");
    }

    private boolean isValidPhone(String phone) {
        return phone != null && phone.matches("^1[3-9]\\d{9}$");
    }
}