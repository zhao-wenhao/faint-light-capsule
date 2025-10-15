package com.example.capsule.service;

import com.example.capsule.entity.Capsule;
import com.example.capsule.repository.CapsuleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 时光胶囊服务
 */
@Service
@Transactional
public class CapsuleService {

    private final CapsuleRepository capsuleRepository;
    private final FileStorageService fileStorageService;
    private final  InvitationService invitationService;
    private final String baseUrl;

    public CapsuleService(CapsuleRepository capsuleRepository,
                          FileStorageService fileStorageService,
                          InvitationService invitationService, @Value("${app.base-url}") String baseUrl) {
        this.capsuleRepository = capsuleRepository;
        this.fileStorageService = fileStorageService;
        this.invitationService = invitationService;
        this.baseUrl = baseUrl;
    }

    /**
     * 创建时光胶囊
     */
    public Capsule createCapsule(Capsule capsule, MultipartFile imageFile) throws IOException {
        // 如果有图片文件，保存图片
        if (imageFile != null && !imageFile.isEmpty()) {
            String fileName = fileStorageService.storeFile(imageFile);
            capsule.setImagePath(fileName);
        }

        return capsuleRepository.save(capsule);
    }

    /**
     * 获取所有已解锁的胶囊
     */
    public List<Capsule> getAllUnlockedCapsules() {
        return capsuleRepository.findByIsUnlockedTrue();
    }

    /**
     * 获取所有胶囊（包括未解锁的）
     */
    public List<Capsule> getAllCapsules() {
        return capsuleRepository.findAll();
    }

    /**
     * 根据ID获取胶囊
     */
    public Optional<Capsule> getCapsuleById(Long id) {
        return capsuleRepository.findById(id);
    }

    /**
     * 检查胶囊是否可以查看（是否已解锁）
     */
    public boolean canViewCapsule(Long id) {
        Optional<Capsule> capsuleOptional = capsuleRepository.findById(id);
        if (capsuleOptional.isPresent()) {
            Capsule capsule = capsuleOptional.get();
            return capsule.checkUnlocked();
        }
        return false;
    }

    /**
     * 删除胶囊
     */
    public void deleteCapsule(Long id) throws IOException {
        Optional<Capsule> capsuleOptional = capsuleRepository.findById(id);
        if (capsuleOptional.isPresent()) {
            Capsule capsule = capsuleOptional.get();

            // 删除关联的图片文件
            if (capsule.getImagePath() != null && !capsule.getImagePath().isEmpty()) {
                fileStorageService.deleteFile(capsule.getImagePath());
            }

            capsuleRepository.deleteById(id);
        }
    }

    /**
     * 定时任务：检查并解锁到期的胶囊
     */
    @Scheduled(fixedRate = 60000) // 每分钟执行一次
    public void checkAndUnlockCapsules() {
        List<Capsule> expiredCapsules = capsuleRepository.findExpiredCapsules(LocalDateTime.now());

        for (Capsule capsule : expiredCapsules) {
            capsule.setIsUnlocked(true);
            capsuleRepository.save(capsule);
        }

        if (!expiredCapsules.isEmpty()) {
            System.out.println("解锁了 " + expiredCapsules.size() + " 个胶囊");
        }
    }

    /**
     * 获取基础URL
     */
    public String getBaseUrl() {
        return baseUrl;
    }

    // 在 CapsuleService.java 中添加以下方法
    @Scheduled(cron = "0 0 2 * * ?") // 每天凌晨2点执行
    public void cleanupOldFiles() {
        try {
            fileStorageService.cleanupOldFiles(Duration.ofDays(7)); // 清理7天前的文件
            System.out.println("文件清理任务执行完成");
        } catch (IOException e) {
            System.err.println("文件清理失败: " + e.getMessage());
        }
    }

    public Capsule updateCapsule(Capsule capsule) {
        return capsuleRepository.save(capsule);
    }
    public Capsule createCapsuleWithInvitation(Capsule capsule, MultipartFile imageFile,
                                               String recipientContact) throws IOException {
        // 保存胶囊
        Capsule savedCapsule = createCapsule(capsule, imageFile);
        // 如果有接收人联系方式，创建邀请
        if (recipientContact != null && !recipientContact.isEmpty()) {
            invitationService.createInvitation(savedCapsule.getId(), recipientContact);
        }
        return savedCapsule;
    }

}