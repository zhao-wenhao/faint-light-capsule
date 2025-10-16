package com.example.capsule.dto;

public class WeChatLoginRequest {
    private String code;

    public WeChatLoginRequest() {}

    public WeChatLoginRequest(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}