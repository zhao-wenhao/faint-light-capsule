package com.example.capsule.controller;

import com.example.capsule.dto.WeChatLoginRequest;
import com.example.capsule.dto.WeChatLoginResponse;
import com.example.capsule.service.WeChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/wechat")
@Tag(name = "微信登录API", description = "微信登录相关接口")
public class WeChatController {

    @Autowired
    private WeChatService weChatService;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    /**
     * 获取微信网页登录二维码URL
     */
    @GetMapping("/web-login-url")
    @Operation(summary = "获取微信网页登录URL", description = "获取微信扫码登录的二维码URL")
    public ResponseEntity<String> getWebLoginUrl(@RequestParam(required = false) String redirect) {
        System.out.println("收到获取微信登录URL请求");
        System.out.println("基础URL: " + baseUrl);
        System.out.println("重定向参数: " + redirect);

        String redirectUri = baseUrl + "/api/wechat/web-callback";
        String state = redirect != null ? redirect : "/";

        System.out.println("回调地址: " + redirectUri);
        System.out.println("状态参数: " + state);

        try {
            String authUrl = weChatService.getWebAuthUrl(redirectUri, state);
            System.out.println("返回的URL: " + authUrl);
            return ResponseEntity.ok(authUrl);
        } catch (Exception e) {
            System.err.println("生成微信登录URL失败: " + e.getMessage());
            return ResponseEntity.status(500).body("生成登录URL失败: " + e.getMessage());
        }
    }

    /**
     * 微信网页登录回调
     */
    @GetMapping("/web-callback")
    @Operation(summary = "微信网页登录回调", description = "微信扫码登录后的回调处理")
    public void webLoginCallback(@RequestParam(required = false) String code,
                                 @RequestParam(required = false) String state,
                                 @RequestParam(required = false) String error,
                                 HttpServletResponse response) throws IOException {

        System.out.println("微信登录回调 - code: " + code + ", state: " + state + ", error: " + error);

        // 处理错误情况
        if (error != null && !error.isEmpty()) {
            System.out.println("微信登录失败: " + error);
            response.sendRedirect(baseUrl + "/?error=" + java.net.URLEncoder.encode("微信登录失败: " + error, "UTF-8"));
            return;
        }

        // 检查code参数
        if (code == null || code.isEmpty()) {
            System.out.println("微信授权失败：缺少code参数");
            response.sendRedirect(baseUrl + "/?error=" + java.net.URLEncoder.encode("微信授权失败：缺少code参数", "UTF-8"));
            return;
        }

        WeChatLoginResponse loginResponse = weChatService.webLogin(code);

        if (loginResponse.isSuccess()) {
            // 重定向到前端页面，携带token
            String redirectUrl = (state != null && !state.isEmpty() && !"/".equals(state)) ? state : "/";
            // 确保redirectUrl是相对路径或者是同域的绝对路径
            if (redirectUrl.startsWith("http") && !redirectUrl.startsWith(baseUrl)) {
                redirectUrl = "/"; // 安全检查，防止重定向到外部站点
            }

            String finalUrl = baseUrl + redirectUrl;
            if (finalUrl.contains("?")) {
                finalUrl += "&token=" + loginResponse.getToken() + "&openid=" + loginResponse.getOpenid();
            } else {
                finalUrl += "?token=" + loginResponse.getToken() + "&openid=" + loginResponse.getOpenid();
            }

            System.out.println("登录成功，重定向到: " + finalUrl);
            response.sendRedirect(finalUrl);
        } else {
            System.out.println("登录失败: " + loginResponse.getMessage());
            response.sendRedirect(baseUrl + "/?error=" + java.net.URLEncoder.encode(loginResponse.getMessage(), "UTF-8"));
        }
    }

    /**
     * 微信小程序登录
     */
    @PostMapping("/login")
    @Operation(summary = "微信登录", description = "通过微信code进行登录")
    public ResponseEntity<WeChatLoginResponse> wechatLogin(
            @Parameter(description = "微信登录请求") @RequestBody WeChatLoginRequest request) {

        if (request.getCode() == null || request.getCode().isEmpty()) {
            WeChatLoginResponse response = new WeChatLoginResponse(false, "缺少code参数");
            return ResponseEntity.badRequest().body(response);
        }

        WeChatLoginResponse response = weChatService.login(request.getCode());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/update-user-info")
    @Operation(summary = "更新用户信息", description = "更新微信用户信息")
    public ResponseEntity<String> updateUserInfo(
            @Parameter(description = "用户openid") @RequestParam String openid,
            @Parameter(description = "昵称") @RequestParam(required = false) String nickname,
            @Parameter(description = "头像URL") @RequestParam(required = false) String avatarUrl,
            @Parameter(description = "性别") @RequestParam(required = false) Integer gender,
            @Parameter(description = "城市") @RequestParam(required = false) String city,
            @Parameter(description = "省份") @RequestParam(required = false) String province,
            @Parameter(description = "国家") @RequestParam(required = false) String country) {

        try {
            weChatService.updateUserInfo(openid, nickname, avatarUrl, gender, city, province, country);
            return ResponseEntity.ok("用户信息更新成功");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("更新失败: " + e.getMessage());
        }
    }
}