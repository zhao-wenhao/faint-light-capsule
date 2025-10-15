package com.example.capsule.controller;

import com.example.capsule.dto.CapsuleRequest;
import com.example.capsule.dto.CapsuleResponse;
import com.example.capsule.entity.Capsule;
import com.example.capsule.service.CapsuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 时光胶囊控制器
 */
@RestController
@RequestMapping("/api/capsules")
@Tag(name = "时光胶囊API", description = "时光胶囊的创建、查看和管理接口")
public class CapsuleController {

    private final CapsuleService capsuleService;

    public CapsuleController(CapsuleService capsuleService) {
        this.capsuleService = capsuleService;
    }

    /**
     * 创建时光胶囊
     */
    // 修改创建胶囊接口，添加recipientContact参数
    @PostMapping(consumes = {"multipart/form-data"})
    @Operation(summary = "创建时光胶囊", description = "创建一个新的时光胶囊，可以包含文字和图片")
    public ResponseEntity<CapsuleResponse> createCapsule(
            @Parameter(description = "胶囊标题") @RequestParam String title,
            @Parameter(description = "胶囊内容") @RequestParam String content,
            @Parameter(description = "解锁时间") @RequestParam String unlockTime,
            @Parameter(description = "接收人联系方式") @RequestParam(required = false) String recipientContact,
            @Parameter(description = "图片文件") @RequestParam(required = false) MultipartFile imageFile) {

        try {
            Capsule capsule = new Capsule();
            capsule.setTitle(title);
            capsule.setContent(content);
            capsule.setUnlockTime(java.time.LocalDateTime.parse(unlockTime));

            // 使用带邀请功能的方法
            Capsule savedCapsule = capsuleService.createCapsuleWithInvitation(capsule, imageFile, recipientContact);
            CapsuleResponse response = new CapsuleResponse(savedCapsule, capsuleService.getBaseUrl());

            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    /**
     * 获取所有已解锁的胶囊
     */
    @GetMapping
    @Operation(summary = "获取已解锁胶囊列表", description = "获取所有已经解锁的时光胶囊")
    public ResponseEntity<List<CapsuleResponse>> getAllUnlockedCapsules() {
        List<Capsule> capsules = capsuleService.getAllUnlockedCapsules();
        List<CapsuleResponse> responses = capsules.stream()
                .map(capsule -> new CapsuleResponse(capsule, capsuleService.getBaseUrl()))
                .collect(Collectors.toList());

        return ResponseEntity.ok(responses);
    }

    /**
     * 根据ID获取胶囊详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "获取胶囊详情", description = "根据ID获取时光胶囊的详细信息")
    public ResponseEntity<CapsuleResponse> getCapsuleById(
            @Parameter(description = "胶囊ID") @PathVariable Long id) {

        Optional<Capsule> capsuleOptional = capsuleService.getCapsuleById(id);

        if (capsuleOptional.isPresent()) {
            Capsule capsule = capsuleOptional.get();

            // 检查胶囊是否已解锁
            if (capsuleService.canViewCapsule(id)) {
                CapsuleResponse response = new CapsuleResponse(capsule, capsuleService.getBaseUrl());
                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
        }

        return ResponseEntity.notFound().build();
    }

    /**
     * 删除胶囊
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除胶囊", description = "根据ID删除时光胶囊")
    public ResponseEntity<Void> deleteCapsule(
            @Parameter(description = "胶囊ID") @PathVariable Long id) {

        try {
            capsuleService.deleteCapsule(id);
            return ResponseEntity.noContent().build();
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * 获取所有胶囊（包括未解锁的，仅用于管理）
     */
    @GetMapping("/admin/all")
    @Operation(summary = "获取所有胶囊", description = "获取所有时光胶囊（包括未解锁的）")
    public ResponseEntity<List<CapsuleResponse>> getAllCapsules() {
        List<Capsule> capsules = capsuleService.getAllCapsules();
        List<CapsuleResponse> responses = capsules.stream()
                .map(capsule -> new CapsuleResponse(capsule, capsuleService.getBaseUrl()))
                .collect(Collectors.toList());

        return ResponseEntity.ok(responses);
    }
}