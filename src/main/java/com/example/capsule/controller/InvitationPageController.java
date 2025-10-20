package com.example.capsule.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class InvitationPageController {

    @GetMapping("/invitation")
    public String showInvitationPage(@RequestParam String token, Model model) {
        model.addAttribute("token", token);
        return "invitation-page"; // 返回一个Thymeleaf模板或静态HTML
    }
}