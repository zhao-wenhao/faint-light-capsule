package com.example.capsule.repository;

import com.example.capsule.entity.Capsule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 时光胶囊数据访问接口
 */
@Repository
public interface CapsuleRepository extends JpaRepository<Capsule, Long> {

    /**
     * 根据ID查找胶囊
     */
    Optional<Capsule> findById(Long id);

    /**
     * 查找所有已解锁的胶囊
     */
    List<Capsule> findByIsUnlockedTrue();

    /**
     * 查找所有未解锁的胶囊
     */
    List<Capsule> findByIsUnlockedFalse();

    /**
     * 查找所有到期的胶囊（解锁时间已到但还未标记为解锁的胶囊）
     */
    @Query("SELECT c FROM Capsule c WHERE c.unlockTime <= :currentTime AND c.isUnlocked = false")
    List<Capsule> findExpiredCapsules(@Param("currentTime") LocalDateTime currentTime);

    /**
     * 检查是否存在指定ID的胶囊
     */
    boolean existsById(Long id);

    /**
     * 查找所有胶囊
     */
    List<Capsule> findAll();
}