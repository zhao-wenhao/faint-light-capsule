package com.example.capsule.controller;

import com.example.capsule.entity.Invitation;
import com.example.capsule.service.InvitationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/invitations")
@Tag(name = "邀请管理API", description = "时光胶囊邀请相关接口")
public class InvitationController {

    @Autowired
    private InvitationService invitationService;

    /**
     * 接受邀请接口
     */
    @PostMapping("/accept-invitation")
    @Operation(summary = "接受邀请", description = "通过邀请令牌接受时光胶囊邀请")
    public ResponseEntity<Map<String, Object>> acceptInvitation(
            @Parameter(description = "邀请令牌") @RequestParam String token,
            @Parameter(description = "微信OpenID") @RequestParam String openid) {

        Map<String, Object> response = new HashMap<>();

        try {
            boolean success = invitationService.acceptInvitation(token, openid);

            if (success) {
                response.put("success", true);
                response.put("message", "邀请接受成功！您将收到时光胶囊的推送。");
            } else {
                response.put("success", false);
                response.put("message", "邀请已过期或已被处理。");
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "处理邀请时发生错误：" + e.getMessage());
        }

        return ResponseEntity.ok(response);
    }

    /**
     * 获取某用户的邀请列表
     */
    @GetMapping("/my-invitations")
    @Operation(summary = "我的邀请", description = "获取发送给当前用户的邀请列表")
    public ResponseEntity<List<Invitation>> getMyInvitations(
            @Parameter(description = "联系方式") @RequestParam String contact) {
        List<Invitation> invitations = invitationService.getInvitationsByContact(contact);
        return ResponseEntity.ok(invitations);
    }

    /**
     * 邀请页面测试接口
     */
    @GetMapping("/accept")
    @Operation(summary = "邀请页面测试", description = "测试邀请链接")
    public ResponseEntity<Map<String, Object>> acceptInvitationPage(@RequestParam String token) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "请用微信扫描二维码绑定账号后接受邀请");
        response.put("token", token);
        response.put("bindUrl", "/bind-wechat?token=" + token);
        return ResponseEntity.ok(response);
    }
}