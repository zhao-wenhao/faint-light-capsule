package com.example.capsule.service;

import com.example.capsule.entity.Invitation;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    /**
     * 发送邮件邀请（模拟）
     */
    public void sendEmailInvitation(String email, Invitation invitation, String inviteUrl) {
        System.out.println("=== 邮件邀请通知 ===");
        System.out.println("收件人: " + email);
        System.out.println("主题: 时光胶囊邀请");
        System.out.println("内容:");
        System.out.println("您好！");
        System.out.println("有人给您发送了一个时光胶囊，邀请您接收。");
        System.out.println("点击以下链接接受邀请：" + inviteUrl);
        System.out.println("此链接7天内有效。");
        System.out.println("如果您没有发送过此请求，请忽略此邮件。");
        System.out.println("==================");
    }

    /**
     * 发送短信邀请（模拟）
     */
    public void sendSmsInvitation(String phone, Invitation invitation, String inviteUrl) {
        System.out.println("=== 短信邀请通知 ===");
        System.out.println("手机号: " + phone);
        System.out.println("内容: 时光胶囊邀请：有人给您发送了时光胶囊，点击链接接收：" + inviteUrl + "（7天有效）");
        System.out.println("==================");
    }
}